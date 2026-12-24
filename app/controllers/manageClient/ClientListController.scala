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

import controllers.Execution.trampoline
import controllers.actions.*
import forms.{ClientListFilterFormProvider, ClientListFormProvider}
import models.manageClient.ClientListFormDetails
import pages.manageClient.AgentSelectedClientPage
import play.api.data.Form
import play.api.i18n.I18nSupport
import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.manageClient.{
  AllClientsService, ClientsByAgentOwnRefService, ClientsByCrnService, ClientsByNameService, ClientsByUtrService
}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.manageClient.AllClientsViewModel
import views.html.manageClient.ClientListView
import services.session.SessionManagementService
import utils.PaginationHelper
import play.api.Logging
import javax.inject.Inject
import scala.concurrent.Future

class ClientListController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  ctActions: CTActions,
  formProvider: ClientListFormProvider,
  filterByFormProvider: ClientListFilterFormProvider,
  allClientsService: AllClientsService,
  clientsByNameService: ClientsByNameService,
  clientsByCrnService: ClientsByCrnService,
  clientsByUtrService: ClientsByUtrService,
  clientsByAgentOwnRefService: ClientsByAgentOwnRefService,
  view: ClientListView,
  sessionManagementService: SessionManagementService,
  paginationHelper: PaginationHelper
) extends FrontendBaseController
    with I18nSupport
    with Logging {

  lazy val form: Form[String]                              = formProvider()
  lazy val filterByForm: Form[ClientListFormDetails.Value] = filterByFormProvider()

  def onPageLoad(
    page: Option[Int],
    journeyId: Option[String],
    search: Option[String],
    filter: Option[String]
  ): Action[AnyContent] = ctActions.agentSession.async { implicit request =>
    (request.irAgentReference, request.credentialId) match {
      case (Some(agentId), credId) =>
        val currentPage    = Some(page.getOrElse(1).max(1))
        val start: Int     = paginationHelper.startIndexCountHelper(currentPage)
        val searchValue    = search.map(_.trim).filter(_.nonEmpty)
        val selectedFilter = filter.flatMap(value => ClientListFormDetails.values.find(_.toString == value))

        val clients = (searchValue, selectedFilter) match {
          case (Some(value), Some(ClientListFormDetails.clientName))      =>
            clientsByNameService.getClientsByName(value, start)
          case (Some(value), Some(ClientListFormDetails.utr))             =>
            clientsByUtrService.getClientByUtr(value)
          case (Some(value), Some(ClientListFormDetails.companyRegNo))    =>
            clientsByCrnService.getClientByCrn(value)
          case (Some(value), Some(ClientListFormDetails.clientReference)) =>
            clientsByAgentOwnRefService.getClientsByAgentOwnRef(value, start)
          case _                                                          =>
            allClientsService.getAllClients(start)
        }

        clients
          .map { allClients =>
            val vm = AllClientsViewModel.convertToViewModel(
              allClients,
              pageUrl = pageNumber =>
                routes.ClientListController
                  .onPageLoad(
                    Some(pageNumber),
                    journeyId,
                    searchValue,
                    selectedFilter.map(_.toString)
                  )
                  .url,
              currentPage,
              journeyId,
              paginationHelper.pageSize
            )

            val preparedForm         = searchValue.fold(form)(form.fill)
            val preparedFilterByForm = selectedFilter.fold(filterByForm)(filterByForm.fill)

            Ok(view(vm, preparedForm, preparedFilterByForm, journeyId))
          }
          .recover { case ex =>
            logger.error("Failed to retrieve client list", ex)
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }
      case _                       =>
        Future.successful(BadRequest)
    }
  }

  def selectClient(
    journeyId: Option[String],
    utr: String,
    isDelete: Option[Boolean]
  ): Action[AnyContent] =
    ctActions.agentSession.async { implicit request =>
      clientsByUtrService
        .getClientByUtr(utr)
        .flatMap { allClients =>
          allClients.clientList.find(_.utr == utr) match {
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
                  Redirect(routes.ViewClientController.onPageLoad(Some(id)))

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
        .recover { case ex =>
          logger.error("Failed to retrieve selected client", ex)
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }

  def onSubmit(page: Option[Int], journeyId: Option[String]): Action[AnyContent] = ctActions.agentSession.async {
    implicit request =>
      val boundForm         = form.bindFromRequest()
      val boundFilterByForm = filterByForm.bindFromRequest()

      (boundForm.value, boundFilterByForm.value) match {
        case (Some(searchValue), Some(selectedFilter)) if !boundForm.hasErrors && !boundFilterByForm.hasErrors =>
          Future.successful(
            Redirect(
              routes.ClientListController.onPageLoad(
                Some(1),
                journeyId,
                Some(searchValue.trim),
                Some(selectedFilter.toString)
              )
            )
          )

        case _ =>
          val currentPage = Some(page.getOrElse(1).max(1))
          val start: Int  = paginationHelper.startIndexCountHelper(currentPage)

          allClientsService
            .getAllClients(start)
            .map { allClients =>
              val vm = AllClientsViewModel.convertToViewModel(
                allClients,
                pageUrl =
                  pageNumber => routes.ClientListController.onPageLoad(Some(pageNumber), journeyId, None, None).url,
                currentPage,
                journeyId,
                paginationHelper.pageSize
              )

              BadRequest(view(vm, boundForm, boundFilterByForm, journeyId))
            }
            .recover { case ex =>
              logger.error("Failed to retrieve client list", ex)
              Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
            }
      }
  }
}
