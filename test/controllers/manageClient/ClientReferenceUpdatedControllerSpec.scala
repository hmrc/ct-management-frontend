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
import models.manageClient.ClientList
import models.session.JourneyAnswers
import org.jsoup.Jsoup
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.Application
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.agentValidation.HasClientService

import scala.concurrent.Future

class ClientReferenceUpdatedControllerSpec extends SpecBase with MockitoSugar {

  private val journeyId = "tab-1"

  private val client = ClientList(
    utr = "1234567890",
    companyRegNo = Some("reg no"),
    companyName = "Test Company Ltd",
    agentOwnRef = Some("ACY-001")
  )

  private def journeyAnswers(selectedClient: ClientList): JourneyAnswers =
    JourneyAnswers(
      answers = Json.obj(
        "AgentSelectedClient" -> Json.toJson(selectedClient)
      )
    )

  private val withClient = UserAnswers(
    id = "test-user-id",
    journeys = Map(
      journeyId -> journeyAnswers(client)
    )
  )

  private def agentApplication(
    answers: UserAnswers = withClient
  ): Application = {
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

  private def onPageLoadUrl(id: Option[String]): String =
    controllers.manageClient.routes.ClientReferenceUpdatedController
      .onPageLoad(id)
      .url

  private val journeyRecoveryUrl =
    controllers.routes.JourneyRecoveryController.onPageLoad().url

  "ClientReferenceUpdatedController" - {

    "onPageLoad" - {

      "must return OK and the correct view for a GET" in {
        val application = agentApplication()

        running(application) {
          val request = FakeRequest(GET, onPageLoadUrl(Some(journeyId)))
          val result  = route(application, request).value

          status(result) mustEqual OK

          val page = contentAsString(result)

          page must include(client.companyName)
        }
      }

      "must display the company name from the correct journey" in {
        val secondJourneyId = "tab-2"

        val secondClient = client.copy(
          utr = "9876543210",
          companyName = "Second Company Ltd"
        )

        val answers = withClient.copy(
          journeys = withClient.journeys +
            (secondJourneyId -> journeyAnswers(secondClient))
        )

        val application = agentApplication(answers)

        running(application) {
          val request = FakeRequest(
            GET,
            onPageLoadUrl(Some(secondJourneyId))
          )

          val result = route(application, request).value

          status(result) mustEqual OK

          val page = contentAsString(result)

          page must include(secondClient.companyName)
          page must not include (client.companyName)
        }
      }

      "must display a company name containing special characters" in {
        val selectedClient = client.copy(
          companyName = "ACY & Co"
        )

        val answers = withClient.copy(
          journeys = Map(
            journeyId -> journeyAnswers(selectedClient)
          )
        )

        val application = agentApplication(answers)

        running(application) {
          val request = FakeRequest(GET, onPageLoadUrl(Some(journeyId)))
          val result  = route(application, request).value

          status(result) mustEqual OK

          val page = Jsoup.parse(contentAsString(result))

          page.body().text() must include(selectedClient.companyName)
        }
      }

      "must redirect to journey recovery when the journey ID is missing" in {
        val application = agentApplication()

        running(application) {
          val request = FakeRequest(GET, onPageLoadUrl(None))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }

      "must redirect to journey recovery when the journey does not exist" in {
        val application = agentApplication()

        running(application) {
          val request = FakeRequest(
            GET,
            onPageLoadUrl(Some("invalid-journey"))
          )

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }

      "must redirect to journey recovery when the selected client is missing" in {
        val answers = withClient.copy(
          journeys = Map(
            journeyId -> JourneyAnswers(
              answers = Json.obj()
            )
          )
        )

        val application = agentApplication(answers)

        running(application) {
          val request = FakeRequest(GET, onPageLoadUrl(Some(journeyId)))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }
    }
  }
}
