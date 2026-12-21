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

class SessionActorSpec extends SpecBase {
  "SessionActor" - {
    "must round trip an agent" in {
      val actor: SessionActor = AgentActor(Some("agent"))
      val json                = Json.obj("type" -> "agent", "agentId" -> "agent")
      Json.toJson(actor) mustEqual json
      json.as[SessionActor] mustEqual actor
    }
    "must round trip an organisation" in {
      val actor: SessionActor = OrganisationActor(Some("1234567890"))
      val json                = Json.obj("type" -> "organisation", "utr" -> "1234567890")
      Json.toJson(actor) mustEqual json
      json.as[SessionActor] mustEqual actor
    }
    "must accept absent optional identifiers" in {
      Json.obj("type" -> "agent").as[SessionActor] mustEqual AgentActor(None)
      Json.obj("type" -> "organisation").as[SessionActor] mustEqual OrganisationActor(None)
    }
    "must reject unknown or absent actor types" in {
      Json.obj("type" -> "unknown").validate[SessionActor].isError mustBe true
      Json.obj().validate[SessionActor].isError mustBe true
    }
  }
}
