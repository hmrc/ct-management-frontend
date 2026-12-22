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

package utils

import models.manageClient.ClientList
import models.requests.DataRequest
import models.session.JourneyAnswers
import models.{JourneyAnswersNotFoundError, JourneyIdNotFoundError, UserAnswers}
import org.scalatest.EitherValues
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json
import play.api.mvc.AnyContent
import play.api.test.FakeRequest

import java.time.Instant

class JourneyAnswersHelperSpec extends AnyFreeSpec with EitherValues with Matchers {

  "JourneyAnswersHelper" - {

    "getJourneyAnswers should return Left(JourneyIdNotFoundError) when JourneyId is None" in {
      val fakeDataRequest: DataRequest[AnyContent] =
        DataRequest(
          request = FakeRequest(),
          userId = "user-id",
          userAnswers = UserAnswers("user-id"),
          utr = Some("1234567890"),
          irAgentReference = Some("IR-AGENT-REF")
        )
      val journeyId                                = None

      val result = JourneyAnswersHelper.getJourneyAnswers(journeyId)(fakeDataRequest)

      result.left.value mustBe JourneyIdNotFoundError(s"journeyId:$journeyId")
    }

    "getJourneyAnswers should return Left(JourneyAnswersNotFoundError) when JourneyAnswers is empty" in {
      val fakeDataRequest: DataRequest[AnyContent] =
        DataRequest(
          request = FakeRequest(),
          userId = "user-id",
          userAnswers = UserAnswers("id"),
          utr = Some("1234567890"),
          irAgentReference = Some("IR-AGENT-REF")
        )
      val journeyId                                = "12345"

      val result = JourneyAnswersHelper.getJourneyAnswers(Some(journeyId))(fakeDataRequest)

      result.left.value mustBe JourneyAnswersNotFoundError(s"Cannot retrieve JourneyAnswers journeyId:$journeyId")

    }

    "getJourneyAnswers should return Right(JourneyAnswers, JourneyId) when JourneyId and JourneyAnswers can be retrieved for given userAnswers" in {

      val client = ClientList("1234567890", None, "Acme Ltd", None)

      val now = Instant.parse("2026-01-01T00:00:00Z")

      val journeys: Map[String, JourneyAnswers] = Map(
        "123" -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(client)), now)
      )

      val userAnswers = UserAnswers(
        id = "id",
        journeys = journeys
      )

      val fakeDataRequest: DataRequest[AnyContent] =
        DataRequest(
          request = FakeRequest(),
          userId = "user-id",
          userAnswers = userAnswers,
          utr = Some("1234567890"),
          irAgentReference = Some("IR-AGENT-REF")
        )

      val journeyId = "123"

      val result = JourneyAnswersHelper.getJourneyAnswers(Some(journeyId))(fakeDataRequest)

      result mustBe Right(JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(client)), now), journeyId)

    }

  }
}
