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

import play.api.libs.json.*
import uk.gov.hmrc.mongo.play.json.formats.MongoJavatimeFormats

import java.time.Instant

/** One tab's journey. The journey id is the key in UserAnswers.journeys, so it is not repeated here. `sections` holds
  * one entry per page, e.g. AgentSelectedClient and accountingPeriod.
  */
case class JourneyAnswers(
  sections: JsObject,
  lastUpdated: Instant
)

object JourneyAnswers {

  implicit val instantFormat: Format[Instant] =
    MongoJavatimeFormats.instantFormat

  implicit val format: OFormat[JourneyAnswers] =
    Json.format[JourneyAnswers]
}
