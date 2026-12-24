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
import views.html.manageClient.ClientReferenceUpdatedView

import scala.jdk.CollectionConverters.*

class ClientReferenceUpdatedViewSpec extends SpecBase {

  val application: Application = applicationBuilder().build()

  val view: ClientReferenceUpdatedView =
    application.injector.instanceOf[ClientReferenceUpdatedView]

  implicit val messagesApi: MessagesApi =
    application.injector.instanceOf[MessagesApi]

  implicit val messages: Messages =
    MessagesImpl(Lang.defaultLang, messagesApi)

  implicit val request: FakeRequest[_] = FakeRequest()

  private val journeyId   = Some("tab-1")
  private val companyName = "Test Company Ltd"

  private val clientListUrl =
    controllers.manageClient.routes.ClientListController
      .onPageLoad(Some(1), journeyId, None, None)
      .url

  private def render(name: String = companyName): Document =
    Jsoup.parse(
      view(journeyId, name)(request, messages).toString
    )

  "ClientReferenceUpdatedView" - {

    "render the page title" in {
      val doc = render()

      doc.title() must include(
        messages("clientRefUpdated.title")
      )
    }

    "render the confirmation heading" in {
      val doc = render()

      doc.select("h1").text() must include(
        messages("clientRefUpdated.heading")
      )
    }

    "render the confirmation message with the company name" in {
      val doc = render()

      doc.body().text() must include(
        messages("clientRefUpdated.panel.body", companyName)
      )
    }

    "render the what happens next heading" in {
      val doc = render()

      doc.select("h2").text() must include(
        messages("clientRefUpdated.whatHappensNext")
      )
    }

    "render the delay message" in {
      val doc = render()

      doc.body().text() must include(
        messages("clientRefUpdated.delay")
      )
    }

    "render a link back to the client list with the journey ID" in {
      val links = render()
        .select("a")
        .asScala
        .filter(_.text() == messages("clientRefUpdated.backToClients"))

      links.size mustBe 1
      links.head.attr("href") mustBe clientListUrl
    }

    "render a company name containing special characters" in {
      val name = "ACY & Co"
      val doc  = render(name)

      doc.body().text() must include(
        messages("clientRefUpdated.panel.body", name)
      )
    }

    "escape the company name" in {
      val name = "<script>alert(1)</script>"
      val doc  = render(name)

      doc.select("script").text() mustNot include("alert(1)")
      doc.body().text() must include(name)
    }
  }
}
