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
import controllers.actions.{DataRequiredActionImpl, DataRetrievalActionImpl, StubIdentifierAction}
import controllers.manageClient.AllClientsController
import models.UserAnswers
import models.manageClient.{AllClients, ClientList}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.{AgentSelectedClientPage, AllClientsPage, UtrQuery}
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.manageClient.AllClientsView

import scala.concurrent.{ExecutionContext, Future}

class AllClientsControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[AllClientsView]

  private val client = ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1"))

  private val clients = AllClients(
    1,
    List(client),
    List("A")
  )

  private val withClients = UserAnswers("test-user-id").set(AllClientsPage, clients).success.value
  private val noClients   = UserAnswers("test-user-id")

  private def controllerFor(
    isAgent: Boolean,
    answers: Option[UserAnswers],
    repo: SessionRepository = mock[SessionRepository]
  ) = {
    when(repo.get(any[String]())).thenReturn(Future.successful(answers))
    when(repo.set(any[UserAnswers]())).thenReturn(Future.successful(true))

    new AllClientsController(
      cc,
      new StubIdentifierAction(
        irAgentReference = if (isAgent) Some("ABC123") else None,
        isAgentUser = isAgent
      ),
      new DataRetrievalActionImpl(repo),
      new DataRequiredActionImpl(),
      view,
      repo
    )
  }

  "AllClientsController" - {

    "must list the clients stored in the session for an agent" in {
      val result = controllerFor(true, Some(withClients)).onPageLoad()(FakeRequest(GET, "/view-clients"))

      status(result) mustEqual OK
      contentAsString(result) must include("Acme Ltd")
      contentAsString(result) must include("1234567890")
    }

    "must redirect to journey recovery when the session has no client list" in {
      val result = controllerFor(true, Some(noClients)).onPageLoad()(FakeRequest(GET, "/view-clients"))

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
    }

    "must redirect to journey recovery when there is no session" in {
      val result = controllerFor(true, None).onPageLoad()(FakeRequest(GET, "/view-clients"))

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
    }

    "must redirect an organisation to unauthorised" in {
      val result = controllerFor(false, Some(withClients)).onPageLoad()(FakeRequest(GET, "/view-clients"))

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
    }

    "selectClient" - {

      "must store the selected client and UTR then redirect to view client for an agent" in {
        val repo   = mock[SessionRepository]
        val result = controllerFor(true, Some(withClients), repo).selectClient(client.utr)(
          FakeRequest(GET, "/view-clients/1234567890")
        )

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.manageClient.routes.ViewClientController.onPageLoad().url

        val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(repo, times(1)).set(captor.capture())
        captor.getValue.get(AgentSelectedClientPage).value mustEqual client
        captor.getValue.get(UtrQuery).value mustEqual client.utr
      }

      "must redirect to unauthorised and not save when the UTR is not in the client list" in {
        val repo   = mock[SessionRepository]
        val result = controllerFor(true, Some(withClients), repo).selectClient("0000000000")(
          FakeRequest(GET, "/view-clients/0000000000")
        )

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
        verify(repo, never()).set(any[UserAnswers]())
      }

      "must redirect an organisation to unauthorised and not save" in {
        val repo   = mock[SessionRepository]
        val result = controllerFor(false, Some(withClients), repo).selectClient(client.utr)(
          FakeRequest(GET, "/view-clients/1234567890")
        )

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
        verify(repo, never()).set(any[UserAnswers]())
      }

      "must redirect to journey recovery and not save when the session has no client list" in {
        val repo   = mock[SessionRepository]
        val result = controllerFor(true, Some(noClients), repo).selectClient(client.utr)(
          FakeRequest(GET, "/view-clients/1234567890")
        )

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        verify(repo, never()).set(any[UserAnswers]())
      }

      "must redirect to journey recovery when there is no session" in {
        val repo   = mock[SessionRepository]
        val result =
          controllerFor(true, None, repo).selectClient(client.utr)(FakeRequest(GET, "/view-clients/1234567890"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        verify(repo, never()).set(any[UserAnswers]())
      }
    }
  }
}
