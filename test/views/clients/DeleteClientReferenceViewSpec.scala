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

package views.clients

import base.SpecBase
import controllers.manageClient.routes
import forms.DeleteClientReferenceFormProvider
import models.manageClient.{ClientList, DeleteClientReference}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import viewmodels.manageClient.DeleteClientReferenceViewModel
import views.html.manageClient.DeleteClientReferenceView

class DeleteClientReferenceViewSpec extends SpecBase {

  private val journeyId = "tab-1"

  private val client = ClientList(
    utr = "1111444444",
    companyRegNo = Some("12345678"),
    companyName = "Test Company Ltd",
    agentOwnRef = Some("REF-001")
  )

  private val clientName = client.companyName

  private val formProvider =
    new DeleteClientReferenceFormProvider()

  private val postAction =
    routes.DeleteClientReferenceController
      .onSubmit(Some(journeyId))

  "DeleteClientReferenceView" - {

    "must display the correct heading, radios and submit action" in {

      val application = applicationBuilder().build()

      running(application) {

        implicit val msgs = messages(application)

        implicit val request =
          FakeRequest(GET, s"/?journeyId=$journeyId")

        val view =
          application.injector.instanceOf[
            DeleteClientReferenceView
          ]

        val model = DeleteClientReferenceViewModel.from(
          client,
          journeyId,
          formProvider(clientName)
        )

        val doc: Document =
          Jsoup.parse(view(model).toString)

        doc.select("h1").text() mustEqual
          msgs(
            "manageClient.deleteClientReference.heading",
            clientName
          )

        doc
          .select("input[type=radio][value=true]")
          .size() mustEqual 1

        doc
          .select("input[type=radio][value=false]")
          .size() mustEqual 1

        doc.select("form").attr("action") mustEqual
          postAction.url

        doc.select("form").attr("method") mustEqual
          "POST"

        doc.select("button[type=submit]").text() mustEqual
          msgs("site.confirm")

        doc.select(".govuk-error-summary").size() mustEqual 0
      }
    }

    "must display validation errors and retain the journey ID" in {

      val application = applicationBuilder().build()

      running(application) {

        implicit val msgs = messages(application)

        implicit val request =
          FakeRequest(GET, s"/?journeyId=$journeyId")

        val view =
          application.injector.instanceOf[
            DeleteClientReferenceView
          ]

        val formWithErrors =
          formProvider(clientName)
            .bind(Map("value" -> ""))

        val model = DeleteClientReferenceViewModel.from(
          client,
          journeyId,
          formWithErrors
        )

        val doc: Document =
          Jsoup.parse(view(model).toString)

        doc.select(".govuk-error-summary").size() mustEqual 1

        doc.select(".govuk-error-summary").text() must include(
          msgs(
            "manageClient.deleteClientReference.error.required",
            clientName
          )
        )

        doc.select(".govuk-error-message").size() mustEqual 1

        doc.select("form").attr("action") mustEqual
          postAction.url

        doc.select("h1").text() mustEqual
          msgs(
            "manageClient.deleteClientReference.heading",
            clientName
          )

        doc.select("input[type=radio]").size() mustEqual 2
      }
    }

    "must display the radio buttons inline" in {

      val application = applicationBuilder().build()

      running(application) {

        implicit val msgs = messages(application)

        implicit val request =
          FakeRequest(GET, s"/?journeyId=$journeyId")

        val view =
          application.injector.instanceOf[
            DeleteClientReferenceView
          ]

        val model = DeleteClientReferenceViewModel.from(
          client,
          journeyId,
          formProvider(clientName)
        )

        val doc: Document =
          Jsoup.parse(view(model).toString)

        doc.select(".govuk-radios--inline").size() mustEqual 1
      }
    }

    "must not select any radio button when the form is empty" in {

      val application = applicationBuilder().build()

      running(application) {

        implicit val msgs = messages(application)

        implicit val request =
          FakeRequest(GET, s"/?journeyId=$journeyId")

        val view =
          application.injector.instanceOf[
            DeleteClientReferenceView
          ]

        val model = DeleteClientReferenceViewModel.from(
          client,
          journeyId,
          formProvider(clientName)
        )

        val doc: Document =
          Jsoup.parse(view(model).toString)

        doc
          .select("input[type=radio][checked]")
          .size() mustEqual 0
      }
    }

    "must select Yes when the form contains Yes" in {

      val application = applicationBuilder().build()

      running(application) {

        implicit val msgs = messages(application)

        implicit val request =
          FakeRequest(GET, s"/?journeyId=$journeyId")

        val view =
          application.injector.instanceOf[
            DeleteClientReferenceView
          ]

        val form =
          formProvider(clientName)
            .fill(DeleteClientReference.Yes)

        val model = DeleteClientReferenceViewModel.from(
          client,
          journeyId,
          form
        )

        val doc: Document =
          Jsoup.parse(view(model).toString)

        doc
          .select("input[type=radio][value=true][checked]")
          .size() mustEqual 1

        doc
          .select("input[type=radio][value=false][checked]")
          .size() mustEqual 0
      }
    }

    "must select No when the form contains No" in {

      val application = applicationBuilder().build()

      running(application) {

        implicit val msgs = messages(application)

        implicit val request =
          FakeRequest(GET, s"/?journeyId=$journeyId")

        val view =
          application.injector.instanceOf[
            DeleteClientReferenceView
          ]

        val form =
          formProvider(clientName)
            .fill(DeleteClientReference.No)

        val model = DeleteClientReferenceViewModel.from(
          client,
          journeyId,
          form
        )

        val doc: Document =
          Jsoup.parse(view(model).toString)

        doc
          .select("input[type=radio][value=false][checked]")
          .size() mustEqual 1

        doc
          .select("input[type=radio][value=true][checked]")
          .size() mustEqual 0
      }
    }
  }
}
