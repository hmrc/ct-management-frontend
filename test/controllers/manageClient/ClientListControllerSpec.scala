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

import base.SpecBase
import config.FrontendAppConfig
import controllers.actions.*
import forms.{ClientListFilterFormProvider, ClientListFormProvider}
import models.UserAnswers
import models.manageClient.{AllClients, ClientList}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import play.api.libs.json.{JsObject, Json}
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.agentValidation.HasClientService
import services.manageClient.{
  AllClientsService, ClientsByAgentOwnRefService, ClientsByCrnService, ClientsByNameService, ClientsByUtrService
}
import services.session.SessionManagementService
import uk.gov.hmrc.http.HeaderCarrier
import utils.PaginationHelper
import views.html.manageClient.ClientListView

import scala.concurrent.{ExecutionContext, Future}

class ClientListControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[ClientListView]

  private val formProvider =
    application.injector.instanceOf[ClientListFormProvider]

  private val filterByFormProvider =
    application.injector.instanceOf[ClientListFilterFormProvider]

  private val userId    = "test-user-id"
  private val journeyId = "tab-1"

  private val client =
    ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1"))

  private val withClients =
    UserAnswers(userId, clientLists = Seq(client))

  private val recoveryUrl =
    controllers.routes.JourneyRecoveryController.onPageLoad().url

  private val unauthorisedUrl =
    controllers.routes.UnauthorisedController.onPageLoad().url

  private class Fixture {

    val sessionService         = mock[SessionManagementService]
    val allClientsService      = mock[AllClientsService]
    val clientsByNameService   = mock[ClientsByNameService]
    val clientsByCrnService    = mock[ClientsByCrnService]
    val clientsByUtrService    = mock[ClientsByUtrService]
    val clientsByOwnRefService = mock[ClientsByAgentOwnRefService]
    val appConfig              = mock[FrontendAppConfig]

    when(appConfig.paginationPageSize).thenReturn(10)

    val paginationHelper = new PaginationHelper(appConfig)

    def stubUtrLookup(clients: List[ClientList]): Unit =
      when(clientsByUtrService.getClientByUtr(any[String]())(any[HeaderCarrier]()))
        .thenReturn(Future.successful(AllClients(clients.size, clients, Nil)))

    def controller(
      isAgent: Boolean = true,
      answers: Option[UserAnswers] = Some(withClients)
    ): ClientListController = {

      when(sessionService.get(any[String]()))
        .thenReturn(Future.successful(answers))

      val ctActions = new CTActions(
        new StubIdentifierAction(
          irAgentReference = if (isAgent) Some("ABC123") else None
        ),
        new DataRetrievalActionImpl(sessionService),
        new DataRequiredActionImpl(),
        new AgentClientOrgAuthorisationGuard(mock[HasClientService])
      )

      new ClientListController(
        cc,
        ctActions,
        formProvider,
        filterByFormProvider,
        allClientsService,
        clientsByNameService,
        clientsByCrnService,
        clientsByUtrService,
        clientsByOwnRefService,
        view,
        sessionService,
        paginationHelper
      )
    }
  }

  private def get(url: String) = FakeRequest(GET, url)

  private def post(value: String, filter: String) =
    FakeRequest(POST, "/view-clients")
      .withFormUrlEncodedBody(
        "value"  -> value,
        "filter" -> filter
      )

  "ClientListController" - {

    "onPageLoad" - {

      "must redirect to journey recovery when there is no session" in {
        val fixture = new Fixture

        val result = fixture
          .controller(answers = None)
          .onPageLoad(None, None, None, None)(get("/view-clients"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl

        verifyNoInteractions(fixture.allClientsService)
      }

      "must redirect an organisation to unauthorised" in {
        val fixture = new Fixture

        val result = fixture
          .controller(isAgent = false)
          .onPageLoad(None, None, None, None)(get("/view-clients"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl

        verifyNoInteractions(fixture.allClientsService)
      }

      "must redirect to journey recovery when retrieving all clients fails" in {
        val fixture = new Fixture

        when(fixture.allClientsService.getAllClients(any[Int]())(any[HeaderCarrier]()))
          .thenReturn(Future.failed(new RuntimeException("Backend failure")))

        val result = fixture
          .controller()
          .onPageLoad(None, None, None, None)(get("/view-clients"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl
      }

      "must redirect to journey recovery when searching by name fails" in {
        val fixture = new Fixture

        when(
          fixture.clientsByNameService.getClientsByName(
            any[String](),
            any[Int]()
          )(any[HeaderCarrier]())
        )
          .thenReturn(Future.failed(new RuntimeException("Backend failure")))

        val result = fixture
          .controller()
          .onPageLoad(None, None, Some("Acme"), Some("clientName"))(
            get("/view-clients")
          )

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl

        verifyNoInteractions(fixture.allClientsService)
      }
    }

    "onSubmit" - {

      "must redirect to the first page when searching by client name" in {
        val fixture = new Fixture

        val result = fixture
          .controller()
          .onSubmit(Some(3), Some(journeyId))(
            post("Acme", "clientName")
          )

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.ClientListController
            .onPageLoad(
              Some(1),
              Some(journeyId),
              Some("Acme"),
              Some("clientName")
            )
            .url

        verifyNoInteractions(fixture.allClientsService)
        verifyNoInteractions(fixture.clientsByNameService)
      }

      "must redirect to the first page when searching by UTR" in {
        val fixture = new Fixture

        val result = fixture
          .controller()
          .onSubmit(None, Some(journeyId))(
            post(client.utr, "utr")
          )

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.ClientListController
            .onPageLoad(
              Some(1),
              Some(journeyId),
              Some(client.utr),
              Some("utr")
            )
            .url
      }

      "must redirect to the first page when searching by CRN" in {
        val fixture = new Fixture

        val result = fixture
          .controller()
          .onSubmit(None, Some(journeyId))(
            post("12345678", "companyRegNo")
          )

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.ClientListController
            .onPageLoad(
              Some(1),
              Some(journeyId),
              Some("12345678"),
              Some("companyRegNo")
            )
            .url
      }

      "must redirect to the first page when searching by client reference" in {
        val fixture = new Fixture

        val result = fixture
          .controller()
          .onSubmit(None, Some(journeyId))(
            post("REF-1", "clientReference")
          )

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.ClientListController
            .onPageLoad(
              Some(1),
              Some(journeyId),
              Some("REF-1"),
              Some("clientReference")
            )
            .url
      }

      "must redirect to journey recovery when there is no session" in {
        val fixture = new Fixture

        val result = fixture
          .controller(answers = None)
          .onSubmit(None, None)(post("Acme", "clientName"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl

        verifyNoInteractions(fixture.allClientsService)
        verifyNoInteractions(fixture.clientsByNameService)
      }

      "must redirect an organisation to unauthorised" in {
        val fixture = new Fixture

        val result = fixture
          .controller(isAgent = false)
          .onSubmit(None, None)(post("Acme", "clientName"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl

        verifyNoInteractions(fixture.allClientsService)
        verifyNoInteractions(fixture.clientsByNameService)
      }
    }

    "selectClient" - {

      "must create a journey with the selected client" in {
        val fixture = new Fixture
        val answers = Json.obj("AgentSelectedClient" -> Json.toJson(client))

        fixture.stubUtrLookup(List(client))
        when(fixture.sessionService.addJourney(userId, answers))
          .thenReturn(Future.successful(Some(journeyId)))

        val result = fixture
          .controller()
          .selectClient(None, client.utr, Some(false))(get("/view-clients/selected"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.ViewClientController.onPageLoad(Some(journeyId)).url

        verify(fixture.sessionService).addJourney(userId, answers)
      }

      "must redirect to delete client when isDelete is true" in {
        val fixture = new Fixture
        val answers = Json.obj("AgentSelectedClient" -> Json.toJson(client))

        fixture.stubUtrLookup(List(client))
        when(fixture.sessionService.addJourney(userId, answers))
          .thenReturn(Future.successful(Some(journeyId)))

        val result = fixture
          .controller()
          .selectClient(None, client.utr, Some(true))(get("/view-clients/selected"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.DeleteClientController.onPageLoad(Some(journeyId)).url
      }

      "must recover when journey creation returns None" in {
        val fixture = new Fixture

        fixture.stubUtrLookup(List(client))
        when(fixture.sessionService.addJourney(userId, Json.obj("AgentSelectedClient" -> Json.toJson(client))))
          .thenReturn(Future.successful(None))

        val result = fixture
          .controller()
          .selectClient(None, client.utr, Some(false))(get("/view-clients/selected"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl
      }

      "must redirect to unauthorised when the backend returns no matching client" in {
        val fixture = new Fixture

        fixture.stubUtrLookup(Nil)

        val result = fixture
          .controller()
          .selectClient(None, "0000000000", Some(false))(get("/view-clients/selected"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl

        verify(fixture.sessionService, never())
          .addJourney(any[String](), any[JsObject]())
      }

      "must redirect to journey recovery when the client lookup fails" in {
        val fixture = new Fixture

        when(fixture.clientsByUtrService.getClientByUtr(any[String]())(any[HeaderCarrier]()))
          .thenReturn(Future.failed(new RuntimeException("Backend failure")))

        val result = fixture
          .controller()
          .selectClient(None, client.utr, Some(false))(get("/view-clients/selected"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl
      }

      "must redirect an organisation to unauthorised" in {
        val fixture = new Fixture

        val result = fixture
          .controller(isAgent = false)
          .selectClient(None, client.utr, Some(false))(get("/view-clients/selected"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl

        verifyNoInteractions(fixture.clientsByUtrService)
      }

      "must redirect to journey recovery when there is no session" in {
        val fixture = new Fixture

        val result = fixture
          .controller(answers = None)
          .selectClient(None, client.utr, Some(false))(get("/view-clients/selected"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual recoveryUrl

        verifyNoInteractions(fixture.clientsByUtrService)
      }
    }
  }
}
