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

package controllers.manageClient

import controllers.actions.CTActions
import forms.DeleteClientFormProvider
import models.manageClient.RemoveClient
import models.requests.DataRequest
import models.session.JourneyAnswers
import pages.manageClient.{AgentSelectedClientPage, DeleteClientPage}
import play.api.Logging
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.*
import repositories.SessionRepository
import services.manageClient.DeleteClientService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.JourneyAnswersHelper
import views.html.manageClient.DeleteClientView

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

@Singleton
class DeleteClientController @Inject()(
                                        override val messagesApi: MessagesApi,
                                        ctActions: CTActions,
                                        formProvider: DeleteClientFormProvider,
                                        sessionRepository: SessionRepository,
                                        val controllerComponents: MessagesControllerComponents,
                                        deleteClientService: DeleteClientService,
                                        view: DeleteClientView
                                      )(implicit ec: ExecutionContext) extends FrontendBaseController with I18nSupport with Logging with JourneyAnswersHelper {


  def onPageLoad(journeyId: Option[String]): Action[AnyContent] = ctActions.agentSession.async {
    implicit request =>
      getJourneyAnswers(journeyId) match {
        case Left(error) =>
          logger.error(s"Error in JourneyId: ${error.message}")
          Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        case Right(journeyAnswers, journeyId) =>
          journeyAnswers.get(AgentSelectedClientPage) match {
            case None =>
              logger.error("Cannot retrieve client name from session data")
              Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
            case Some(client) =>
              val clientName = client.companyName
              val postAction: Call = controllers.manageClient.routes.DeleteClientController.onSubmit(Some(journeyId))
              val form = formProvider(clientName)
              Future.successful(Ok(view(form, postAction, clientName, Some(journeyId))))
          }
      }
  }


  def onSubmit(journeyId: Option[String]): Action[AnyContent] = ctActions.agentSession.async {
    implicit request =>
      getJourneyAnswers(journeyId) match {
        case Left(error) =>
          logger.error(s"Error in JourneyId: ${error.message}")
          Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))

        case Right(journeyAnswers, journeyId) =>
          journeyAnswers.get(AgentSelectedClientPage) match {
            case None =>
              logger.error("Cannot retrieve client name from session data")
              Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
            case Some(client) =>
              val clientName = client.companyName
              val form: Form[RemoveClient] = formProvider(client.companyName)
              val postAction: Call = controllers.manageClient.routes.DeleteClientController.onSubmit(Some(journeyId))
              form.bindFromRequest().fold(
                formWithErrors =>
                  Future.successful(BadRequest(view(formWithErrors, postAction, clientName, Some(journeyId)))),
                {
                  case RemoveClient.Yes =>
                    respondToYes(client.utr, journeyId)
                  case RemoveClient.No =>
                    logger.info("User selected No")
                    for {
                      _ <- sessionRepository.setJourneyAnswer(request.userId, journeyId, DeleteClientPage, false)
                    } yield {
                      Redirect(controllers.manageClient.routes.AllClientsController.onPageLoad(Some(journeyId)))
                    }
                }
              )

          }
      }

  }

  private def respondToYes(utr: String, journeyId: String)
                          (implicit request: DataRequest[AnyContent]): Future[Result] = {
    logger.info("User selected Yes")
    deleteClientService.deleteClient(utr).flatMap {
        case Right(status) =>
          logger.info(s"Client Deleted successfully")
          for {
            _ <- sessionRepository.setJourneyAnswer(request.userId, journeyId, DeleteClientPage, true)
          } yield {
            Redirect(controllers.manageClient.routes.ClientDeleteConfirmationController.onPageLoad(utr))
          }
          
        case Left(error) if error.statusCode == FORBIDDEN =>
          logger.error(s"No access to client: ${error.message}")
          Future.successful(Redirect(controllers.routes.UnauthorisedController.onPageLoad()))

        case Left(error) =>
          logger.error(s"Delete client failed with: ${error.message}")
          Future.successful(Redirect(controllers.routes.SystemErrorController.onPageLoad()))
      }
      .recover { case NonFatal(e) =>
        logger.error("Unexpected error while deleting client", e)
        Redirect(controllers.routes.SystemErrorController.onPageLoad())
      }
  }
}




