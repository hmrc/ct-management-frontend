/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers

import controllers.actions.HomeIdentifierAction
import models.UserAnswers
import models.agentValidation.ClientListDownloadStatusTransformed.{
  Failed, InProgress, InitiateDownload, RequestKey, Succeeded
}
import models.requests.IdentifierRequest
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import services.session.SessionManagementService
import services.manageClient.AllClientsService
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import views.html.{AgentDownloadFailedView, AgentDownloadProgressView, AgentHomeView, OrgHomeView}

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal
import models.session.{AgentActor, OrganisationActor, SessionActor}

class IndexController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  identify: HomeIdentifierAction,
  sessionManagementService: SessionManagementService,
  allClientsService: AllClientsService,
  orgView: OrgHomeView,
  agentView: AgentHomeView,
  downloadInProgressView: AgentDownloadProgressView,
  downloadFailedView: AgentDownloadFailedView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(journeyId: Option[String]): Action[AnyContent] = identify.async { implicit request =>
    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

    withValidJourney(journeyId) {
      request.attrs.get(RequestKey) match {
        case None                   => orgHome(journeyId) // orgs have no clientList list status
        case Some(Succeeded)        => agentHomeWithSession()
        case Some(InProgress)       => Future.successful(Ok(downloadInProgressView()))
        case Some(InitiateDownload) =>
          // if the frontend has to start the download itself, call it here before rendering
          Future.successful(Ok(downloadInProgressView()))
        case Some(Failed)           => Future.successful(Ok(downloadFailedView()))
      }
    }
  }
//todo this is not needed when the journey should be already started when logging in as a organisation. Will need to be removed when the Home page is developed
  def startOrganisationJourney(): Action[AnyContent]            =
    identify.async { implicit request =>
      if (request.irAgentReference.nonEmpty) {
        Future.successful(
          Redirect(routes.UnauthorisedController.onPageLoad())
        )
      } else {
        for {
          _         <- sessionManagementService.ensureSession(
                         request.userId,
                         orgActor
                       )
          journeyId <- sessionManagementService.addJourney(request.userId)
        } yield journeyId match {
          case Some(id) =>
            Redirect(routes.IndexController.onPageLoad(Some(id)))

          case None =>
            Redirect(routes.JourneyRecoveryController.onPageLoad())
        }
      }
    }

  /** A journeyId in the URL must be one of this user's own journeys (looked up in their session, so another user's id
    * can never resolve). An unknown or expired id is dropped and the home page is shown without it.
    */
  private def withValidJourney(journeyId: Option[String])(
    block: => Future[Result]
  )(implicit request: IdentifierRequest[AnyContent]): Future[Result] =
    journeyId match {
      case None     => block
      case Some(id) =>
        sessionManagementService.getJourney(request.userId, id).flatMap {
          case Some(_) => block
          case None    =>
            logger.warn("Home page requested with an unknown or expired journeyId")
            Future.successful(Redirect(routes.IndexController.onPageLoad(None)))
        }
    }

  // TODO map these to the real fields on your IdentifierRequest
  private def agentActor(implicit request: IdentifierRequest[AnyContent]): SessionActor =
    AgentActor(request.irAgentReference)

  private def orgActor(implicit request: IdentifierRequest[AnyContent]): SessionActor =
    OrganisationActor(request.utr)

  private def orgHome(journeyId: Option[String])(implicit
    request: IdentifierRequest[AnyContent]
  ): Future[Result] =
    sessionManagementService
      .ensureSession(request.userId, orgActor)
      .map(_ => Ok(orgView(journeyId)))

  private def agentHomeWithSession()(implicit
    request: IdentifierRequest[AnyContent],
    hc: HeaderCarrier
  ): Future[Result] =
    for {
      session    <- sessionManagementService.ensureSession(request.userId, agentActor)
      hasClients <- refreshAllClients(session) // new request every time
    } yield Ok(agentView(hasClients))

  /** Refreshes the clientList list in the session without touching journeys (other tabs may be using them). Returns
    * whether the agent has any clientLists.
    */
  private def refreshAllClients(session: UserAnswers)(implicit
    hc: HeaderCarrier
  ): Future[Boolean] =
    allClientsService.getAllClients
      .flatMap { allClients =>
        sessionManagementService
          .addClients(session.id, allClients.clientList)
          .map(_ => allClients.clientList.nonEmpty)
      }
      .recover { case NonFatal(e) =>
        logger.error("Could not retrieve all clients", e)
        session.clientLists.nonEmpty
      }
}
