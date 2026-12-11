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
import forms.AddOrChangeClientReferenceFormProvider
import models.UserAnswers
import models.agentValidation.HasClient
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.agentValidation.HasClientService
import views.html.clients.AddOrChangeClientReferenceView
import models.manageClient.ClientList
import models.session.JourneyAnswers
import play.api.libs.json.Json
import scala.concurrent.Future

class AddOrChangeClientReferenceControllerSpec extends SpecBase with MockitoSugar {

  private val formProvider = new AddOrChangeClientReferenceFormProvider()
  private val form         = formProvider()

  // must match the hardcoded client.utr in the controller
  private val clientUtr = "123456789"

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
    controllers.manageClient.routes.AddOrChangeClientReferenceController.onPageLoad().url

  private lazy val onSubmitUrl =
    controllers.manageClient.routes.AddOrChangeClientReferenceController.onSubmit().url

  "AddOrChangeClientReferenceController" - {

    "onPageLoad" - {
      "must return OK and the correct view for a GET" in {
        val application = agentApplication

        running(application) {
          val request = FakeRequest(GET, onPageLoadUrl)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[AddOrChangeClientReferenceView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form)(request, messages(application)).toString
        }
      }
    }

    "onSubmit" - {
      "must redirect to the confirm page when valid data is submitted" in {
        val application = agentApplication

        running(application) {
          val request = FakeRequest(POST, onSubmitUrl).withFormUrlEncodedBody("value" -> "answer")
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.manageClient.routes.ConfirmClientReferenceController.onPageLoad("answer").url
        }
      }

      "must return a Bad Request and errors when invalid data is submitted" in {
        val application = agentApplication

        running(application) {
          val request   = FakeRequest(POST, onSubmitUrl).withFormUrlEncodedBody("value" -> "")
          val boundForm = form.bind(Map("value" -> ""))
          val view      = application.injector.instanceOf[AddOrChangeClientReferenceView]
          val result    = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(boundForm)(request, messages(application)).toString
        }
      }

      "must return a Bad Request and an error when the reference matches the UTR" in {
        val application = agentApplication

        running(application) {
          val request      = FakeRequest(POST, onSubmitUrl).withFormUrlEncodedBody("value" -> clientUtr)
          val expectedForm = form.withError(
            "fieldName",
            messages(application)("addOrChangeClientReference.error.utrMatch")
          )
          val view         = application.injector.instanceOf[AddOrChangeClientReferenceView]
          val result       = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(expectedForm)(request, messages(application)).toString
        }
      }
    }
  }
}
