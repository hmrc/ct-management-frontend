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
import models.manageClient.ClientList
import models.requests.DataRequest
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.AgentSelectedClientPage
import play.api.mvc.{MessagesControllerComponents, Result, Results}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.manageClient.ClientView

import scala.concurrent.{ExecutionContext, Future}

class ViewClientControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[ClientView]

  private val client = ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1"))

  private val withClient = UserAnswers("test-user-id").set(AgentSelectedClientPage, client).success.value
  private val noClient   = UserAnswers("test-user-id")

  // Stub guard: lets the request through, or blocks it with the given result
  private def guardFor(blockWith: Option[Result] = None): AgentClientOrgAuthorisationGuard =
    new AgentClientOrgAuthorisationGuard(mock[AgentClientAuthorisationGuard]) {
      override def filter[A](request: DataRequest[A]): Future[Option[Result]] =
        Future.successful(blockWith)
    }

  private def controllerFor(
    isAgent: Boolean,
    answers: Option[UserAnswers],
    guard: AgentClientOrgAuthorisationGuard = guardFor()
  ) = {
    val repo = mock[SessionRepository]
    when(repo.get(any[String]())).thenReturn(Future.successful(answers))

    new ViewClientController(
      cc,
      new CTActions(
        new StubIdentifierAction(
          irAgentReference = if (isAgent) Some("ABC123") else None,
          isAgentUser = isAgent
        ),
        new DataRetrievalActionImpl(repo),
        new DataRequiredActionImpl(),
        guard
      ),
      view
    )
  }

  "ViewClientController" - {

    "when the user is an agent" - {

      "must return OK and show the selected client" in {
        val result = controllerFor(isAgent = true, Some(withClient)).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual OK
        contentAsString(result) must include("Acme Ltd")
        contentAsString(result) must include("1234567890")
      }

      "must redirect to journey recovery when no client has been selected" in {
        val result = controllerFor(isAgent = true, Some(noClient)).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }

      "must redirect to journey recovery when there is no session" in {
        val result = controllerFor(isAgent = true, None).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }

      "must return the guard's result and not render the view when the guard blocks the request" in {
        val blocked = Results.Redirect(controllers.routes.UnauthorisedController.onPageLoad())
        val result  = controllerFor(isAgent = true, Some(withClient), guardFor(Some(blocked)))
          .onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
      }
    }

    "when the user is not an agent" - {

      "must redirect to UnauthorisedController" in {
        val result = controllerFor(isAgent = false, Some(withClient)).onPageLoad()(FakeRequest(GET, "/view-client"))

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
      }
    }
  }
}
