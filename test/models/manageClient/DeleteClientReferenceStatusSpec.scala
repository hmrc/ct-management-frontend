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
import play.api.libs.json.Json

class DeleteClientReferenceStatusSpec extends AnyFreeSpec with Matchers {

  "DeleteClientReferenceStatus" - {

    "must deserialize a successful deletion response" in {

      Json
        .obj("deleteStatus" -> true)
        .as[DeleteClientReferenceStatus] mustEqual
        DeleteClientReferenceStatus(true)
    }

    "must deserialize an unsuccessful deletion response" in {

      Json
        .obj("deleteStatus" -> false)
        .as[DeleteClientReferenceStatus] mustEqual
        DeleteClientReferenceStatus(false)
    }

    "must serialize a successful deletion response" in {

      Json.toJson(DeleteClientReferenceStatus(true)) mustEqual
        Json.obj("deleteStatus" -> true)
    }

    "must serialize an unsuccessful deletion response" in {

      Json.toJson(DeleteClientReferenceStatus(false)) mustEqual
        Json.obj("deleteStatus" -> false)
    }

    "must reject a response without deleteStatus" in {

      Json
        .obj()
        .validate[DeleteClientReferenceStatus]
        .isError mustBe true
    }

    "must reject an invalid deleteStatus" in {

      Json
        .obj("deleteStatus" -> "invalid")
        .validate[DeleteClientReferenceStatus]
        .isError mustBe true
    }
  }
}
