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
import models.manageClient.ClientList
import play.api.test.FakeRequest
import play.api.test.Helpers.*

class ConfirmClientReferenceControllerSpec extends SpecBase {

  private def agentApplication =
    applicationBuilder(identifier = classOf[FakeAgentIdentifierAction]).build()

  private val updatedRef = "newRef"

  val client: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("reg no"),
    companyName = "Company Name LTD",
    agentOwnRef = Some("agent own ref for client")
  )

  "ConfirmClientReference Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = agentApplication

      running(application) {
        val request =
          FakeRequest(GET, controllers.clients.routes.ConfirmClientReferenceController.onPageLoad(updatedRef).url)

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) must include("Client reference")
        contentAsString(result) must include("Edit")
        contentAsString(result) must include(updatedRef)
      }
    }

    "must redirect to ClientReferenceUpdated page for a POST" in {

      val application = agentApplication

      running(application) {
        val request = FakeRequest(POST, controllers.clients.routes.ConfirmClientReferenceController.onSubmit().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.clients.routes.ClientReferenceUpdatedController
          .onPageLoad(client.companyName)
          .url
      }
    }
  }
}
