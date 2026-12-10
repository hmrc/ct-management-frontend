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

import forms.AddOrChangeClientReferenceFormProvider
import forms.behaviours.StringFieldBehaviours
import models.manageClient.ClientList
import play.api.data.FormError

class AddOrChangeClientReferenceFormProviderSpec extends StringFieldBehaviours {

  val requiredKey       = "addOrChangeClientReference.error.required"
  val lengthKey         = "addOrChangeClientReference.error.length"
  val regexKey          = "addOrChangeClientReference.error.regex"
  val utrMatchKey       = "addOrChangeClientReference.error.utrMatch"
  private val formRegex = "^[A-Za-z0-9 \\(\\)\\/\\-\\'\\,\\&]{1,20}$"
  val maxLength         = 20

  val client: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("reg no"),
    companyName = "Company Name LTD",
    agentOwnRef = Some("agent own ref for client")
  )

  val form = new AddOrChangeClientReferenceFormProvider()(client.utr)

  ".value" - {

    val fieldName = "value"

    behave like mandatoryField(
      form,
      fieldName,
      requiredError = FormError(fieldName, requiredKey)
    )

    "must bind valid form data" in {
      val validInputs = Seq(
        "Smith & Jones",
        "Smith & Jones (Ltd)",
        "   Smith & Jones",
        "Smith/Jones",
        "Smith-Jones",
        "Jones'",
        "Jones, Brown'",
        "1234567890"
      )

      validInputs.foreach { input =>
        val result = form.bind(
          Map(
            fieldName -> input
          )
        )
        result.errors must be(empty)
      }
    }

    "fail with invalid input error" in {
      Seq("#", "{}", "!").foreach { v =>
        val result = form.bind(Map(fieldName -> v))
        result.errors must contain only FormError(fieldName, regexKey, Seq(formRegex))
      }
    }

    "fail when length exceeds maximum" in {
      val longName = "a" * 21
      val result   = form.bind(
        Map(
          fieldName -> longName
        )
      )
      result.errors must contain(FormError(fieldName, lengthKey, Seq(maxLength)))
    }

    "fail when input matches UTR" in {
      val UTR    = "123456789"
      val result = form.bind(
        Map(
          fieldName -> UTR
        )
      )

      result.hasErrors mustBe true
      result.errors.head.message mustBe utrMatchKey
    }

  }
}
