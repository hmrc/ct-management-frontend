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
import controllers.actions.FakeAgentIdentifierAction
import models.UserAnswers
import models.agentValidation.HasClient
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.agentValidation.HasClientService
import models.manageClient.ClientList
import models.session.JourneyAnswers
import play.api.libs.json.Json
import scala.concurrent.Future

class ConfirmClientReferenceControllerSpec extends SpecBase with MockitoSugar {

  private val updatedRef = "newRef"

  // must match the hardcoded client in the controller until the session lookup replaces it
  /* private val client: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("reg no"),
    companyName = "Company Name LTD",
    agentOwnRef = Some("agent own ref for client")
  )*/

  private val journeyId = "tab-1"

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

  private def agentApplication = {
    val hasClientService = mock[HasClientService]
    when(hasClientService.getHasClient(any())(any()))
      .thenReturn(Future.successful(HasClient(status = true)))

    applicationBuilder(
      userAnswers = Some(withUtr),
      identifier = classOf[FakeAgentIdentifierAction]
    ).overrides(bind[HasClientService].toInstance(hasClientService))
      .build()
  }

  private lazy val onPageLoadUrl =
    controllers.manageClient.routes.ConfirmClientReferenceController.onPageLoad(updatedRef).url

  private lazy val onSubmitUrl =
    controllers.manageClient.routes.ConfirmClientReferenceController.onSubmit().url

  "ConfirmClientReferenceController" - {

    "onPageLoad" - {

      "must return OK and the correct view for a GET" in {
        val application = agentApplication

        running(application) {
          val request = FakeRequest(GET, onPageLoadUrl)
          val result  = route(application, request).value
          val page    = contentAsString(result)

          status(result) mustEqual OK
          page must include("Client reference")
          page must include("Edit")
          page must include(updatedRef)
        }
      }
    }

    "onSubmit" - {

      "must redirect to the ClientReferenceUpdated page for a POST" in {
        val application = agentApplication

        running(application) {
          val request = FakeRequest(POST, onSubmitUrl)
          val result  = route(application, request).value
//todo fix the below test to carry journy id when merged
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.manageClient.routes.ClientReferenceUpdatedController
              .onPageLoad(None)
              .url
        }
      }
    }
  }
}
