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
import pages.manageClient.AllClientsPage
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import repositories.SessionRepository
import services.manageClient.AllClientsService
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import views.html.{AgentDownloadFailedView, AgentDownloadProgressView, AgentHomeView, OrgHomeView}

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

class IndexController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  identify: HomeIdentifierAction,
  sessionRepository: SessionRepository,
  allClientsService: AllClientsService,
  orgView: OrgHomeView,
  agentView: AgentHomeView,
  downloadInProgressView: AgentDownloadProgressView,
  downloadFailedView: AgentDownloadFailedView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(): Action[AnyContent] = identify.async { implicit request =>
    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

    request.attrs.get(RequestKey) match {
      case None                   => orgHome() // orgs have no client list status
      case Some(Succeeded)        => agentHomeWithSession()
      case Some(InProgress)       => Future.successful(Ok(downloadInProgressView()))
      case Some(InitiateDownload) =>
        // if the frontend has to start the download itself, call it here before rendering
        Future.successful(Ok(downloadInProgressView()))
      case Some(Failed)           => Future.successful(Ok(downloadFailedView()))
    }
  }

  private def orgHome()(implicit request: IdentifierRequest[AnyContent]): Future[Result] =
    sessionRepository.get(request.userId).flatMap {
      case Some(_) => Future.successful(Ok(orgView()))
      case None    => sessionRepository.set(UserAnswers(request.userId)).map(_ => Ok(orgView()))
    }

  private def agentHomeWithSession()(implicit
    request: IdentifierRequest[AnyContent],
    hc: HeaderCarrier
  ): Future[Result] =
    for {
      existing <- sessionRepository.get(request.userId)
      base      = existing.getOrElse(UserAnswers(request.userId))
      answers  <- refreshAllClients(base) // new request every time
      _        <- sessionRepository.set(answers) // replaces the old AllClientsPage
    } yield Ok(agentView(hasClients(answers)))

  private def refreshAllClients(base: UserAnswers)(implicit hc: HeaderCarrier): Future[UserAnswers] =
    allClientsService.getAllClients
      .flatMap(clients => Future.fromTry(base.set(AllClientsPage, clients)))
      .recover { case NonFatal(e) =>
        logger.error("Could not retrieve all clients", e)
        base // keep whatever was already in session if the call fails
      }

  // TODO Temp placeholder until the new home screen is developed
  private def hasClients(answers: UserAnswers): Boolean =
    answers.get(AllClientsPage).exists(_.clientList.nonEmpty)
}
