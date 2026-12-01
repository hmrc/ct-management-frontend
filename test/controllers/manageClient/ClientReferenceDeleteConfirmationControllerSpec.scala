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
import controllers.actions.{DataRequiredActionImpl, DataRetrievalActionImpl, StubIdentifierAction}
import models.UserAnswers
import views.html.manageClient.ClientReferenceDeletedConfirmationView
//import models.manageClient.ClientList
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
//import pages.manageClient.DeletedClientListPage
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository

import scala.concurrent.{ExecutionContext, Future}

class ClientReferenceDeleteConfirmationControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[ClientReferenceDeletedConfirmationView]

  private def controllerFor(isAgent: Boolean) = {
    val repo = mock[SessionRepository]
    when(repo.get(any[String]())).thenReturn(Future.successful(Some(UserAnswers("test-user-id"))))

    new ClientReferenceDeleteConfirmationController(
      cc,
      new StubIdentifierAction(
        irAgentReference = if (isAgent) Some("ABC123") else None,
        isAgentUser = isAgent
      ),
      new DataRetrievalActionImpl(repo),
      new DataRequiredActionImpl(),
      view
    )
  }

  "ClientReferenceDeleteConfirmationController" - {

    "when the user is an agent" - {

      "must return OK and show the client reference for a GET" in {
        val result = controllerFor(isAgent = true).onPageLoad("ACY-001")(FakeRequest())

        val page = contentAsString(result)

        status(result) mustEqual OK
        page must include("Client reference deleted")
        page must include("You have deleted the client reference for ACY-001")
        page must include("It may take up to 1 day for the change to appear.")
        page must include("View clients")
      }

      "must HTML-escape the client reference" in {
        val result = controllerFor(isAgent = true).onPageLoad("ACY & Co")(FakeRequest())

        status(result) mustEqual OK
        contentAsString(result) must include("ACY &amp; Co")
      }

    }

    "when the user is not an agent" - {

      "must redirect to UnauthorisedController" in {
        // default FakeIdentifierAction has no agent reference
        val result = controllerFor(isAgent = false).onPageLoad("ACY-001")(FakeRequest())

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
      }
    }

  }
}
