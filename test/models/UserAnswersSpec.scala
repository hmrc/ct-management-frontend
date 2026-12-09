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

package models

import base.SpecBase
import models.session.{AgentActor, JourneyAnswers}
import models.manageClient.ClientList
import pages.manageClient.AgentSelectedClientPage
import play.api.libs.json.*
import java.time.Instant

class UserAnswersSpec extends SpecBase {
  private val now = Instant.parse("2026-01-01T00:00:00Z")
  private val client = ClientList("1234567890", None, "Acme Ltd", None)
  private val other = ClientList("0987654321", None, "Beta Ltd", None)
  private val answers = UserAnswers("session", lastUpdated = now, actor = Some(AgentActor(Some("agent"))),
    clientLists = Seq(client, other), journeys = Map(
      "one" -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(client)), now),
      "two" -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(other)), now)))

  "UserAnswers" - {
    "must round trip the session document" in {
      Json.toJson(answers).as[UserAnswers] mustEqual answers
    }
    "must default missing optional fields" in {
      val json = Json.toJson(answers).as[JsObject] - "data" - "actor" - "clientLists" - "journeys"
      json.as[UserAnswers] mustEqual UserAnswers("session", lastUpdated = now)
    }
    "must read only the requested journey" in {
      answers.journeyAnswers("one").value.get(AgentSelectedClientPage) mustBe Some(client)
      answers.journeyAnswers("two").value.get(AgentSelectedClientPage) mustBe Some(other)
      answers.journeyAnswers("missing") mustBe None
      answers.get(AgentSelectedClientPage) mustBe None
    }
    "must allow editing a journey without modifying the session" in {
      val updated = answers.journeyAnswers("one").value.set(AgentSelectedClientPage, other).success.value
      updated.get(AgentSelectedClientPage) mustBe Some(other)
      updated.remove(AgentSelectedClientPage).success.value.get(AgentSelectedClientPage) mustBe None
      answers.journeyAnswers("one").value.get(AgentSelectedClientPage) mustBe Some(client)
    }
  }
}
