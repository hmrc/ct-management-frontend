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
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.manageClient.DeleteClientReferenceView

class DeleteClientReferenceViewSpec extends SpecBase {

  private val journeyId  = "tab-1"
  private val clientName = "Test Company Ltd"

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

        val form =
          new DeleteClientReferenceFormProvider()(clientName)

        val postAction =
          routes.DeleteClientReferenceController
            .onSubmit(Some(journeyId))

        val doc: Document = Jsoup.parse(
          view(
            form,
            postAction,
            clientName,
            journeyId
          ).toString
        )

        doc.select("h1").text() mustEqual
          msgs(
            "manageClient.deleteClientReference.heading",
            clientName
          )

        doc
          .select(
            "input[type=radio][value=true]"
          )
          .size() mustEqual 1

        doc
          .select(
            "input[type=radio][value=false]"
          )
          .size() mustEqual 1

        doc.select("form").attr("action") mustEqual
          postAction.url

        doc.select("form").attr("method") mustEqual
          "POST"

        doc.select("button[type=submit]").text() mustEqual
          msgs("site.confirm")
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

        val form =
          new DeleteClientReferenceFormProvider()(clientName)
            .bind(Map("value" -> ""))

        val postAction =
          routes.DeleteClientReferenceController
            .onSubmit(Some(journeyId))

        val doc = Jsoup.parse(
          view(
            form,
            postAction,
            clientName,
            journeyId
          ).toString
        )

        doc.select(".govuk-error-summary").size() mustEqual 1

        doc.select(".govuk-error-summary").text() must include(
          msgs(
            "manageClient.deleteClientReference.error.required",
            clientName
          )
        )

        doc.select("form").attr("action") mustEqual
          postAction.url
      }
    }
  }
}
