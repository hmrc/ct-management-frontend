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

package models.session

import base.SpecBase
import play.api.libs.json.*
import java.time.Instant

class JourneyAnswersSpec extends SpecBase {
  "JourneyAnswers" - {
    "must serialize sections and timestamp without an embedded journey ID" in {
      val journey = JourneyAnswers(Json.obj("answer" -> "value"), Instant.parse("2026-01-01T00:00:00Z"))
      val json    = Json.toJson(journey).as[JsObject]
      json.keys mustBe Set("answer", "lastUpdated")
      json.as[JourneyAnswers] mustEqual journey
    }
    "must reject missing sections" in {
      Json.obj().validate[JourneyAnswers].isError mustBe true
    }
  }
}
