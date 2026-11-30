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

package controllers.actions

import base.SpecBase
import models.UserAnswers
import models.requests.{DataRequest, OptionalDataRequest}
import play.api.mvc.Result
import play.api.test.FakeRequest

import scala.concurrent.{ExecutionContext, Future}

class DataRequiredActionImplSpec extends SpecBase {

  implicit val ec: ExecutionContext = ExecutionContext.global

  class Harness extends DataRequiredActionImpl() {
    def run[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] = refine(request)
  }

  "DataRequiredAction" - {

    "when there is no data in the request" - {

      "must redirect to the journey recovery page" in {
        val request = OptionalDataRequest(FakeRequest(), "test-user-id", None, None, None, false)

        val result = new Harness().run(request).futureValue

        result.isLeft mustBe true
        result.swap.toOption.value.header.headers("Location") mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "when there is data in the request" - {

      "must build a DataRequest and keep the identifier fields" in {
        val answers = UserAnswers("test-user-id")
        val request =
          OptionalDataRequest(FakeRequest(), "test-user-id", Some(answers), Some("1234567890"), Some("ABC123"), true)

        val result = new Harness().run(request).futureValue.toOption.value

        result.userAnswers mustBe answers
        result.utr mustBe Some("1234567890")
        result.irAgentReference mustBe Some("ABC123")
        result.isAgent mustBe true
      }
    }
  }
}
