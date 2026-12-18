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

import models.manageClient.ClientList
import models.session.JourneyAnswers
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.{JsPath, Json}

class DeleteClientReferencePageSpec extends AnyFreeSpec with Matchers {

  private val client = ClientList(
    utr = "1111444444",
    companyRegNo = Some("12345678"),
    companyName = "Test Company Ltd",
    agentOwnRef = Some("REF-001")
  )

  "DeleteClientReferencePage" - {

    "must have the correct JSON path" in {

      DeleteClientReferencePage.path mustEqual
        (JsPath \ "deletedClientReference")
    }

    "must store and retrieve the deleted client" in {

      val journey = JourneyAnswers(
        answers = Json.obj()
      )

      val updatedJourney =
        journey.set(DeleteClientReferencePage, client).get

      updatedJourney.get(DeleteClientReferencePage) mustBe
        Some(client)
    }

    "must return None when no deletion has been recorded" in {

      val journey = JourneyAnswers(
        answers = Json.obj()
      )

      journey.get(DeleteClientReferencePage) mustBe None
    }
  }
}
