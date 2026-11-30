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
import models.agentValidation.HasClient // TODO: use the real return type of getHasClient
import models.requests.DataRequest
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.UtrQuery
import play.api.test.FakeRequest
import services.agentValidation.HasClientService
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class AgentClientAuthorisationGuardSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val withUtr    = UserAnswers("test-user-id").set(UtrQuery, "1234567890").success.value
  private val withoutUtr = UserAnswers("test-user-id")

  private def request(isAgent: Boolean, answers: UserAnswers) =
    DataRequest(FakeRequest(), "test-user-id", answers, None, if (isAgent) Some("ABC123") else None, isAgent)

  private def guardWith(service: HasClientService) = new AgentClientOrgAuthorisationGuard(service)

  private val unauthorised = controllers.routes.UnauthorisedController.onPageLoad().url
  private val recovery     = controllers.routes.JourneyRecoveryController.onPageLoad().url

  "AgentClientAuthorisationGuard" - {

    "must let an organisation through without calling the backend" in {
      val service = mock[HasClientService]

      val result = guardWith(service).filter(request(false, withoutUtr)).futureValue

      result mustBe None
      verifyNoInteractions(service)
    }

    "must let an agent through when the backend confirms they have the client" in {
      val service = mock[HasClientService]
      when(service.getHasClient(any[Option[Long]]())(any[HeaderCarrier]()))
        .thenReturn(Future.successful(HasClient(status = true)))

      guardWith(service).filter(request(true, withUtr)).futureValue mustBe None
    }

    "must redirect an agent to unauthorised when the backend says they do not have the client" in {
      val service = mock[HasClientService]
      when(service.getHasClient(any[Option[Long]]())(any[HeaderCarrier]()))
        .thenReturn(Future.successful(HasClient(status = false)))

      val result = guardWith(service).filter(request(true, withUtr)).futureValue.value

      result.header.headers("Location") mustEqual unauthorised
    }

    "must redirect an agent to unauthorised when no UTR is in the session" in {
      val service = mock[HasClientService]

      val result = guardWith(service).filter(request(true, withoutUtr)).futureValue.value

      result.header.headers("Location") mustEqual unauthorised
      verifyNoInteractions(service)
    }

    "must redirect an agent to journey recovery when the backend call fails" in {
      val service = mock[HasClientService]
      when(service.getHasClient(any[Option[Long]]())(any[HeaderCarrier]()))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val result = guardWith(service).filter(request(true, withUtr)).futureValue.value

      result.header.headers("Location") mustEqual recovery
    }
  }
}
