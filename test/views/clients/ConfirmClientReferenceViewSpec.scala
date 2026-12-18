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
import controllers.actions.FakeAgentIdentifierAction
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.i18n.{Lang, Messages, MessagesApi, MessagesImpl}
import play.api.test.FakeRequest
import uk.gov.hmrc.govukfrontend.views.Aliases.SummaryList
import viewmodels.checkAnswers.AddOrChangeClientReferenceSummary
import viewmodels.govuk.all.SummaryListViewModel
import views.html.manageClient.ConfirmClientReferenceView

class ConfirmClientReferenceViewSpec extends SpecBase {

  private def agentApplication =
    applicationBuilder(identifier = classOf[FakeAgentIdentifierAction]).build()

  val application: Application = agentApplication

  val view: ConfirmClientReferenceView =
    application.injector.instanceOf[ConfirmClientReferenceView]

  implicit val messagesApi: MessagesApi =
    application.injector.instanceOf[MessagesApi]

  implicit val messages: Messages =
    MessagesImpl(Lang.defaultLang, messagesApi)

  private val journeyId = "tab-1"

  implicit val request: FakeRequest[?] =
    FakeRequest("GET", s"/?journeyId=$journeyId")

  val updatedRef = "updatedRef"

  val list = SummaryListViewModel(
    rows = Seq(AddOrChangeClientReferenceSummary.row(updatedRef))
  )

  def render(list: SummaryList): Document =
    Jsoup.parse(view(list, journeyId)(request, messages).toString)

  "AddOrChangeClientView" - {

    "render the page title" in {
      val doc = render(list)

      doc.title() must include(messages("confirmClientReference.title"))
    }

    "render the heading" in {
      val doc = render(list)

      doc.select("h1").text() must include(
        messages("confirmClientReference.heading")
      )
    }

    "render the summary list heading" in {
      val doc = render(list)

      doc.text() must include(
        messages("confirmClientReference.clientRef")
      )
    }

    "render the summary list input value" in {
      val doc = render(list)

      doc.text() must include(updatedRef)
    }

    "render the summary list edit" in {
      val doc = render(list)

      doc.text() must include(messages("site.edit"))
    }

    "render the confirm button" in {
      val doc = render(list)

      doc.text() must include(messages("site.confirm"))
    }

    "render the confirmation form with the journey ID" in {
      val doc = render(list)

      val submitUrl =
        controllers.manageClient.routes.ConfirmClientReferenceController
          .onSubmit(Some(journeyId))
          .url

      val form = doc.select("form")

      form.size() mustBe 1
      form.attr("action") mustEqual submitUrl
    }
  }
}
