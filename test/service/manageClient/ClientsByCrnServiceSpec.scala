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

import connectors.manageClient.ClientsByCrnConnector
import models.manageClient.{AllClients, ClientList}
import org.mockito.Mockito.*
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

class ClientsByCrnServiceSpec extends AnyFreeSpec with Matchers with ScalaFutures with MockitoSugar {

  private implicit val hc: HeaderCarrier = HeaderCarrier()

  private val companyRegNo = "12345678"

  private val response = AllClients(
    clientCount = 1,
    clientList = List(
      ClientList("1111444444", Some(companyRegNo), "Acme Ltd", Some("REF-1"))
    ),
    clientNameStartChars = List("A")
  )

  "ClientsByCrnService" - {

    "must return the client from the connector" in {
      val connector = mock[ClientsByCrnConnector]
      val service   = new ClientsByCrnService(connector)

      when(connector.getClientByCrn(companyRegNo))
        .thenReturn(Future.successful(response))

      service.getClientByCrn(companyRegNo).futureValue mustEqual response

      verify(connector).getClientByCrn(companyRegNo)
    }

    "must propagate a connector failure" in {
      val connector = mock[ClientsByCrnConnector]
      val service   = new ClientsByCrnService(connector)
      val exception = new RuntimeException("Backend failure")

      when(connector.getClientByCrn(companyRegNo))
        .thenReturn(Future.failed(exception))

      service.getClientByCrn(companyRegNo).failed.futureValue mustEqual exception

      verify(connector).getClientByCrn(companyRegNo)
    }
  }
}
