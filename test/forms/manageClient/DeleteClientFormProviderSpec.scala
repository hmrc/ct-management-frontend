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

package forms.manageClient

import forms.DeleteClientFormProvider
import forms.behaviours.{OptionFieldBehaviours, StringFieldBehaviours}
import models.manageClient.RemoveClient
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.data.{Form, FormError}
import play.api.i18n.Messages

class DeleteClientFormProviderSpec extends OptionFieldBehaviours with StringFieldBehaviours with GuiceOneAppPerSuite {

  implicit val messages: Messages =
    play.api.i18n.MessagesImpl(play.api.i18n.Lang.defaultLang, app.injector.instanceOf[play.api.i18n.MessagesApi])

  val formProvider = new DeleteClientFormProvider

  val agentName = "agentName"

  val form: Form[RemoveClient] = formProvider(agentName)

  ".value" - {

    val fieldName   = "value"
    val requiredKey = messages("manageClient.deleteClient.error.required", agentName)

    behave like optionsField[RemoveClient](
      form,
      fieldName,
      validValues = RemoveClient.values,
      invalidError = FormError(fieldName, "error.invalid")
    )

    behave like mandatoryField(
      form,
      fieldName,
      requiredError = FormError(fieldName, requiredKey)
    )
  }
}
