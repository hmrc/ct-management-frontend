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

package services.agentValidation

import connectors.agentValidation.HasClientConnector
import models.agentValidation.HasClient
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

class HasClientServiceSpec extends AnyWordSpec with Matchers with ScalaFutures with MockitoSugar {

  implicit val hc: HeaderCarrier = HeaderCarrier()

  private val utr: Long = 1234567890L

  private trait Setup {
    val connector: HasClientConnector = mock[HasClientConnector]
    val service                       = new HasClientService(connector)
  }

  "getHasClient" should {

    "return a successful response when the agent has the client" in new Setup {
      val response = HasClient(status = true)

      when(connector.hasClient(any[Long]())(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response))

      service.getHasClient(Some(utr)).futureValue mustBe response

      verify(connector).hasClient(org.mockito.ArgumentMatchers.eq(utr))(any[HeaderCarrier]())
    }

    "return an unsuccessful response when the agent does not have the client" in new Setup {
      val response = HasClient(status = false)

      when(connector.hasClient(any[Long]())(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response))

      service.getHasClient(Some(utr)).futureValue mustBe response

      verify(connector).hasClient(org.mockito.ArgumentMatchers.eq(utr))(any[HeaderCarrier]())
    }

    "return an IllegalArgumentException when the utr is None" in new Setup {
      val result = service.getHasClient(None).failed.futureValue

      result mustBe a[IllegalArgumentException]
      result.getMessage mustBe "Invalid format provided for utr:None"

      verifyNoInteractions(connector)
    }

    "propagate any errors or exceptions from the connector" in new Setup {
      val error = new RuntimeException("error")

      when(connector.hasClient(any[Long]())(any[HeaderCarrier]()))
        .thenReturn(Future.failed(error))

      service.getHasClient(Some(utr)).failed.futureValue mustBe error

      verify(connector).hasClient(org.mockito.ArgumentMatchers.eq(utr))(any[HeaderCarrier]())
    }
  }
}
