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

// TODO: Temporary impl to test if the client list can be loaded
package controllers.manageClient

import controllers.Execution.trampoline
import controllers.actions.*
import pages.manageClient.AgentSelectedClientPage
import play.api.i18n.I18nSupport
import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.manageClient.AllClientsView
import services.session.SessionManagementService

import javax.inject.Inject
import scala.concurrent.Future

class AllClientsController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  ctActions: CTActions,
  view: AllClientsView,
  sessionManagementService: SessionManagementService
) extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(journeyId: Option[String]): Action[AnyContent] =
    ctActions.agentSession { implicit request =>
      Ok(view(journeyId, request.userAnswers.clientLists.toList))
    }

  def selectClient(
    journeyId: Option[String],
    utr: String,
    isDelete: Option[Boolean]
  ): Action[AnyContent] =
    ctActions.agentSession.async { implicit request =>
      request.userAnswers.clientLists.find(_.utr == utr) match {
        case Some(client) =>
          val existingJourneyId = journeyId
            .filter { id =>
              request.userAnswers
                .journeyAnswers(id)
                .flatMap(_.get(AgentSelectedClientPage))
                .exists(_.utr == utr)
            }
            .orElse {
              request.userAnswers.journeys.collectFirst {
                case (id, journey) if journey.get(AgentSelectedClientPage).exists(_.utr == utr) =>
                  id
              }
            }

          val journey = existingJourneyId match {
            case Some(id) =>
              Future.successful(Some(id))

            case None =>
              sessionManagementService.addJourney(
                request.userAnswers.id,
                Json.obj("AgentSelectedClient" -> Json.toJson(client))
              )
          }

          journey.map {
            case Some(id) if isDelete.contains(true) =>
              Redirect(routes.DeleteClientController.onPageLoad(Some(id)))

            case Some(id) =>
              Redirect(routes.ManageClientReferenceController.onPageLoad(Some(id)))

            case None =>
              Redirect(
                controllers.routes.JourneyRecoveryController.onPageLoad()
              )
          }

        case None =>
          Future.successful(
            Redirect(controllers.routes.UnauthorisedController.onPageLoad())
          )
      }
    }
}
