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

import base.SpecBase
import controllers.actions.*
import controllers.manageClient.AllClientsController
import models.UserAnswers
import models.manageClient.ClientList
import models.session.JourneyAnswers
import play.api.libs.json.Json
import java.time.Instant
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.AgentSelectedClientPage
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.session.SessionManagementService
import services.agentValidation.HasClientService
import views.html.manageClient.AllClientsView

import scala.concurrent.{ExecutionContext, Future}

class AllClientsControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[AllClientsView]

  private val userId = "test-user-id"
  private val client = ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1"))

  private val withClients = UserAnswers(userId, clientLists = Seq(client))
  private val noClients   = UserAnswers(userId)

  private val recoveryUrl     = controllers.routes.JourneyRecoveryController.onPageLoad().url
  private val unauthorisedUrl = controllers.routes.UnauthorisedController.onPageLoad().url

  private def controllerFor(
    isAgent: Boolean,
    answers: Option[UserAnswers],
    sessionService: SessionManagementService = mock[SessionManagementService]
  ) = {
    when(sessionService.get(any[String]())).thenReturn(Future.successful(answers))

    val ctActions = new CTActions(
      new StubIdentifierAction(irAgentReference = if (isAgent) Some("ABC123") else None),
      new DataRetrievalActionImpl(sessionService),
      new DataRequiredActionImpl(),
      new AgentClientOrgAuthorisationGuard(mock[HasClientService])
    )

    new AllClientsController(cc, ctActions, view, sessionService)
  }

  private def get(url: String) = FakeRequest(GET, url)

  "AllClientsController" - {

    "onPageLoad" - {

      "must list the clients stored in the session for an agent" in {
        val result = controllerFor(isAgent = true, Some(withClients)).onPageLoad(None)(get("/view-clients"))

        status(result) mustEqual OK
        contentAsString(result) must include("Acme Ltd")
        contentAsString(result) must include("1234567890")
      }

      "must show an empty list when the session has no clients" in {
        val result = controllerFor(isAgent = true, Some(noClients)).onPageLoad(None)(get("/view-clients"))

        status(result) mustEqual OK
      }

      "must redirect to journey recovery when there is no session" in {
        val result = controllerFor(isAgent = true, None).onPageLoad(None)(get("/view-clients"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl
      }

      "must redirect an organisation to unauthorised" in {
        val result = controllerFor(isAgent = false, Some(withClients)).onPageLoad(None)(get("/view-clients"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl
      }
    }

    "selectClient" - {

      "must create a journey with the selected client" in {
        val sessionService = mock[SessionManagementService]
        val sections       = Json.obj("AgentSelectedClient" -> Json.toJson(client))
        when(sessionService.addJourney(userId, sections)).thenReturn(Future.successful(Some("tab-1")))
        val result         =
          controllerFor(true, Some(withClients), sessionService).selectClient(None, client.utr)(get("/view-client"))
        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.manageClient.routes.ViewClientController
          .onPageLoad(Some("tab-1"))
          .url
        verify(sessionService).addJourney(userId, sections)

      }

      "must update the existing journey without creating another" in {
        val sessionService = mock[SessionManagementService]
        val journey        = JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(client)), Instant.now)
        when(sessionService.setJourneyAnswer(userId, "tab-1", AgentSelectedClientPage, client))
          .thenReturn(Future.successful(Some(journey)))
        val result         =
          controllerFor(true, Some(withClients), sessionService).selectClient(Some("tab-1"), client.utr)(
            get("/view-client")
          )
        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.manageClient.routes.ViewClientController
          .onPageLoad(Some("tab-1"))
          .url
        verify(sessionService, never()).addJourney(any[String](), any[play.api.libs.json.JsObject]())
      }

      "must recover when journey creation returns None" in {
        val sessionService = mock[SessionManagementService]
        when(sessionService.addJourney(userId, Json.obj("AgentSelectedClient" -> Json.toJson(client))))
          .thenReturn(Future.successful(None))
        val result         =
          controllerFor(true, Some(withClients), sessionService).selectClient(None, client.utr)(get("/view-client"))
        redirectLocation(result).value mustEqual recoveryUrl
      }

      "must recover when an existing journey cannot be updated" in {
        val sessionService = mock[SessionManagementService]
        when(sessionService.setJourneyAnswer(userId, "missing", AgentSelectedClientPage, client))
          .thenReturn(Future.successful(None))
        val result         =
          controllerFor(true, Some(withClients), sessionService).selectClient(Some("missing"), client.utr)(
            get("/view-client")
          )
        redirectLocation(result).value mustEqual recoveryUrl
      }

      "must redirect to unauthorised and not save when the UTR is not in the client list" in {
        val sessionService = mock[SessionManagementService]
        val result         = controllerFor(isAgent = true, Some(withClients), sessionService)
          .selectClient(None, "0000000000")(get("/view-clients/0000000000"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl
        verify(sessionService, never()).addJourney(any[String](), any[play.api.libs.json.JsObject]())
      }

      "must redirect an organisation to unauthorised and not save" in {
        val sessionService = mock[SessionManagementService]
        val result         = controllerFor(isAgent = false, Some(withClients), sessionService)
          .selectClient(None, client.utr)(get("/view-clients/1234567890"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl
        verify(sessionService, never()).addJourney(any[String](), any[play.api.libs.json.JsObject]())
      }

      "must redirect to unauthorised and not save when the session has no client list" in {
        val sessionService = mock[SessionManagementService]
        val result         = controllerFor(isAgent = true, Some(noClients), sessionService)
          .selectClient(None, client.utr)(get("/view-clients/1234567890"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl
        verify(sessionService, never()).addJourney(any[String](), any[play.api.libs.json.JsObject]())
      }

      "must redirect to journey recovery and not save when there is no session" in {
        val sessionService = mock[SessionManagementService]
        val result         = controllerFor(isAgent = true, None, sessionService)
          .selectClient(None, client.utr)(get("/view-clients/1234567890"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl
        verify(sessionService, never()).addJourney(any[String](), any[play.api.libs.json.JsObject]())
      }
    }
  }
}
