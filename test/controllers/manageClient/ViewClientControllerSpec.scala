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
import controllers.manageClient.ViewClientController
import models.agentValidation.HasClient // adjust to the real package of HasClient
import models.UserAnswers
import models.manageClient.ClientList
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.{AgentSelectedClientPage, UtrQuery}
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.agentValidation.HasClientService // adjust to the real package
import views.html.manageClient.ClientView

import scala.concurrent.{ExecutionContext, Future}

class ViewClientControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[ClientView]

  private val client = ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1"))

  // Agent has selected a client and the UTR is stored
  private val withClient = UserAnswers("test-user-id")
    .set(AgentSelectedClientPage, client)
    .success
    .value
    .set(UtrQuery, client.utr)
    .success
    .value

  // UTR in session (so the guard can run) but no selected client
  private val utrOnly = UserAnswers("test-user-id").set(UtrQuery, client.utr).success.value

  // Neither UTR nor client in session
  private val noUtr = UserAnswers("test-user-id")

  private val clientFound: Future[HasClient]    = Future.successful(HasClient(status = true))
  private val clientNotFound: Future[HasClient] = Future.successful(HasClient(status = false))

  private def controllerFor(
    isAgent: Boolean,
    answers: Option[UserAnswers],
    hasClient: Future[HasClient] = clientFound
  ) = {
    val repo = mock[SessionRepository]
    when(repo.get(any[String]())).thenReturn(Future.successful(answers))

    val hasClientService = mock[HasClientService]
    when(hasClientService.getHasClient(any())(any())).thenReturn(hasClient)

    new ViewClientController(
      cc,
      new StubIdentifierAction(
        irAgentReference = if (isAgent) Some("ABC123") else None,
        isAgentUser = isAgent
      ),
      new DataRetrievalActionImpl(repo),
      new DataRequiredActionImpl(),
      new AgentClientOrgAuthorisationGuard(new AgentClientAuthorisationGuard(hasClientService)),
      view
    )
  }

  "ViewClientController" - {

    "must show the selected client for an agent whose client check passes" in {
      val result = controllerFor(true, Some(withClient)).onPageLoad()(FakeRequest(GET, "/view-client"))

      status(result) mustEqual OK
      contentAsString(result) must include("Acme Ltd")
    }

    "must redirect to journey recovery when no client has been selected" in {
      val result = controllerFor(true, Some(utrOnly)).onPageLoad()(FakeRequest(GET, "/view-client"))

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
    }

    "must redirect to journey recovery when there is no session" in {
      val result = controllerFor(true, None).onPageLoad()(FakeRequest(GET, "/view-client"))

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
    }

    "must redirect an organisation to unauthorised" in {
      val result = controllerFor(false, Some(withClient)).onPageLoad()(FakeRequest(GET, "/view-client"))

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
    }

    "client authorisation guard" - {

      "must redirect an agent to unauthorised when the UTR is not associated with the client" in {
        val result = controllerFor(true, Some(withClient), clientNotFound)
          .onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
      }

      "must redirect an agent to unauthorised when there is no UTR in the session" in {
        val result = controllerFor(true, Some(noUtr)).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
      }

      "must redirect an agent to journey recovery when the has-client call fails" in {
        val result = controllerFor(true, Some(withClient), Future.failed(new RuntimeException("upstream error")))
          .onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }
  }
}
