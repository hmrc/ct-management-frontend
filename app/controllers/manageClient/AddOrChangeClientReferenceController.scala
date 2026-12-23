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
import forms.AddOrChangeClientReferenceFormProvider
import pages.AddOrChangeClientReferencePage
import play.api.data.Form
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.session.SessionManagementService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.manageClient.AddOrChangeClientReferenceView
import utils.JourneyAnswersHelper
import utils.JourneyAnswersHelper.*

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class AddOrChangeClientReferenceController @Inject() (
  ctActions: CTActions,
  formProvider: AddOrChangeClientReferenceFormProvider,
  sessionRepository: SessionManagementService,
  val controllerComponents: MessagesControllerComponents,
  view: AddOrChangeClientReferenceView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(journeyId: Option[String]): Action[AnyContent] = ctActions.agentClient { implicit request =>
    getJourneyAnswers(journeyId) match {
      case Left(error)               =>
        logger.error(s"Error in JourneyId: ${error.message}")
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
      case Right(journeyAnswers, id) =>
        getSelectedClient(journeyId, request.userAnswers) match {
          case None             =>
            logger.error("Cannot retrieve client from session data")
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          case Some(id, client) =>
            val form: Form[String] = formProvider(client.utr)
            val preparedForm       = journeyAnswers.get(AddOrChangeClientReferencePage) match {
              case None        => form
              case Some(value) => form.fill(value)
            }
            Ok(view(preparedForm, id))
        }
    }
  }

  def onSubmit(journeyId: Option[String]): Action[AnyContent] = ctActions.agentClient.async { implicit request =>
    getSelectedClient(journeyId, request.userAnswers) match {
      case None             =>
        logger.error("Cannot retrieve client from session data")
        Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
      case Some(id, client) =>
        val form: Form[String] = formProvider(client.utr)
        form
          .bindFromRequest()
          .fold(
            formWithErrors => Future.successful(BadRequest(view(formWithErrors, id))),
            value =>
              sessionRepository
                .setJourneyAnswer(request.userAnswers.id, id, AddOrChangeClientReferencePage, value)
                .map {
                  case Some(updatedAnswers) =>
                    Redirect(controllers.manageClient.routes.ConfirmClientReferenceController.onPageLoad(journeyId))
                  case None                 =>
                    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
                }
          )
    }
  }
}
