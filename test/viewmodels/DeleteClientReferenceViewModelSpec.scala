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

package viewmodels.manageClient

import controllers.manageClient.routes
import forms.DeleteClientReferenceFormProvider
import models.manageClient.{ClientList, DeleteClientReference}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.i18n.{Messages, MessagesApi}
import play.api.test.Helpers.stubMessagesApi
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.Text

class DeleteClientReferenceViewModelSpec extends AnyFreeSpec with Matchers {

  private val messagesApi: MessagesApi = stubMessagesApi()

  private implicit val messages: Messages =
    messagesApi.preferred(Seq.empty[play.api.i18n.Lang])

  private val formProvider =
    new DeleteClientReferenceFormProvider()

  private val journeyId = "12345"

  private val client = ClientList(
    "1234567890",
    None,
    "Acme Ltd",
    Some("CLIENT-REF")
  )

  private val form = formProvider(client.companyName)

  "DeleteClientReferenceViewModel" - {

    "must populate the client name" in {

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        form
      )

      model.clientName mustBe client.companyName
    }

    "must populate the journey ID" in {

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        form
      )

      model.journeyId mustBe journeyId
    }

    "must generate the correct post action" in {

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        form
      )

      model.postAction mustBe
        routes.DeleteClientReferenceController
          .onSubmit(Some(journeyId))
    }

    "must retain the supplied form" in {

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        form
      )

      model.form mustBe form
    }

    "must contain Yes and No radio items" in {

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        form
      )

      model.radios.items.size mustBe 2

      model.radios.items.map(_.value) mustBe Seq(
        Some("true"),
        Some("false")
      )

      model.radios.items.map(_.content) mustBe Seq(
        Text(messages("site.yes")),
        Text(messages("site.no"))
      )
    }

    "must display the radio items inline" in {

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        form
      )

      model.radios.classes must include(
        "govuk-radios--inline"
      )
    }

    "must not select a radio item for an empty form" in {

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        form
      )

      model.radios.items.exists(_.checked) mustBe false
    }

    "must select Yes when the form contains Yes" in {

      val completedForm =
        form.fill(DeleteClientReference.Yes)

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        completedForm
      )

      model.radios.items
        .find(_.value.contains("true"))
        .map(_.checked) mustBe Some(true)

      model.radios.items
        .find(_.value.contains("false"))
        .map(_.checked) mustBe Some(false)
    }

    "must select No when the form contains No" in {

      val completedForm =
        form.fill(DeleteClientReference.No)

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        completedForm
      )

      model.radios.items
        .find(_.value.contains("false"))
        .map(_.checked) mustBe Some(true)

      model.radios.items
        .find(_.value.contains("true"))
        .map(_.checked) mustBe Some(false)
    }

    "must retain form validation errors" in {

      val formWithErrors =
        form.bind(Map("value" -> ""))

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        formWithErrors
      )

      model.form.hasErrors mustBe true
      model.form.errors mustBe formWithErrors.errors
    }

    "must populate the radio error message when the form is invalid" in {

      val formWithErrors =
        form.bind(Map("value" -> ""))

      val model = DeleteClientReferenceViewModel.from(
        client,
        journeyId,
        formWithErrors
      )

      model.radios.errorMessage.isDefined mustBe true
    }
  }
}
