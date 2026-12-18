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

import base.SpecBase
import connectors.manageClient.DeleteClientConnector
import models.manageClient.DeleteClientStatus
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{times, verify, verifyNoMoreInteractions, when}
import org.scalatest.EitherValues
import org.scalatestplus.mockito.MockitoSugar
import play.api.http.Status.FORBIDDEN
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}

import scala.concurrent.{ExecutionContext, Future}

class DeleteClientServiceSpec extends SpecBase with EitherValues with MockitoSugar {

  private trait Setup {
    implicit val ec: ExecutionContext = ExecutionContext.global
    implicit val hc: HeaderCarrier    = HeaderCarrier()

    val mockConnector: DeleteClientConnector = mock[DeleteClientConnector]
    val service                              = new DeleteClientService(mockConnector)

  }
  "DeleteClientService" - {

    "must return Right(DeleteClientStatus) when DeleteClientConnector return DeleteClientConnector " in new Setup {

      val deleteClientStatus: DeleteClientStatus = DeleteClientStatus(
        changeStatus = true
      )

      when(mockConnector.deleteClient(any())(any[HeaderCarrier]))
        .thenReturn(Future.successful(Right(deleteClientStatus)))

      val result: Either[UpstreamErrorResponse, DeleteClientStatus] = service.deleteClient("9763525").futureValue

      result mustBe Right(deleteClientStatus)

      verify(mockConnector, times(1)).deleteClient(any())(any[HeaderCarrier])
      verifyNoMoreInteractions(mockConnector)
    }

    "must return Left(UpstreamErrorResponse) when DeleteClientConnector returns UpstreamErrorResponse" in new Setup {
      val upstreamErrorResponse: UpstreamErrorResponse = UpstreamErrorResponse("error from connector", FORBIDDEN)

      when(mockConnector.deleteClient(any())(any[HeaderCarrier]))
        .thenReturn(Future.successful(Left(upstreamErrorResponse)))

      val result: Either[UpstreamErrorResponse, DeleteClientStatus] = service.deleteClient("9763525").futureValue

      result.isLeft mustBe true

      val leftValue: UpstreamErrorResponse = result.left.value

      leftValue.statusCode mustBe FORBIDDEN

      leftValue.message must include("error from connector")

      verify(mockConnector, times(1)).deleteClient(any())(any[HeaderCarrier])
      verifyNoMoreInteractions(mockConnector)

    }
    "must propagate exception from DeleteClientConnector" in new Setup {

      when(mockConnector.deleteClient(any())(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("Error from Upstream services")))

      val ex: Exception = intercept[Exception] {
        service.deleteClient("729323").futureValue
      }

      ex.getMessage must include("Error from Upstream services")

      verify(mockConnector, times(1)).deleteClient(any())(any[HeaderCarrier])
      verifyNoMoreInteractions(mockConnector)

    }
  }
}
