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
import controllers.actions.{AgentClientOrgAuthorisationGuard, CTActions, DataRequiredActionImpl, DataRetrievalActionImpl, StubIdentifierAction}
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
import services.agentValidation.HasClientService
import services.session.SessionManagementService
import views.html.manageClient.ManageClientReferenceView

import scala.concurrent.{ExecutionContext, Future}

class ManageClientReferenceControllerSpec extends SpecBase with MockitoSugar {
  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()

  private val cc =
    application.injector.instanceOf[MessagesControllerComponents]

  private val view =
    application.injector.instanceOf[ManageClientReferenceView]

  private val journeyId = "tab-1"

  private val request = FakeRequest(
    "GET",
    s"/?journeyId=$journeyId"
  )

  private def answersWithClient(
                                 companyName: String,
                                 agentOwnRef: Option[String]
                               ): UserAnswers =
    UserAnswers(
      id = "test-user-id",
      journeys = Map(
        journeyId -> JourneyAnswers(
          answers = Json.obj(
            "AgentSelectedClient" -> Json.toJson(
              ClientList(
                utr = "1234567890",
                companyRegNo = None,
                companyName = companyName,
                agentOwnRef = agentOwnRef
              )
            )
          )
        )
      )
    )

  private val noUtr = UserAnswers("test-user-id")
  
  private val unauthorisedUrl =
    controllers.routes.UnauthorisedController.onPageLoad().url
    
  private val withUtrAndRef =
    answersWithClient("ACY-001", Some("Agent-Ref"))

  private val withNoRef =
    answersWithClient("ACY-001", None)

  private val clientFound: Future[HasClient] =
    Future.successful(HasClient(status = true))

  private val clientNotFound: Future[HasClient] =
    Future.successful(HasClient(status = false))

  private val journeyRecoveryUrl =
    controllers.routes.JourneyRecoveryController.onPageLoad().url
    

  private def controllerFor(
                             isAgent: Boolean,
                             answers: Option[UserAnswers] = Some(withUtrAndRef),
                             hasClient: Future[HasClient] = clientFound
                           ) = {

    val sessionService = mock[SessionManagementService]

    when(sessionService.get(any[String]()))
      .thenReturn(Future.successful(answers))

    val hasClientService = mock[HasClientService]

    when(hasClientService.getHasClient(any())(any()))
      .thenReturn(hasClient)

    new ManageClientReferenceController(
      new CTActions(
        new StubIdentifierAction(
          irAgentReference = if (isAgent) Some("ABC123") else None
        ),
        new DataRetrievalActionImpl(sessionService),
        new DataRequiredActionImpl(),
        new AgentClientOrgAuthorisationGuard(hasClientService)
      ),
      cc,
      view
    )
  }


  "ManageClientReferenceController" - {

    "onPageLoad" - {

      "must return OK and correct view for a GET when user is an agent" in {
        val result = controllerFor(isAgent = true)
          .onPageLoad(Some(journeyId))(request)

        val page = contentAsString(result)

        status(result) mustEqual OK
        page must include("Manage your client reference")
        page must include("Client name")
        page must include("Corporation Tax reference")
        page must include("Client reference")
      }

      "must return OK and correct view including agent own ref for a GET when user is an agent and ref is present" in {
        val result = controllerFor(isAgent = true)
          .onPageLoad(Some(journeyId))(request)

        val page = contentAsString(result)

        status(result) mustEqual OK
        page must include("Change")
        page must include("Delete")
        page must include("Agent-Ref")
      }

      "must return OK and correct view not including agent own ref for a GET when user is an agent and ref is not present" in {
        val result = controllerFor(isAgent = true, answers = Some(withNoRef))
          .onPageLoad(Some(journeyId))(request)

        val page = contentAsString(result)

        status(result) mustEqual OK
        page must include("Add client reference")
        page must not include("Agent-Ref")
      }

      "must redirect to journey recovery when the journey parameter is missing" in {
        val result = controllerFor(isAgent = true)
          .onPageLoad(None)(request)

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
          hasClient = Future.failed(new RuntimeException("upstream"))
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
