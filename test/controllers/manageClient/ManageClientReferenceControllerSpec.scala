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
import models.UserAnswers
import models.manageClient.ClientList
import models.requests.DataRequest
import models.session.JourneyAnswers
import org.scalatestplus.mockito.MockitoSugar
import play.api.{Application, inject}
import play.api.libs.json.Json
import play.api.mvc.AnyContent
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.session.SessionManagementService

import java.time.Instant

class ManageClientReferenceControllerSpec extends SpecBase with MockitoSugar {

  private trait Fixture {
    val mockRepository: SessionRepository            = mock[SessionRepository]
    val mockSessionService: SessionManagementService = mock[SessionManagementService]

    val application: Application = applicationBuilderWithAuthGuard(true)
      .overrides(inject.bind[SessionRepository].toInstance(mockRepository))
      .build()

    val utr = "12345678"

    val testClientName  = "Rubix Solutions"
    val testAgentOwnRef = Some("REF-01")

    private val client      = ClientList(utr, None, testClientName, testAgentOwnRef)
    private val clientNoRef = ClientList(utr, None, testClientName, None)

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    val journeyId = "123"

    private val journeys: Map[String, JourneyAnswers] = Map(
      journeyId -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(client)), now)
    )

    private val journeysNoRef: Map[String, JourneyAnswers] = Map(
      journeyId -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(clientNoRef)), now)
    )

    val userAnswers: UserAnswers = UserAnswers(
      id = "id",
      journeys = journeys
    )

    val userAnswersWithoutSelectedClient: UserAnswers =
      UserAnswers(
        id = "id",
        journeys = Map(
          journeyId -> JourneyAnswers(Json.obj(), now)
        )
      )

    val userAnswersNoRef: UserAnswers = UserAnswers(
      id = "id",
      journeys = journeysNoRef
    )

    val onPageLoad: String                 =
      controllers.manageClient.routes.ManageClientReferenceController.onPageLoad(Some(journeyId)).url
    val onPageLoadWithoutJourneyId: String =
      controllers.manageClient.routes.ManageClientReferenceController.onPageLoad(None).url

    val fakeDataRequest: DataRequest[AnyContent] =
      DataRequest(
        request = FakeRequest(),
        userId = "user-id",
        userAnswers = userAnswers,
        utr = Some("1234567890"),
        irAgentReference = Some("IR-AGENT-REF")
      )
  }

  "ManageClientReferenceController" - {

    "onPageLoad" - {

      "must return OK and the correct view when journeyId and JourneyAnswers can be retrieved from request" in new Fixture {

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoad)
          val result  = route(application, request).value

          val page = contentAsString(result)

          status(result) mustEqual OK
          page must include("Manage your client reference")
          page must include("Client name")
          page must include("Corporation Tax reference")
          page must include("Client reference")
        }
      }

      "must return OK and correct view including agent own ref for a GET when user is an agent and ref is present" in new Fixture {
        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoad)
          val result  = route(application, request).value

          val page = contentAsString(result)

          status(result) mustEqual OK
          page must include("Change")
          page must include("Delete")
          page must include("REF-01")
        }
      }

      "must return OK and correct view not including agent own ref for a GET when user is an agent and ref is not present" in new Fixture {
        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswersNoRef))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoad)
          val result  = route(application, request).value

          val page = contentAsString(result)

          status(result) mustEqual OK
          page must include("Add client reference")
          page must not include "Agent-Ref"
        }

      }

      "must redirect to journey recovery when journey id is missing " in new Fixture {
        val emptyUserAnswers: UserAnswers     = UserAnswers("id")
        override val application: Application = applicationBuilderWithAuthGuard(true, Some(emptyUserAnswers))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoadWithoutJourneyId)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
        }
      }

    }
  }
}
