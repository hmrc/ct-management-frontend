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

package repositories

import base.SpecBase
import config.FrontendAppConfig
import models.manageClient.ClientList
import models.session.AgentActor
import org.scalatestplus.mockito.MockitoSugar
import org.mockito.Mockito.when
import pages.manageClient.AgentSelectedClientPage
import play.api.libs.json.Json
import uk.gov.hmrc.mongo.test.DefaultPlayMongoRepositorySupport
import models.UserAnswers
import java.time.Clock
import scala.concurrent.ExecutionContext

class SessionRepositorySpec extends SpecBase with DefaultPlayMongoRepositorySupport[UserAnswers] with MockitoSugar {
  private implicit val ec: ExecutionContext = ExecutionContext.global
  private val config = mock[FrontendAppConfig]
  when(config.cacheTtl).thenReturn(3600L)
  override protected val repository: SessionRepository = new SessionRepository(mongoComponent, config, Clock.systemUTC())
  private val client = ClientList("1234567890", None, "Acme Ltd", None)
  private val other = ClientList("0987654321", None, "Beta Ltd", None)

  "SessionRepository" - {
    "must isolate journeys and preserve session clients when updating one tab" in {
      val id = "isolation-session"
      repository.ensureSession(id, AgentActor(Some("agent"))).futureValue
      repository.setClients(id, Seq(client, other)).futureValue mustBe true
      val first = repository.addJourney(id).futureValue.value
      val second = repository.addJourney(id).futureValue.value
      first must not equal (second)
      repository.setJourneyAnswer(id, first, AgentSelectedClientPage, client).futureValue.value
      repository.setJourneyAnswer(id, second, AgentSelectedClientPage, other).futureValue.value
      repository.getJourneyAnswer(id, first, AgentSelectedClientPage).futureValue mustBe Some(client)
      repository.getJourneyAnswer(id, second, AgentSelectedClientPage).futureValue mustBe Some(other)
      repository.ensureSession(id, AgentActor(Some("agent"))).futureValue.clientLists mustBe Seq(client, other)
      repository.setClients(id, Seq(other)).futureValue mustBe true
      repository.getJourneyAnswer(id, first, AgentSelectedClientPage).futureValue mustBe Some(client)
    }
    "must merge section fields without losing existing values" in {
      val id = "amend-session"
      repository.ensureSession(id, AgentActor(None)).futureValue
      val tab = repository.addJourney(id, Json.obj("section" -> Json.obj("a" -> 1, "b" -> 2))).futureValue.value
      val updated = repository.amendJourney(id, tab, "section", Json.obj("a" -> 3)).futureValue.value
      updated.sections mustBe Json.obj("section" -> Json.obj("a" -> 3, "b" -> 2))
    }
    "must return missing results for unknown sessions and journeys" in {
      repository.addJourney("missing-session").futureValue mustBe None
      repository.getJourney("missing-session", "tab").futureValue mustBe None
      repository.setJourneyAnswer("missing-session", "tab", AgentSelectedClientPage, client).futureValue mustBe None
      val id = "missing-journey-session"
      repository.ensureSession(id, AgentActor(None)).futureValue
      repository.setJourneyAnswer(id, "missing", AgentSelectedClientPage, client).futureValue mustBe None
      repository.amendJourney(id, "missing", "section", Json.obj("a" -> 1)).futureValue mustBe None
    }
  }
}
