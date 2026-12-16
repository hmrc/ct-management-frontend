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
import org.scalactic.Prettifier.default
import pages.AddOrChangeClientReferencePage
import play.api.libs.json.Json

import scala.concurrent.Future

class ConfirmClientReferenceControllerSpec extends SpecBase with MockitoSugar {

  private val updatedRef = "newRef"
  private val journeyId  = "tab-1"

  private val client: ClientList = ClientList(
    utr = "1234567890",
    companyRegNo = Some("reg no"),
    companyName = "Company Name LTD",
    agentOwnRef = Some("agent own ref for client")
  )

  private val journey = JourneyAnswers(
    answers = Json.obj(
      "AgentSelectedClient" -> Json.toJson(client)
    )
  ).set(AddOrChangeClientReferencePage, updatedRef).get

  private val withUtr = UserAnswers(
    id = "test-user-id",
    journeys = Map(
      journeyId -> journey
    )
  )

  private def agentApplication(
    answers: UserAnswers = withUtr
  ) = {
    val hasClientService = mock[HasClientService]

    when(hasClientService.getHasClient(any())(any()))
      .thenReturn(Future.successful(HasClient(status = true)))

    applicationBuilder(
      userAnswers = Some(answers),
      identifier = classOf[FakeAgentIdentifierAction]
    ).overrides(
      bind[HasClientService].toInstance(hasClientService)
    ).build()
  }

  private lazy val onPageLoadUrl =
    controllers.manageClient.routes.ConfirmClientReferenceController
      .onPageLoad(Some(journeyId))
      .url

  private lazy val onSubmitUrl =
    controllers.manageClient.routes.ConfirmClientReferenceController
      .onSubmit(Some(journeyId))
      .url

  private val journeyRecoveryUrl =
    controllers.routes.JourneyRecoveryController.onPageLoad().url

  "ConfirmClientReferenceController" - {

    "onPageLoad" - {

      "must return OK and the correct view for a GET" in {
        val application = agentApplication()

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

      "must redirect to journey recovery when the updated reference is missing" in {
        val answers = UserAnswers(
          id = "test-user-id",
          journeys = Map(
            journeyId -> JourneyAnswers(
              answers = Json.obj(
                "AgentSelectedClient" -> Json.toJson(client)
              )
            )
          )
        )

        val application = agentApplication(answers)

        running(application) {
          val request = FakeRequest(GET, onPageLoadUrl)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }
    }

    "onSubmit" - {

      "must redirect to the ClientReferenceUpdated page for a POST" in {
        val application = agentApplication()

        running(application) {
          val request = FakeRequest(POST, onSubmitUrl)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.manageClient.routes.ClientReferenceUpdatedController
              .onPageLoad(journeyId)
              .url
        }
      }

      "must redirect to journey recovery when the updated reference is missing" in {
        val answers = UserAnswers(
          id = "test-user-id",
          journeys = Map(
            journeyId -> JourneyAnswers(
              answers = Json.obj(
                "AgentSelectedClient" -> Json.toJson(client)
              )
            )
          )
        )

        val application = agentApplication(answers)

        running(application) {
          val request = FakeRequest(POST, onSubmitUrl)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }
    }
  }
}
