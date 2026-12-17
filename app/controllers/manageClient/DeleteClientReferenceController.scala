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
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.manageClient.DeleteClientReferenceView
import forms.DeleteClientReferenceFormProvider

import javax.inject.Inject

class DeleteClientReferenceController @Inject() (
                                                  override val messagesApi: MessagesApi,
                                                  ctActions: CTActions,
                                                  val controllerComponents: MessagesControllerComponents,
                                                  view: DeleteClientReferenceView,
                                                  formProvider: DeleteClientReferenceFormProvider
                                                ) extends FrontendBaseController
  with I18nSupport {

  // TODO pull client reference from session rather than hardcode where needed and delete this val
  val clientReference: String = "cbhdgjd-dj2"
  val form: Form[String] = formProvider("cbhdgjd-dj2") // PLACEHOLDER FOR FORM

  def onPageLoad(): Action[AnyContent] = ctActions.authorised { implicit request =>
    Ok(view(clientReference, form))
  }

  def onSubmit(): Action[AnyContent] = ctActions.authorised { implicit request =>
    // TODO add logic to update BE/DB with new REF when user selects confirm

    // TODO will not need to pass client name through path params once session is in place
    Redirect(controllers.manageClient.routes.ClientReferenceUpdatedController.onPageLoad(clientReference))
  }
}
