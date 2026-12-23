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

package views.manageClient

import base.SpecBase
import forms.DeleteClientFormProvider
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.data.Form
import play.api.i18n.Messages
import play.api.mvc.{Call, Request}
import play.api.test.FakeRequest
import play.twirl.api.Html
import views.html.manageClient.DeleteClientView

class DeleteClientViewSpec extends SpecBase with ViewSpecBase {

  "DeleteClientView" - {

    "must render the page with correct html elements" in new Setup {
      val html: Html    = view(form, postAction, clientName, journeyId)
      val doc: Document = Jsoup.parse(html.toString())

      displaysCorrectTitle(doc, "manageClient.deleteClient.title")
      doc.text() must include(messages("manageClient.deleteClient.heading", clientName))
      displaysCorrectLabels(doc, Seq("site.yes", "site.no"))
      hasCorrectNumOfItems(doc, ".govuk-radios__item", 2)
      displaysCorrectBreadcrumbs(doc, Seq("breadcrumbs.home", "breadcrumbs.ViewClients"))
      hasSubmitButton(doc, "site.confirm")
    }

    "must display error messages when form has errors" in new Setup {
      val errorForm: Form[?] = form
        .withError("value", "manageAgents.removeAgent.error.required", clientName)

      val html: Html    = view(errorForm, postAction, clientName, journeyId)
      val doc: Document = Jsoup.parse(html.toString())

      displaysErrorSummary(
        doc,
        Seq("manageAgents.removeAgent.error.required"),
        Seq(clientName)
      )
    }
  }

  trait Setup {
    val app: Application             = applicationBuilderWithAuthGuard(true).build()
    val clientName                   = "John Doe"
    val formProvider                 = new DeleteClientFormProvider()
    val form: Form[?]                = formProvider(clientName)
    val journeyId                    = "123"
    val postAction: Call             = controllers.manageClient.routes.DeleteClientController.onSubmit(Some(journeyId))
    implicit def request: Request[?] = FakeRequest()
    implicit def messages: Messages  =
      play.api.i18n.MessagesImpl(play.api.i18n.Lang.defaultLang, app.injector.instanceOf[play.api.i18n.MessagesApi])
    val view: DeleteClientView       = app.injector.instanceOf[DeleteClientView]
  }
}
