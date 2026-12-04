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

package controllers

import controllers.actions.IdentifierAction
import models.UserAnswers
import pages.manageClient.AllClientsPage
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.manageClient.AllClientsService
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import views.html.IndexView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

class IndexController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  identify: IdentifierAction,
  sessionRepository: SessionRepository,
  allClientsService: AllClientsService,
  view: IndexView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(): Action[AnyContent] =
    identify.async { implicit request =>
      implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

      sessionRepository.get(request.userId).flatMap {
        case Some(existingAnswers) =>
          // Session already exists: leave it untouched
          Future.successful(Ok(view(showAllClientsLink(existingAnswers))))

        case None =>
          initialiseAnswers(request.userId, request.isAgent).flatMap { case (answers, showLink) =>
            sessionRepository.set(answers).map(_ => Ok(view(showLink)))
          }
      }
    }

  // TODO Temp placeholder when the new home screen is developed the below link needs corrected
  private def showAllClientsLink(answers: UserAnswers): Boolean =
    answers.get(AllClientsPage).exists(_.clientList.nonEmpty)

  private def initialiseAnswers(userId: String, isAgent: Boolean)(implicit
    hc: HeaderCarrier
  ): Future[(UserAnswers, Boolean)] = {
    val emptyAnswers = UserAnswers(userId)

    if (isAgent) {
      allClientsService.getAllClients
        .flatMap { allClients =>
          Future
            .fromTry(emptyAnswers.set(AllClientsPage, allClients))
            .map(answers => (answers, allClients.clientList.nonEmpty))
        }
        .recover { case NonFatal(e) =>
          logger.error("Could not retrieve all clients", e)
          (emptyAnswers, false)
        }
    } else {
      Future.successful((emptyAnswers, false))
    }
  }
}
