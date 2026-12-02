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

package controllers.clients

import controllers.actions.*
import forms.AddOrChangeClientReferenceFormProvider
import models.manageClient.ClientList
import play.api.data.Form
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.clients.AddOrChangeClientReferenceView

import javax.inject.Inject
import scala.concurrent.Future

class AddOrChangeClientReferenceController @Inject()(
                                        override val messagesApi: MessagesApi,
                                        identify: IdentifierAction,
                                        agentGuard: AgentOnlyAction,
                                        formProvider: AddOrChangeClientReferenceFormProvider,
                                        val controllerComponents: MessagesControllerComponents,
                                        view: AddOrChangeClientReferenceView
                                    ) extends FrontendBaseController with I18nSupport {

  val form: Form[String] = formProvider()

  //TODO pull client from session repo rather than hardcode where needed and delete this val
  val client: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("reg no"),
    companyName = "Company Name LTD",
    agentOwnRef = Some("agent own ref for client")
  )

  def onPageLoad(): Action[AnyContent] = (identify andThen agentGuard) {
    implicit request =>

      //TODO use prepared form once session repository is in place to pass to the view
//      val preparedForm = request.userAnswers.get(AddOrChangeClientReferencePage) match {
//        case None => form
//        case Some(value) => form.fill(value)
//      }

      Ok(view(formProvider.apply()))
  }

  def onSubmit(): Action[AnyContent] = (identify andThen agentGuard).async {
    implicit request =>

      implicit val messages: Messages = messagesApi.preferred(request)
      form.bindFromRequest().fold(
        formWithErrors =>
          Future.successful(BadRequest(view(formWithErrors))),

        value =>
          if(value.equals(client.utr)) {
            Future.successful(
              BadRequest(view(form.withError("fieldName", messages("addOrChangeClientReference.error.utrMatch"))))
            )
          } else {

            //TODO use commented code to update session with value once in place
//            for {
//              updatedAnswers <- Future.fromTry(request.userAnswers.set(AddOrChangeClientReferencePage, value))
//              _ <- sessionRepository.set(updatedAnswers)
//            } yield Redirect(controllers.clients.routes.ConfirmClientReferenceController.onPageLoad(value))
            Future.successful(Redirect(controllers.clients.routes.ConfirmClientReferenceController.onPageLoad(value)))
          }
      )
  }
}
