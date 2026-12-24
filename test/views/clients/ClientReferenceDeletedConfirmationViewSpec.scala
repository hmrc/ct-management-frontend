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
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.i18n.{Lang, Messages, MessagesApi, MessagesImpl}
import play.api.test.FakeRequest
import views.html.manageClient.ClientReferenceDeletedConfirmationView
import play.api.test.Helpers.GET
import scala.jdk.CollectionConverters.*

class ClientReferenceDeletedConfirmationViewSpec extends SpecBase {

  val application: Application = applicationBuilder().build()

  val view: ClientReferenceDeletedConfirmationView =
    application.injector.instanceOf[ClientReferenceDeletedConfirmationView]

  implicit val messagesApi: MessagesApi =
    application.injector.instanceOf[MessagesApi]

  implicit val messages: Messages =
    MessagesImpl(Lang.defaultLang, messagesApi)

  private val journeyId = "tab-1"

  implicit val request: FakeRequest[?] =
    FakeRequest(GET, s"/?journeyId=$journeyId")

  private val clientId = "ACY-001"

  private val clientListUrl =
    controllers.manageClient.routes.ClientListController
      .onPageLoad(Some(1), Some(journeyId), None, None)
      .url

  def render(id: String): Document =
    Jsoup.parse(view(id, journeyId)(request, messages).toString)

  "ClientDeletedView" - {

    "render the page title" in {
      val doc = render(clientId)

      doc.title() must include(messages("clientRefDeleted.title"))
    }

    "render the confirmation heading" in {
      val doc = render(clientId)

      doc.select("h1").text() must include(
        messages("clientRefDeleted.heading")
      )
    }

    "render the confirmation message with the client id" in {
      val doc = render(clientId)

      doc.body().text() must include(
        messages("clientRefDeleted.panel.body", clientId)
      )
    }

    "render the what happens next heading" in {
      val doc = render(clientId)

      doc.select("h2").text() must include(
        messages("clientRefDeleted.whatHappensNext")
      )
    }

    "render the delay message" in {
      val doc = render(clientId)

      doc.body().text() must include(
        messages("clientRefDeleted.delay")
      )
    }

    "render a link back to the client list with the journey ID" in {
      val link = render(clientId)
        .select("a")
        .asScala
        .find(_.text() == messages("clientRefDeleted.backToClients"))
        .value

      link.attr("href") mustEqual clientListUrl
    }

    "escape the client id" in {
      val doc = render("<script>alert(1)</script>")

      doc.select("script").text() mustNot include("alert(1)")
      doc.body().text() must include("<script>alert(1)</script>")
    }
  }
}
