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

class RemoveClientResponseSpec extends AnyFreeSpec with Matchers {

  "RemoveClientResponse" - {

    "must deserialize a successful deletion response" in {

      Json
        .obj("changeStatus" -> true)
        .as[RemoveClientResponse] mustEqual
        RemoveClientResponse(true)
    }

    "must deserialize an unsuccessful deletion response" in {

      Json
        .obj("changeStatus" -> false)
        .as[RemoveClientResponse] mustEqual
        RemoveClientResponse(false)
    }

    "must serialize a successful deletion response" in {

      Json.toJson(RemoveClientResponse(true)) mustEqual
        Json.obj("changeStatus" -> true)
    }

    "must serialize an unsuccessful deletion response" in {

      Json.toJson(RemoveClientResponse(false)) mustEqual
        Json.obj("changeStatus" -> false)
    }

    "must reject a response without changeStatus" in {

      Json
        .obj()
        .validate[RemoveClientResponse]
        .isError mustBe true
    }

    "must reject an invalid changeStatus" in {

      Json
        .obj("changeStatus" -> "invalid")
        .validate[RemoveClientResponse]
        .isError mustBe true
    }
  }
}
