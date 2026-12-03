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

import controllers.actions.{AgentClientOrgAuthorisationGuard, DataRequiredAction, DataRetrievalAction, IdentifierAction}
//import pages.manageClient.AmendedClientReferencePage
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.manageClient.ClientReferenceUpdatedView

import javax.inject.Inject

class ClientReferenceUpdatedController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  agentClientOrgGuard: AgentClientOrgAuthorisationGuard,
  view: ClientReferenceUpdatedView
) extends FrontendBaseController
    with I18nSupport {
  def onPageLoad(clientId: String): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen agentClientOrgGuard) { implicit request =>
      if (!request.isAgent) {
        Redirect(controllers.routes.UnauthorisedController.onPageLoad())
      } else {
        Ok(view(clientId.trim))
        // TODO the clientRef needs to be taken from session last deleted client reference deletedClientReference.agentOwnRef
        /*request.userAnswers.get(AmendedClientReferencePage) match {
       case Some(amendedClientReference) => Ok(view(deletedClientReference.agentOwnRef.trim))
       case None => Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }*/
      }
    }
}
