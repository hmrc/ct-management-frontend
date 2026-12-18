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
import models.manageClient.ClientList
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.i18n.{Lang, Messages, MessagesApi, MessagesImpl}
import play.api.test.FakeRequest
import uk.gov.hmrc.govukfrontend.views.Aliases.SummaryList
import viewmodels.checkAnswers.ManageClientReferenceSummary
import viewmodels.govuk.all.SummaryListViewModel
import views.html.manageClient.ManageClientReferenceView

class ManageClientReferenceViewSpec extends SpecBase {

  private def agentApplication =
    applicationBuilder(identifier = classOf[FakeAgentIdentifierAction]).build()

  val application: Application        = agentApplication
  val view: ManageClientReferenceView = application.injector.instanceOf[ManageClientReferenceView]

  implicit val messagesApi: MessagesApi = application.injector.instanceOf[MessagesApi]
  implicit val messages: Messages       = MessagesImpl(Lang.defaultLang, messagesApi)

  implicit val request: FakeRequest[_] = FakeRequest()

  private val client: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("Company Reg"),
    companyName = "Company Name ltd",
    agentOwnRef = Some("Agent Ref")
  )

  private val clientNoAgentRef: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("Company Reg"),
    companyName = "Company Name ltd",
    agentOwnRef = None
  )

  val list = SummaryListViewModel(
    rows = ManageClientReferenceSummary.rows(client, "tab-1")
  )

  val listNoRef = SummaryListViewModel(
    rows = ManageClientReferenceSummary.rows(clientNoAgentRef, "tab-1")
  )

  def render(list: SummaryList): Document =
    Jsoup.parse(view(list, "tab-1")(request, messages).toString)

  "ManageClientReferenceView" - {

    "render the page title" in {
      val doc = render(list)

      doc.title() must include(messages("manageClientReference.title"))
    }

    "render the heading" in {
      val doc = render(list)

      doc.select("h1").text() must include(messages("manageClientReference.heading"))
    }

    "render the summary list headings" in {
      val doc = render(list)

      doc.text() must include(messages("manageClientReference.name"))
      doc.text() must include(messages("manageClientReference.utr"))
      doc.text() must include(messages("manageClientReference.agentOwnRef"))
    }

    "when agent own ref is present" - {

      "must render the summary list change and delete" in {
        val doc = render(list)

        doc.text() must include(messages("site.change"))
        doc.text() must include(messages("site.delete"))
      }

      "must not render the summary list add client reference" in {
        val doc = render(list)

        doc.text() must not include messages("Add client reference")
      }
    }

    "when agent own ref is not present" - {

      "must not render the summary list change and delete" in {
        val doc = render(listNoRef)

        doc.text() must not include (messages("site.change"))
        doc.text() must not include (messages("site.delete"))
      }

      "must render the summary list add client reference" in {
        val doc = render(listNoRef)

        doc.text() must include(messages("Add client reference"))
      }
    }

  }
}
