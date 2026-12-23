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

package models.manageClient

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.{JsString, Json}

class DeleteClientReferenceSpec extends AnyFreeSpec with Matchers {

  "DeleteClientReference" - {

    "must serialize Yes" in {

      Json.toJson[DeleteClientReference](
        DeleteClientReference.Yes
      ) mustEqual JsString("true")
    }

    "must serialize No" in {

      Json.toJson[DeleteClientReference](
        DeleteClientReference.No
      ) mustEqual JsString("false")
    }

    "must deserialize Yes" in {

      JsString("true")
        .as[DeleteClientReference] mustEqual
        DeleteClientReference.Yes
    }

    "must deserialize No" in {

      JsString("false")
        .as[DeleteClientReference] mustEqual
        DeleteClientReference.No
    }

    "must reject an invalid value" in {

      JsString("invalid")
        .validate[DeleteClientReference]
        .isError mustBe true
    }
  }
}
