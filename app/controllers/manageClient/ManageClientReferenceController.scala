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
import models.manageClient.ClientList
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.ManageClientReferenceSummary
import viewmodels.govuk.all.SummaryListViewModel
import views.html.manageClient.ManageClientReferenceView

import javax.inject.Inject

class ManageClientReferenceController @Inject() (
                                                   override val messagesApi: MessagesApi,
                                                   ctActions: CTActions,
                                                   val controllerComponents: MessagesControllerComponents,
                                                   view: ConfirmClientReferenceView
                                                 ) extends FrontendBaseController
  with I18nSupport {

  def onPageLoad(journeyId: Option[String]): Action[AnyContent] = ctActions.agentClient { implicit request =>

    val selectedClient = for {
      id      <- journeyId
      utr     <- request.utr
      journey <- request.userAnswers.journeyAnswers(id)
    } yield (id, utr, journey)
    
    // TODO update row value to come from session repository once implemented instead of path params
    val list = SummaryListViewModel(
      rows = Seq(AddOrChangeClientReferenceSummary.row(updatedRef))
    )

    Ok(view(list, journeyId))
  }

  def onSubmit(): Action[AnyContent] = ctActions.authorised { implicit request =>
    // TODO add logic to update BE/DB with new REF when user selects confirm

    // TODO will not need to pass client name through path params once session is in place
    Redirect(controllers.manageClient.routes.ClientReferenceUpdatedController.onPageLoad(client.companyName))
  }
}
