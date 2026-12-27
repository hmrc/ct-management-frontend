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
import forms.AddOrChangeClientReferenceFormProvider
import models.manageClient.ClientList
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.data.Form
import play.api.i18n.{Lang, Messages, MessagesApi, MessagesImpl}
import play.api.test.FakeRequest
import views.html.manageClient.AddOrChangeClientReferenceView

class AddOrChangeClientReferenceViewSpec extends SpecBase {

  private def agentApplication =
    applicationBuilder(identifier = classOf[FakeAgentIdentifierAction]).build()

  val application: Application             = agentApplication
  val view: AddOrChangeClientReferenceView = application.injector.instanceOf[AddOrChangeClientReferenceView]

  implicit val messagesApi: MessagesApi = application.injector.instanceOf[MessagesApi]
  implicit val messages: Messages       = MessagesImpl(Lang.defaultLang, messagesApi)

  implicit val request: FakeRequest[_] = FakeRequest()

  private val formProvider = new AddOrChangeClientReferenceFormProvider()

  val client: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("reg no"),
    companyName = "Company Name LTD",
    agentOwnRef = Some("agent own ref for client")
  )

  private val journeyId = "tab-1"

  private val form = formProvider(client.utr)

  def render(form: Form[_]): Document =
    Jsoup.parse(view(form, journeyId)(request, messages).toString)

  "AddOrChangeClientView" - {

    "render the page title" in {
      val doc = render(form)

      doc.title() must include(messages("addOrChangeClientReference.title"))
    }

    "render the heading" in {
      val doc = render(form)

      doc.select("h1").text() must include(messages("addOrChangeClientReference.heading"))
    }

    "render the hint text" in {
      val doc = render(form)

      doc.text() must include(messages("addOrChangeClientReference.heading"))
    }

    "render the continue button" in {
      val doc = render(form)

      doc.text() must include(messages("site.continue"))
    }
  }
}
