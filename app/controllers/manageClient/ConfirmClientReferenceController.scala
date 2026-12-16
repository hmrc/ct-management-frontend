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
import pages.AddOrChangeClientReferencePage
import pages.manageClient.AgentSelectedClientPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.AddOrChangeClientReferenceSummary
import viewmodels.govuk.summarylist.*
import views.html.manageClient.ConfirmClientReferenceView

import javax.inject.Inject

class ConfirmClientReferenceController @Inject() (
  override val messagesApi: MessagesApi,
  ctActions: CTActions,
  val controllerComponents: MessagesControllerComponents,
  view: ConfirmClientReferenceView
) extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(journeyId: Option[String]): Action[AnyContent] =
    ctActions.agentClient { implicit request =>

      val selectedClient = for {
        id         <- journeyId
        journey    <- request.userAnswers.journeyAnswers(id)
        client     <- journey.get(AgentSelectedClientPage)
        updatedRef <- journey.get(AddOrChangeClientReferencePage)
      } yield (id, updatedRef)

      selectedClient match {
        case Some((id, updatedRef)) =>
          val list = SummaryListViewModel(
            rows = Seq(
              AddOrChangeClientReferenceSummary.row(updatedRef)
            )
          )

          Ok(view(list, id))

        case None =>
          Redirect(
            controllers.routes.JourneyRecoveryController.onPageLoad()
          )
      }
    }

  def onSubmit(journeyId: Option[String]): Action[AnyContent] =
    ctActions.agentClient { implicit request =>

      val selectedClient = for {
        id         <- journeyId
        journey    <- request.userAnswers.journeyAnswers(id)
        client     <- journey.get(AgentSelectedClientPage)
        updatedRef <- journey.get(AddOrChangeClientReferencePage)
      } yield id

      selectedClient match {
        case Some(id) =>
          // TODO fix to pass come jurneyid

          Redirect(
            controllers.manageClient.routes.ClientReferenceUpdatedController
              .onPageLoad(id)
          )

        case None =>
          Redirect(
            controllers.routes.JourneyRecoveryController.onPageLoad()
          )
      }
    }
}
