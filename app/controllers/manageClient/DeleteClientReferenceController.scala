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

import controllers.actions.*
import forms.DeleteClientReferenceFormProvider
import models.manageClient.{DeleteClientReference, DeleteClientReferenceStatus}
import pages.manageClient.{AgentSelectedClientPage, DeleteClientReferencePage}
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.manageClient.DeleteClientReferenceService
import services.session.SessionManagementService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.manageClient.DeleteClientReferenceView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

class DeleteClientReferenceController @Inject() (
  override val messagesApi: MessagesApi,
  val controllerComponents: MessagesControllerComponents,
  ctActions: CTActions,
  formProvider: DeleteClientReferenceFormProvider,
  deleteClientReferenceService: DeleteClientReferenceService,
  sessionManagementService: SessionManagementService,
  view: DeleteClientReferenceView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(journeyId: Option[String]): Action[AnyContent] =
    ctActions.agentClient { implicit request =>

      val selectedClient = for {
        id      <- journeyId
        journey <- request.userAnswers.journeyAnswers(id)
        client  <- journey.get(AgentSelectedClientPage)
      } yield (id, client)

      selectedClient match {
        case Some((id, client)) =>
          Ok(
            view(
              formProvider(client.companyName),
              routes.DeleteClientReferenceController.onSubmit(Some(id)),
              client.companyName,
              id
            )
          )

        case None =>
          Redirect(
            controllers.routes.JourneyRecoveryController.onPageLoad()
          )
      }
    }

  def onSubmit(journeyId: Option[String]): Action[AnyContent] =
    ctActions.agentClient.async { implicit request =>

      val selectedClient = for {
        id      <- journeyId
        journey <- request.userAnswers.journeyAnswers(id)
        client  <- journey.get(AgentSelectedClientPage)
      } yield (id, client)

      selectedClient match {
        case Some((id, client)) =>
          formProvider(client.companyName)
            .bindFromRequest()
            .fold(
              formWithErrors =>
                Future.successful(
                  BadRequest(
                    view(
                      formWithErrors,
                      routes.DeleteClientReferenceController.onSubmit(Some(id)),
                      client.companyName,
                      id
                    )
                  )
                ),
              {
                case DeleteClientReference.Yes =>
                  request.irAgentReference match {
                    case Some(agentReference) =>
                      deleteClientReferenceService
                        .deleteClient(client.utr, agentReference)
                        .flatMap {
                          case Right(DeleteClientReferenceStatus(true)) =>
                            sessionManagementService
                              .setJourneyAnswer(
                                request.userAnswers.id,
                                id,
                                DeleteClientReferencePage,
                                client
                              )
                              .map {
                                case Some(_) =>
                                  Redirect(
                                    routes.ClientReferenceDeleteConfirmationController
                                      .onPageLoad(Some(id))
                                  )

                                case None =>
                                  Redirect(
                                    controllers.routes.JourneyRecoveryController
                                      .onPageLoad()
                                  )
                              }

                          case Right(DeleteClientReferenceStatus(false)) =>
                            logger.warn(
                              "Backend returned unsuccessful client reference deletion"
                            )

                            Future.successful(
                              Redirect(
                                controllers.routes.JourneyRecoveryController
                                  .onPageLoad()
                              )
                            )

                          case Left(error) =>
                            logger.warn(
                              s"Delete client reference failed: ${error.statusCode}"
                            )

                            Future.successful(
                              Redirect(
                                controllers.routes.JourneyRecoveryController
                                  .onPageLoad()
                              )
                            )
                        }
                        .recover { case NonFatal(ex) =>
                          logger.error(
                            "Delete client reference operation failed",
                            ex
                          )

                          Redirect(
                            controllers.routes.JourneyRecoveryController
                              .onPageLoad()
                          )
                        }

                    case None =>
                      Future.successful(
                        Redirect(
                          controllers.routes.UnauthorisedController.onPageLoad()
                        )
                      )
                  }

                case DeleteClientReference.No =>
                  Future.successful(
                    Redirect(
                      routes.ViewClientController.onPageLoad(Some(id))
                    )
                  )
              }
            )

        case None =>
          Future.successful(
            Redirect(
              controllers.routes.JourneyRecoveryController.onPageLoad()
            )
          )
      }
    }
}
