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
import models.manageClient.ClientList
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.AddOrChangeClientReferenceSummary
import viewmodels.govuk.all.SummaryListViewModel
import views.html.clients.ConfirmClientReferenceView

import javax.inject.Inject

class ConfirmClientReferenceController @Inject()(
                                       override val messagesApi: MessagesApi,
                                       identify: IdentifierAction,
                                       agentGuard: AgentOnlyAction,
                                       val controllerComponents: MessagesControllerComponents,
                                       view: ConfirmClientReferenceView
                                     ) extends FrontendBaseController with I18nSupport {

  //TODO pull client from session rather than hardcode where needed and delete this val
  val client: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("reg no"),
    companyName = "Company Name LTD",
    agentOwnRef = Some("agent own ref for client")
  )

  def onPageLoad(updatedRef: String): Action[AnyContent] = (identify andThen agentGuard) {
    implicit request =>

      //TODO update row value to come from session repository once implemented instead of path params
      val list = SummaryListViewModel(
        rows = Seq(AddOrChangeClientReferenceSummary.row(updatedRef))
      )

      Ok(view(list))
  }

  def onSubmit(): Action[AnyContent] = (identify andThen agentGuard) {
    implicit request =>

      //TODO add logic to update BE/DB with new REF when user selects confirm

      //TODO will not need to pass client name through path params once session is in place
    Redirect(controllers.clients.routes.ClientReferenceUpdatedController.onPageLoad(client.companyName))
  }
}
