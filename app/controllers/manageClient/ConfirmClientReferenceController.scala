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
import pages.manageClient.{AddOrChangeClientReferencePage, AgentSelectedClientPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.AddOrChangeClientReferenceSummary
import viewmodels.govuk.all.SummaryListViewModel
import views.html.clients.ConfirmClientReferenceView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ConfirmClientReferenceController @Inject() (
  override val messagesApi: MessagesApi,
  ctActions: CTActions,
  sessionRepository: SessionRepository,
  val controllerComponents: MessagesControllerComponents,
  view: ConfirmClientReferenceView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(journeyId: String): Action[AnyContent] =
    ctActions.agentClient { implicit request =>

      val referenceDetails = for {
        journey    <- request.userAnswers.journeyAnswers(journeyId)
        client     <- journey.get(AgentSelectedClientPage)
        updatedRef <- journey.get(AddOrChangeClientReferencePage)
      } yield (client, updatedRef)

      referenceDetails match {
        case Some((_, updatedRef)) =>
          val list = SummaryListViewModel(
            rows = Seq(
              AddOrChangeClientReferenceSummary.row(
                updatedRef,
                routes.AddOrChangeClientReferenceController
                  .onPageLoad(journeyId)
                  .url
              )
            )
          )

          Ok(view(list, journeyId))

        case None =>
          Redirect(
            controllers.routes.JourneyRecoveryController.onPageLoad()
          )
      }
    }

  def onSubmit(journeyId: String): Action[AnyContent] =
    ctActions.agentClient.async { implicit request =>

      val referenceDetails = for {
        journey    <- request.userAnswers.journeyAnswers(journeyId)
        client     <- journey.get(AgentSelectedClientPage)
        updatedRef <- journey.get(AddOrChangeClientReferencePage)
      } yield (client, updatedRef)

      referenceDetails match {
        case Some((client, updatedRef)) if updatedRef.trim != client.utr =>
          sessionRepository
            .amendJourney(
              request.userAnswers.id,
              journeyId,
              "AgentSelectedClient",
              Json.obj("agentOwnRef" -> updatedRef)
            )
            .map {
              case Some(_) =>
                Redirect(
                  routes.ClientReferenceUpdatedController
                    .onPageLoad(journeyId)
                )

              case None =>
                Redirect(
                  controllers.routes.JourneyRecoveryController
                    .onPageLoad()
                )
            }

        case _ =>
          Future.successful(
            Redirect(
              controllers.routes.JourneyRecoveryController.onPageLoad()
            )
          )
      }
    }
}
