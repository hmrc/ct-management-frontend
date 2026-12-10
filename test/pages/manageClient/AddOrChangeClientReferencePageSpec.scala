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

package pages.manageClient

import base.SpecBase
import play.api.libs.json.JsPath

class AddOrChangeClientReferencePageSpec extends SpecBase {
  "AddOrChangeClientReferencePage" - {
    "must use the existing session-level path" in {
      AddOrChangeClientReferencePage.path mustBe (JsPath \ "addOrChangeClientReference")
    }
    "must store and retrieve a reference" in {
      val answers = models.session.JourneyAnswers().set(AddOrChangeClientReferencePage, "REF-1").success.value
      answers.get(AddOrChangeClientReferencePage) mustBe Some("REF-1")
    }
  }
}
