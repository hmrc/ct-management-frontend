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
import pages.manageClient.AgentSelectedClientPage
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.manageClient.ClientReferenceUpdatedView

import javax.inject.Inject

class ClientReferenceUpdatedController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  ctActions: CTActions,
  view: ClientReferenceUpdatedView
) extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(journeyId: String): Action[AnyContent] =
    ctActions.agentClient { implicit request =>

      val selectedClient =
        request.userAnswers
          .journeyAnswers(journeyId)
          .flatMap(_.get(AgentSelectedClientPage))

      selectedClient match {
        case Some(client) =>
          Ok(view(client.companyName, journeyId))

        case None =>
          Redirect(
            controllers.routes.JourneyRecoveryController.onPageLoad()
          )
      }
    }
}
