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

package forms.clients

import forms.DeleteClientReferenceFormProvider
import models.manageClient.DeleteClientReference
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.data.FormError
import play.api.i18n.{Lang, Messages, MessagesImpl}
import play.api.test.Helpers.stubMessagesApi

class DeleteClientReferenceFormProviderSpec extends AnyFreeSpec with Matchers {

  private implicit val messages: Messages =
    MessagesImpl(Lang("en"), stubMessagesApi())

  private val clientName = "Test Company Ltd"

  private val form =
    new DeleteClientReferenceFormProvider()(clientName)

  "DeleteClientReferenceFormProvider" - {

    "must bind Yes" in {

      val result = form.bind(Map("value" -> "true"))

      result.errors mustBe empty
      result.value mustBe Some(DeleteClientReference.Yes)
    }

    "must bind No" in {

      val result = form.bind(Map("value" -> "false"))

      result.errors mustBe empty
      result.value mustBe Some(DeleteClientReference.No)
    }

    "must fail to bind when no option is selected" in {

      val result = form.bind(Map.empty[String, String])

      result.errors must contain(
        FormError(
          "value",
          messages(
            "manageClient.deleteClientReference.error.required",
            clientName
          )
        )
      )
    }

    "must fail to bind an invalid option" in {

      val result = form.bind(Map("value" -> "invalid"))

      result.hasErrors mustBe true
    }
  }
}
