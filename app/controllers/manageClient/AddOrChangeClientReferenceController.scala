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
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.manageClient.AddOrChangeClientReferenceView

import javax.inject.Inject
import scala.concurrent.Future

class AddOrChangeClientReferenceController @Inject() (
  override val messagesApi: MessagesApi,
  ctActions: CTActions,
  formProvider: AddOrChangeClientReferenceFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: AddOrChangeClientReferenceView
) extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(journeyId: Option[String]): Action[AnyContent] = ctActions.agentClient { implicit request =>

    val selectedClient = for {
      id      <- journeyId
      utr     <- request.utr
      journey <- request.userAnswers.journeyAnswers(id)
    } yield (id, utr, journey)

    selectedClient match {
      case Some(id, utr, journey) =>
        println(s" UTR $utr")
        val form: Form[String] = formProvider(utr)
        val preparedForm  = journey.get(AddOrChangeClientReferencePage) match {
          case None => form
          case Some(value) => form.fill(value)
        }
        Ok(view(preparedForm))

      case None =>
        Redirect(
          controllers.routes.JourneyRecoveryController.onPageLoad()
        )
    }
  }

  def onSubmit(journeyId: Option[String]): Action[AnyContent] = ctActions.agentClient.async { implicit request =>

    implicit val messages: Messages = messagesApi.preferred(request)

    val selectedClient = for {
      id <- journeyId
      utr <- request.utr
      journey <- request.userAnswers.journeyAnswers(id)
    } yield (id, utr, journey)

    selectedClient match {
      case Some(id, utr, journey) =>
        val form: Form[String] = formProvider(utr)
        form
          .bindFromRequest()
          .fold(
            formWithErrors => Future.successful(BadRequest(view(formWithErrors))),
            value =>
              // TODO use commented code to update session with value once in place
              //            for {
              //              updatedAnswers <- Future.fromTry(request.userAnswers.set(AddOrChangeClientReferencePage, value))
              //              _ <- sessionRepository.set(updatedAnswers)
              //            } yield Redirect(controllers.clients.routes.ConfirmClientReferenceController.onPageLoad(value))
              Future.successful(Redirect(controllers.manageClient.routes.ConfirmClientReferenceController.onPageLoad(value)))
          )

      case None =>
        println("case None")
        Future.successful(Redirect(
          controllers.routes.JourneyRecoveryController.onPageLoad()
        ))

    }

  }
}
