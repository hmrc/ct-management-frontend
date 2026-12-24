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

import connectors.manageClient.ClientsByNameConnector
import models.manageClient.{AllClients, ClientList}
import org.mockito.Mockito.*
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

class ClientsByNameServiceSpec extends AnyFreeSpec with Matchers with ScalaFutures with MockitoSugar {

  private implicit val hc: HeaderCarrier = HeaderCarrier()

  private val name = "Acme"

  private val response = AllClients(
    clientCount = 25,
    clientList = List(
      ClientList("1111444444", Some("12345678"), "Acme Ltd", Some("REF-1"))
    ),
    clientNameStartChars = List("A")
  )

  "ClientsByNameService" - {

    "must return clients from the connector" in {
      val connector = mock[ClientsByNameConnector]
      val service   = new ClientsByNameService(connector)

      when(connector.getClientsByName(name, 10))
        .thenReturn(Future.successful(response))

      service.getClientsByName(name, 10).futureValue mustEqual response

      verify(connector).getClientsByName(name, 10)
    }

    "must propagate a connector failure" in {
      val connector = mock[ClientsByNameConnector]
      val service   = new ClientsByNameService(connector)
      val exception = new RuntimeException("Backend failure")

      when(connector.getClientsByName(name, 10))
        .thenReturn(Future.failed(exception))

      service.getClientsByName(name, 10).failed.futureValue mustEqual exception

      verify(connector).getClientsByName(name, 10)
    }
  }
}
