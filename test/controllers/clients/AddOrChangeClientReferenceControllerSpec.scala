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

package controllers.clients

import base.SpecBase
import controllers.actions.FakeAgentIdentifierAction
import forms.AddOrChangeClientReferenceFormProvider
import org.scalatestplus.mockito.MockitoSugar
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.clients.AddOrChangeClientReferenceView

class AddOrChangeClientReferenceControllerSpec extends SpecBase with MockitoSugar {
  val formProvider = new AddOrChangeClientReferenceFormProvider()
  val form         = formProvider()

  private def agentApplication =
    applicationBuilder(identifier = classOf[FakeAgentIdentifierAction]).build()

  lazy val addOrChangeClientReferenceRoute =
    controllers.clients.routes.AddOrChangeClientReferenceController.onPageLoad().url

  "AddOrChangeClientReference Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = agentApplication

      running(application) {
        val request = FakeRequest(GET, addOrChangeClientReferenceRoute)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[AddOrChangeClientReferenceView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(formProvider.apply())(request, messages(application)).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val application = agentApplication

      running(application) {
        val request =
          FakeRequest(POST, addOrChangeClientReferenceRoute)
            .withFormUrlEncodedBody(("value", "answer"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.clients.routes.ConfirmClientReferenceController
          .onPageLoad("answer")
          .url
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = agentApplication

      running(application) {
        val request =
          FakeRequest(POST, addOrChangeClientReferenceRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[AddOrChangeClientReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(boundForm)(request, messages(application)).toString
      }
    }

    "must return a Bad Request and errors when inputted data matches UTR" in {

      val application = agentApplication

      running(application) {
        val request =
          FakeRequest(POST, addOrChangeClientReferenceRoute)
            .withFormUrlEncodedBody(("value", "123456789"))

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) must include("TODO get error message content for when new ref matches UTR")
      }
    }
  }
}
