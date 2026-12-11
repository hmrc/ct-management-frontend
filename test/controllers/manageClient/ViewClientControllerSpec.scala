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
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import models.session.JourneyAnswers
import play.api.libs.json.Json
import java.time.Instant
import services.agentValidation.HasClientService
import views.html.manageClient.ClientView
import services.session.SessionManagementService
import scala.concurrent.{ExecutionContext, Future}

class ViewClientControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[ClientView]

  private val client = ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1"))

  private val other      = ClientList("0987654321", None, "Beta Ltd", None)
  private val withClient = UserAnswers(
    "test-user-id",
    journeys = Map(
      "tab-1" -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(client)), Instant.now),
      "tab-2" -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(other)), Instant.now)
    )
  )
  private val noClient   = UserAnswers("test-user-id", journeys = Map("tab-1" -> JourneyAnswers(Json.obj(), Instant.now)))

  private val clientFound: Future[HasClient] = Future.successful(HasClient(status = true))

  private val unauthorisedUrl    = controllers.routes.UnauthorisedController.onPageLoad().url
  private val journeyRecoveryUrl = controllers.routes.JourneyRecoveryController.onPageLoad().url

  private def controllerFor(
    isAgent: Boolean,
    answers: Option[UserAnswers] = Some(withClient),
    hasClient: Future[HasClient] = clientFound
  ) = {
    val sessionService = mock[SessionManagementService]
    when(sessionService.get(any[String]())).thenReturn(Future.successful(answers))

    val hasClientService = mock[HasClientService]
    when(hasClientService.getHasClient(any())(any())).thenReturn(hasClient)

    new ViewClientController(
      cc,
      new CTActions(
        new StubIdentifierAction(
          irAgentReference = if (isAgent) Some("ABC123") else None
        ),
        new DataRetrievalActionImpl(sessionService),
        new DataRequiredActionImpl(),
        new AgentClientOrgAuthorisationGuard(hasClientService)
      ),
      view
    )
  }

  "ViewClientController" - {

    "when the user is an agent" - {

      "must return OK and show the selected client" in {
        val result = controllerFor(isAgent = true).onPageLoad(Some("tab-1"))(FakeRequest(GET, "/view-client"))

        status(result) mustEqual OK
        contentAsString(result) must include("Acme Ltd")
        contentAsString(result) must include("1234567890")
      }

      "must redirect to journey recovery when no client has been selected" in {
        val result =
          controllerFor(isAgent = true, Some(noClient)).onPageLoad(Some("tab-1"))(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }

      "must redirect to journey recovery when there is no session" in {
        val result = controllerFor(isAgent = true, None).onPageLoad(Some("tab-1"))(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }
    }

    "journey isolation" - {
      "must display the client belonging to the requested tab" in {
        val result = controllerFor(true).onPageLoad(Some("tab-2"))(FakeRequest(GET, "/view-client"))
        status(result) mustEqual OK
        contentAsString(result) must include("Beta Ltd")
        contentAsString(result) must not include "Acme Ltd"
      }
      "must recover for an unknown journey" in {
        val result = controllerFor(true).onPageLoad(Some("missing"))(FakeRequest(GET, "/view-client"))
        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }
      "must recover when no journey ID is supplied" in {
        val result = controllerFor(true).onPageLoad(None)(FakeRequest(GET, "/view-client"))
        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }
    }

    "when the user is not an agent" - {

      "must redirect to UnauthorisedController" in {
        val result = controllerFor(isAgent = false).onPageLoad(Some("tab-1"))(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual unauthorisedUrl
      }
    }
  }
}
