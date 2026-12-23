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
import pages.manageClient.DeleteClientReferencePage
import play.api.libs.json.Json
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.session.SessionManagementService
import services.agentValidation.HasClientService
import views.html.manageClient.ClientReferenceDeletedConfirmationView

import scala.concurrent.{ExecutionContext, Future}

class ClientReferenceDeleteConfirmationControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[ClientReferenceDeletedConfirmationView]

  private val journeyId      = "tab-1"
  private val otherJourneyId = "tab-2"

  private val request = FakeRequest(
    GET,
    s"/?journeyId=$journeyId"
  )

  private def answersWithClientReference(
    agentOwnRef: Option[String],
    companyName: String = "Test Company Ltd",
    deletionRecorded: Boolean = true,
    deletedClientUtr: String = "1234567890"
  ): UserAnswers = {

    val client = ClientList(
      utr = "1234567890",
      companyRegNo = None,
      companyName = companyName,
      agentOwnRef = agentOwnRef
    )

    val journey = JourneyAnswers(
      answers = Json.obj(
        "AgentSelectedClient" -> Json.toJson(client)
      )
    )

    val updatedJourney =
      if (deletionRecorded) {
        journey
          .set(
            DeleteClientReferencePage,
            client.copy(
              utr = deletedClientUtr,
              agentOwnRef = Some("ACY-001")
            )
          )
          .get
      } else {
        journey
      }

    UserAnswers(
      id = "test-user-id",
      journeys = Map(
        journeyId -> updatedJourney
      )
    )
  }

  private val withUtr =
    answersWithClientReference(Some("ACY-001"))

  private val noUtr =
    UserAnswers("test-user-id")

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

    new ClientReferenceDeleteConfirmationController(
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

  "ClientReferenceDeleteConfirmationController" - {

    "when the user is an agent" - {

      "must return OK and show the company name for a GET" in {

        val result = controllerFor(isAgent = true)
          .onPageLoad(Some(journeyId))(request)

        val page = contentAsString(result)

        status(result) mustEqual OK

        page must include("Client reference deleted")

        page must include(
          "You have deleted the client reference for Test Company Ltd"
        )

        page must include(
          "It may take up to 1 day for the change to appear."
        )

        page must include("View clients")
      }

      "must HTML-escape the company name" in {

        val result = controllerFor(
          isAgent = true,
          answers = Some(
            answersWithClientReference(
              agentOwnRef = Some("ACY-001"),
              companyName = "Test & Co"
            )
          )
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual OK

        contentAsString(result) must include("Test &amp; Co")
      }

      "must return OK and show the company name when the client reference is not defined" in {

        val result = controllerFor(
          isAgent = true,
          answers = Some(
            answersWithClientReference(None)
          )
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual OK

        contentAsString(result) must include(
          "Client reference deleted"
        )

        contentAsString(result) must include(
          "You have deleted the client reference for Test Company Ltd"
        )
      }

      "must redirect to journey recovery when the journey parameter is missing" in {

        val result = controllerFor(isAgent = true)
          .onPageLoad(None)(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }

      "must redirect to journey recovery when accessed directly without a successful deletion" in {

        val answers = answersWithClientReference(
          agentOwnRef = Some("ACY-001"),
          deletionRecorded = false
        )

        val result = controllerFor(
          isAgent = true,
          answers = Some(answers)
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }

      "must redirect to journey recovery when the deleted client UTR does not match the selected client UTR" in {

        val answers = answersWithClientReference(
          agentOwnRef = None,
          deletedClientUtr = "2222444444"
        )

        val result = controllerFor(
          isAgent = true,
          answers = Some(answers)
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }

      "must redirect to journey recovery when deletion is recorded in another journey" in {

        val currentAnswers = answersWithClientReference(
          agentOwnRef = Some("ACY-001"),
          deletionRecorded = false
        )

        val deletedAnswers = answersWithClientReference(
          agentOwnRef = None,
          deletionRecorded = true
        )

        val answers = currentAnswers.copy(
          journeys = currentAnswers.journeys + (
            otherJourneyId -> deletedAnswers.journeys(journeyId)
          )
        )

        val result = controllerFor(
          isAgent = true,
          answers = Some(answers)
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }
    }

    "client authorisation guard" - {

      "must redirect to unauthorised when the UTR is not associated with the client" in {

        val result = controllerFor(
          isAgent = true,
          hasClient = clientNotFound
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual unauthorisedUrl
      }

      "must redirect to unauthorised when there is no selected client in the journey" in {

        val result = controllerFor(
          isAgent = true,
          answers = Some(noUtr)
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual unauthorisedUrl
      }

      "must redirect to journey recovery when the has-client call fails" in {

        val result = controllerFor(
          isAgent = true,
          hasClient = Future.failed(
            new RuntimeException("upstream")
          )
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual journeyRecoveryUrl
      }

      "must redirect to unauthorised when the journey ID is missing from the request" in {

        val result = controllerFor(isAgent = true)
          .onPageLoad(None)(FakeRequest())

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual unauthorisedUrl
      }
    }
  }
}
