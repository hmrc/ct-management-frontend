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
import models.manageClient.ClientList
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.i18n.{Lang, Messages, MessagesApi, MessagesImpl}
import play.api.test.FakeRequest
import views.html.manageClient.AllClientsView

class AllClientsViewSpec extends SpecBase {

  val application: Application = applicationBuilder().build()
  val view: AllClientsView     = application.injector.instanceOf[AllClientsView]

  implicit val messagesApi: MessagesApi = application.injector.instanceOf[MessagesApi]
  implicit val messages: Messages       = MessagesImpl(Lang.defaultLang, messagesApi)

  implicit val request: FakeRequest[_] = FakeRequest()

  private val clients = List(
    ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1")),
    ClientList("0987654321", None, "Beta Ltd", None)
  )

  def render(list: List[ClientList], journeyId: Option[String] = None): Document =
    Jsoup.parse(view(journeyId, list)(request, messages).toString)

  "AllClientsView" - {

    "must preserve the journey ID in client selection links" in {
      val doc      = render(clients, Some("tab-1"))
      val expected =
        controllers.manageClient.routes.AllClientsController
          .selectClient(Some("tab-1"), clients.head.utr, isDelete = Some(false))
          .url
      doc.select("tbody a").first().attr("href") mustBe expected
    }

    "must render the page title and heading" in {
      val doc = render(clients)

      doc.title()             must include(messages("allClients.title"))
      doc.select("h1").text() must include(messages("allClients.heading"))
    }

    "must render the table headers" in {
      val headers = render(clients).select("th").text()

      headers must include(messages("allClients.companyName"))
      headers must include(messages("allClients.utr"))
      headers must include(messages("allClients.companyRegNo"))
      headers must include(messages("allClients.agentOwnRef"))
    }

    "must render one row per client" in {
      val rows = render(clients).select("tbody tr")

      rows.size() mustBe 2

      val first = rows.get(0).select("td")
      first.get(0).text() mustBe "Acme Ltd"
      first.get(1).text() mustBe "1234567890"
      first.get(2).text() mustBe "12345678"
      first.get(3).text() mustBe "REF-1"
    }

    "must render blank cells for missing optional values" in {
      val second = render(clients).select("tbody tr").get(1).select("td")

      second.get(0).text() mustBe "Beta Ltd"
      second.get(2).text() mustBe ""
      second.get(3).text() mustBe ""
    }

    "must show a message and no table when there are no clients" in {
      val doc = render(Nil)

      doc.body().text() must include(messages("allClients.none"))
      doc.select("table").size() mustBe 0
    }

    "must escape client details" in {
      val doc = render(List(ClientList("1", None, "<script>alert(1)</script>", None)))

      doc.select("script").text() mustNot include("alert(1)")
      doc.body().text() must include("<script>alert(1)</script>")
    }
  }
}
