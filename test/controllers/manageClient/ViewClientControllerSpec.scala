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
import controllers.actions.*
import models.UserAnswers
import models.agentValidation.HasClient
import models.manageClient.ClientList
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.{AgentSelectedClientPage, UtrQuery}
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.agentValidation.HasClientService
import views.html.manageClient.ClientView

import scala.concurrent.{ExecutionContext, Future}

class ViewClientControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[ClientView]

  private val client = ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1"))

  // the guard needs the UTR; the controller needs the selected client
  private val withClient = UserAnswers("test-user-id")
    .set(UtrQuery, client.utr)
    .flatMap(_.set(AgentSelectedClientPage, client))
    .success
    .value
  private val noClient   = UserAnswers("test-user-id").set(UtrQuery, client.utr).success.value
  private val noUtr      = UserAnswers("test-user-id")

  private val clientFound: Future[HasClient]    = Future.successful(HasClient(status = true))
  private val clientNotFound: Future[HasClient] = Future.successful(HasClient(status = false))

  private val unauthorisedUrl    = controllers.routes.UnauthorisedController.onPageLoad().url
  private val journeyRecoveryUrl = controllers.routes.JourneyRecoveryController.onPageLoad().url

  private def controllerFor(
    isAgent: Boolean,
    answers: Option[UserAnswers] = Some(withClient),
    hasClient: Future[HasClient] = clientFound
  ) = {
    val repo = mock[SessionRepository]
    when(repo.get(any[String]())).thenReturn(Future.successful(answers))

    val hasClientService = mock[HasClientService]
    when(hasClientService.getHasClient(any())(any())).thenReturn(hasClient)

    new ViewClientController(
      cc,
      new CTActions(
        new StubIdentifierAction(
          irAgentReference = if (isAgent) Some("ABC123") else None,
          isAgentUser = isAgent
        ),
        new DataRetrievalActionImpl(repo),
        new DataRequiredActionImpl(),
        new AgentClientOrgAuthorisationGuard(new AgentClientAuthorisationGuard(hasClientService))
      ),
      view
    )
  }

  "ViewClientController" - {

    "when the user is an agent" - {

      "must return OK and show the selected client" in {
        val result = controllerFor(isAgent = true).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual OK
        contentAsString(result) must include("Acme Ltd")
        contentAsString(result) must include("1234567890")
      }

      "must redirect to journey recovery when no client has been selected" in {
        val result = controllerFor(isAgent = true, Some(noClient)).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }

      "must redirect to journey recovery when there is no session" in {
        val result = controllerFor(isAgent = true, None).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }
    }

    "client authorisation guard" - {

      "must redirect to unauthorised when the UTR is not associated with the client" in {
        val result =
          controllerFor(isAgent = true, hasClient = clientNotFound).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl
      }

      "must redirect to unauthorised when there is no UTR in the session" in {
        val result = controllerFor(isAgent = true, Some(noUtr)).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl
      }

      "must redirect to journey recovery when the has-client call fails" in {
        val result = controllerFor(isAgent = true, hasClient = Future.failed(new RuntimeException("upstream")))
          .onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }
    }

    "when the user is not an agent" - {

      "must redirect to UnauthorisedController" in {
        val result = controllerFor(isAgent = false).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl
      }
    }
  }
}
