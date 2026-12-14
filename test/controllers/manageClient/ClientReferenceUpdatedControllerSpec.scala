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
import models.session.JourneyAnswers
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.libs.json.Json
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.session.SessionManagementService
import services.agentValidation.HasClientService
import views.html.manageClient.ClientReferenceUpdatedView

import scala.concurrent.{ExecutionContext, Future}

class ClientReferenceUpdatedControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[ClientReferenceUpdatedView]

  private val journeyId = "tab-1"

  private val request = FakeRequest(
    GET,
    s"/?journeyId=$journeyId"
  )

  private val withUtr = UserAnswers(
    id = "test-user-id",
    journeys = Map(
      journeyId -> JourneyAnswers(
        answers = Json.obj(
          "AgentSelectedClient" -> Json.toJson(
            ClientList(
              utr = "1234567890",
              companyRegNo = None,
              companyName = "Test Company Ltd",
              agentOwnRef = None
            )
          )
        )
      )
    )
  )

  private val noUtr = UserAnswers("test-user-id")

  private val clientFound: Future[HasClient] =
    Future.successful(HasClient(status = true))

  private val clientNotFound: Future[HasClient] =
    Future.successful(HasClient(status = false))

  private val unauthorisedUrl =
    controllers.routes.UnauthorisedController.onPageLoad().url

  private val journeyRecoveryUrl =
    controllers.routes.JourneyRecoveryController.onPageLoad().url

  private def controllerFor(
    isAgent: Boolean,
    answers: Option[UserAnswers] = Some(withUtr),
    hasClient: Future[HasClient] = clientFound
  ) = {

    val sessionService = mock[SessionManagementService]

    when(sessionService.get(any[String]()))
      .thenReturn(Future.successful(answers))

    val hasClientService = mock[HasClientService]

    when(hasClientService.getHasClient(any())(any()))
      .thenReturn(hasClient)

    new ClientReferenceUpdatedController(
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

  "ClientReferenceUpdatedController" - {

    "when the user is an agent" - {

      "must return OK and show the client reference for a GET" in {

        val result = controllerFor(isAgent = true)
          .onPageLoad("ACY-001")(request)

        val page = contentAsString(result)

        status(result) mustEqual OK

        page must include("Client reference updated")
        page must include("You have updated the client reference for ACY-001")
        page must include("It may take up to 1 day for the change to appear.")
        page must include("View clients")
      }

      "must HTML-escape the client reference" in {

        val result = controllerFor(isAgent = true)
          .onPageLoad("ACY & Co")(request)

        status(result) mustEqual OK

        contentAsString(result) must include("ACY &amp; Co")
      }
    }

    "client authorisation guard" - {

      "must redirect to unauthorised when the UTR is not associated with the client" in {

        val result = controllerFor(
          isAgent = true,
          hasClient = clientNotFound
        ).onPageLoad("ACY-001")(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual unauthorisedUrl
      }

      "must redirect to unauthorised when there is no UTR in the session" in {

        val result = controllerFor(
          isAgent = true,
          answers = Some(noUtr)
        ).onPageLoad("ACY-001")(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual unauthorisedUrl
      }

      "must redirect to journey recovery when the has-client call fails" in {

        val result = controllerFor(
          isAgent = true,
          hasClient = Future.failed(new RuntimeException("upstream"))
        ).onPageLoad("ACY-001")(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }

      "must redirect to unauthorised when the journey ID is missing" in {

        val result = controllerFor(isAgent = true)
          .onPageLoad("ACY-001")(FakeRequest())

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual unauthorisedUrl
      }
    }
  }
}
