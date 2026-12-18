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

package services.manageClient

import connectors.manageClient.DeleteClientReferenceConnector
import models.manageClient.DeleteClientReferenceStatus
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfterEach
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}

import scala.concurrent.Future

class DeleteClientReferenceServiceSpec
    extends AnyFreeSpec
    with Matchers
    with MockitoSugar
    with ScalaFutures
    with BeforeAndAfterEach {

  private val connector = mock[DeleteClientReferenceConnector]

  private val service =
    new DeleteClientReferenceService(connector)

  private val utr            = "1111444444"
  private val agentReference = "ABC123"

  private implicit val hc: HeaderCarrier = HeaderCarrier()

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(connector)
  }

  "DeleteClientReferenceService" - {

    "must return a successful deletion response" in {

      val response = Right(DeleteClientReferenceStatus(true))

      when(connector.deleteClient(utr, agentReference))
        .thenReturn(Future.successful(response))

      service.deleteClient(utr, agentReference).futureValue mustEqual response

      verify(connector).deleteClient(utr, agentReference)
    }

    "must return an unsuccessful deletion response" in {

      val response = Right(DeleteClientReferenceStatus(false))

      when(connector.deleteClient(utr, agentReference))
        .thenReturn(Future.successful(response))

      service.deleteClient(utr, agentReference).futureValue mustEqual response
    }

    "must return an upstream error" in {

      val error = UpstreamErrorResponse(
        "Internal server error",
        500
      )

      when(connector.deleteClient(utr, agentReference))
        .thenReturn(Future.successful(Left(error)))

      service.deleteClient(utr, agentReference).futureValue mustEqual Left(error)
    }

    "must propagate a failed future" in {

      val exception = new RuntimeException("Connection failed")

      when(connector.deleteClient(utr, agentReference))
        .thenReturn(Future.failed(exception))

      service.deleteClient(utr, agentReference).failed.futureValue mustEqual exception
    }
  }
}
