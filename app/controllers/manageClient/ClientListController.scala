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
import forms.{ClientListFilterFormProvider, ClientListFormProvider}
import models.manageClient.ClientListFormDetails
import pages.manageClient.AgentSelectedClientPage
import play.api.data.Form
import play.api.i18n.I18nSupport
import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.manageClient.{AllClientsService, ClientsByAgentOwnRefService, ClientsByCrnService, ClientsByNameService, ClientsByUtrService}
import uk.gov.hmrc.http.BadRequestException
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.manageClient.AllClientsViewModel
import views.html.manageClient.ClientListView
import services.session.SessionManagementService
import utils.PaginationHelper

import javax.inject.Inject
import scala.concurrent.Future

class AllClientsController @Inject() (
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
  sessionManagementService: SessionManagementService
) extends FrontendBaseController
    with I18nSupport {

  lazy val form: Form[String] = formProvider()
  lazy val filterByForm: Form[ClientListFormDetails.Value] = filterByFormProvider()

  def onPageLoad(page: Option[Int], journeyId: Option[String]): Action[AnyContent] = ctActions.agentSession.async { implicit request =>
    (request.irAgentReference, request.credentialId) match {
      case (Some(agentId), credId) =>
        val start: Int = PaginationHelper.startIndexCountHelper(page, 10)
        println("TEST: " + start)
        allClientsService.getAllClients(start)
          .map { allClients =>
            println("TEST1: " + page)
            val vm = AllClientsViewModel.convertToViewModel(
              allClients,
              pageUrl = pageNumber => routes.AllClientsController.onPageLoad(page).url,
              page,
              journeyId
            )
            println("TEST2: " + vm.pagination)
            println("TEST3: " + vm.page.page)
            Ok(view(vm, form, filterByForm, journeyId))
          }
          .recover { case ex =>
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }
      case _ =>
        Future.successful(BadRequest)
    }
  }

  def selectClient(
    journeyId: Option[String],
    utr: String
  ): Action[AnyContent] =
    ctActions.agentSession.async { implicit request =>
      request.userAnswers.clientLists.find(_.utr == utr) match {
        case Some(client) =>
          val journey = journeyId match {
            case None =>
              sessionManagementService.addJourney(
                request.userAnswers.id,
                Json.obj("AgentSelectedClient" -> Json.toJson(client))
              )

            case Some(id) =>
              sessionManagementService
                .setJourneyAnswer(
                  request.userAnswers.id,
                  id,
                  AgentSelectedClientPage,
                  client
                )
                .map(_.map(_ => id))
          }

          journey.map {
            case Some(id) =>
              Redirect(routes.ViewClientController.onPageLoad(Some(id)))

            case None =>
              Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }

        case None =>
          Future.successful(
            Redirect(controllers.routes.UnauthorisedController.onPageLoad())
          )
      }
    }


  def onSubmit(page: Option[Int], journeyId: Option[String]): Action[AnyContent] = ctActions.agentSession.async { implicit request =>
    val start: Int = PaginationHelper.startIndexCountHelper(page, 10)
    allClientsService.getAllClients(start)
      .flatMap { allClients =>
        val vm = AllClientsViewModel.convertToViewModel(
          allClients,
          pageUrl = pageNumber => routes.AllClientsController.onPageLoad(page).url,
          page,
          journeyId
        )

        val boundForm = form.bindFromRequest()
        val boundFilterByForm = filterByForm.bindFromRequest()


        if (boundForm.hasErrors || boundFilterByForm.hasErrors) {
          Future.successful(BadRequest(view(vm, boundForm, boundFilterByForm, journeyId)))
        } else {
          boundFilterByForm.value match {
            case Some(ClientListFormDetails.clientName) =>
              clientsByNameService.getClientsByName(boundForm.value.getOrElse(throw BadRequestException("Client name was not provided"))).map {
                clientByName =>
                  val vm = AllClientsViewModel.convertToViewModel(
                    clientByName,
                    pageUrl = pageNumber => routes.AllClientsController.onPageLoad(page).url,
                    page,
                    journeyId
                  )
                  Ok(view(vm, boundForm.fill(boundForm.value.getOrElse("")), boundFilterByForm, journeyId))
              }
            case Some(ClientListFormDetails.utr) =>
              clientsByUtrService.getClientByUtr(boundForm.value.getOrElse(throw BadRequestException("Utr was not provided"))).map {
                clientByUtr =>
                  val vm = AllClientsViewModel.convertToViewModel(
                    clientByUtr,
                    pageUrl = pageNumber => routes.AllClientsController.onPageLoad(page).url,
                    page,
                    journeyId
                  )
                  Ok(view(vm, boundForm.fill(boundForm.value.getOrElse("")), boundFilterByForm, journeyId))
              }
            case Some(ClientListFormDetails.companyRegNo) =>
              clientsByCrnService.getClientByCrn(boundForm.value.getOrElse(throw BadRequestException("Crn was not provided"))).map {
                clientByCrn =>
                  val vm = AllClientsViewModel.convertToViewModel(
                    clientByCrn,
                    pageUrl = pageNumber => routes.AllClientsController.onPageLoad(page).url,
                    page,
                    journeyId
                  )
                  Ok(view(vm, boundForm.fill(boundForm.value.getOrElse("")), boundFilterByForm, journeyId))
              }
            case Some(ClientListFormDetails.clientReference) =>
              clientsByAgentOwnRefService.getClientsByAgentOwnRef(boundForm.value.getOrElse(throw BadRequestException("Client reference was not provided"))).map {
                clientsByAgentOwnRef =>
                  val vm = AllClientsViewModel.convertToViewModel(
                    clientsByAgentOwnRef,
                    pageUrl = pageNumber => routes.AllClientsController.onPageLoad(page).url,
                    page,
                    journeyId
                  )
                  Ok(view(vm, boundForm.fill(boundForm.value.getOrElse("")), boundFilterByForm, journeyId))
              }
            case _ => Future.successful(BadRequest)
          }
        }
    }
  }
}