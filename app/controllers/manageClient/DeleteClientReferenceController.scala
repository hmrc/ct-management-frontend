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
import models.manageClient.{ClientList, DeleteClientReference, RemoveClientResponse}
import models.requests.DataRequest
import pages.manageClient.DeleteClientReferencePage
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import services.manageClient.DeleteClientReferenceService
import services.session.SessionManagementService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.JourneyAnswersHelper.getSelectedClient
import viewmodels.manageClient.DeleteClientReferenceViewModel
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
      getSelectedClient(journeyId, request.userAnswers) match {
        case Some((id, client)) =>
          val model = DeleteClientReferenceViewModel.from(
            client,
            id,
            formProvider(client.companyName)
          )

          Ok(view(model))

        case None =>
          journeyRecovery
      }
    }

  def onSubmit(journeyId: Option[String]): Action[AnyContent] =
    ctActions.agentClient.async { implicit request =>
      getSelectedClient(journeyId, request.userAnswers) match {
        case Some((id, client)) =>
          formProvider(client.companyName)
            .bindFromRequest()
            .fold(
              formWithErrors => {
                val model = DeleteClientReferenceViewModel.from(
                  client,
                  id,
                  formWithErrors
                )

                Future.successful(BadRequest(view(model)))
              },
              {
                case DeleteClientReference.Yes =>
                  handleDelete(client, id)

                case DeleteClientReference.No =>
                  Future.successful(
                    Redirect(
                      routes.ViewClientController.onPageLoad(Some(id))
                    )
                  )
              }
            )

        case None =>
          Future.successful(journeyRecovery)
      }
    }

  private def handleDelete(
    client: ClientList,
    journeyId: String
  )(implicit request: DataRequest[AnyContent]): Future[Result] =
    request.irAgentReference match {
      case Some(agentReference) =>
        deleteClientReferenceService
          .deleteClient(client.utr, agentReference)
          .flatMap {
            case Right(RemoveClientResponse(true)) =>
              saveDeletionResult(client, journeyId)

            case Right(RemoveClientResponse(false)) =>
              logger.warn(
                "Backend returned unsuccessful client reference deletion"
              )

              Future.successful(journeyRecovery)

            case Left(error) =>
              logger.warn(
                s"Delete client reference failed: ${error.statusCode}"
              )

              Future.successful(journeyRecovery)
          }
          .recover { case NonFatal(ex) =>
            logger.error(
              "Delete client reference operation failed",
              ex
            )

            journeyRecovery
          }

      case None =>
        Future.successful(
          Redirect(
            controllers.routes.UnauthorisedController.onPageLoad()
          )
        )
    }

  private def saveDeletionResult(
    client: ClientList,
    journeyId: String
  )(implicit request: DataRequest[AnyContent]): Future[Result] =
    sessionManagementService
      .setJourneyAnswer(
        request.userAnswers.id,
        journeyId,
        DeleteClientReferencePage,
        client
      )
      .map {
        case Some(_) =>
          Redirect(
            routes.ClientReferenceDeleteConfirmationController
              .onPageLoad(Some(journeyId))
          )

        case None =>
          journeyRecovery
      }

  private def journeyRecovery: Result =
    Redirect(
      controllers.routes.JourneyRecoveryController.onPageLoad()
    )
}
