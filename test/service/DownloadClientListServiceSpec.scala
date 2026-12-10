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

package service

import connectors.manageClient.AllClientsConnector
import models.manageClient.{AllClients, ClientList, ClientListDetails, ClientListExport}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.matchers.must.Matchers
import org.scalatest.matchers.should.Matchers.shouldBe
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.mockito.MockitoSugar
import play.api.mvc.ControllerComponents
import play.api.test.Helpers.stubControllerComponents
import services.manageClient.DownloadClientListService
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class DownloadClientListServiceSpec extends AnyWordSpec with Matchers with ScalaFutures with MockitoSugar {

  private trait Setup {
    private val cc: ControllerComponents = stubControllerComponents()
    implicit val hc: HeaderCarrier       = HeaderCarrier()
    implicit val ec: ExecutionContext    = cc.executionContext

    val mockConnector: AllClientsConnector = mock[AllClientsConnector]
    val service                            = new DownloadClientListService(mockConnector)

    val start: Int    = 0
    val count: Int    = 20
    val sort: Int     = 0
    val order: String = "ASC"

  }

  "getExportClientList" should {

    "delegate to connector and successfully return multiple AllClients and transform into ClientListExport " in new Setup {
      val multipleClientsResponse: AllClients = AllClients(
        clientCount = 3,
        clientList = List(
          ClientList(
            utr = "12345",
            companyRegNo = Some("01234A"),
            companyName = "ABC Limited",
            agentOwnRef = Some("AC10")
          ),
          ClientList(
            utr = "12345",
            companyRegNo = Some("01234A"),
            companyName = "VIRGIN MEDIA Limited",
            agentOwnRef = Some("AB0")
          ),
          ClientList(
            utr = "1245",
            companyRegNo = Some("012"),
            companyName = "SKY Limited",
            agentOwnRef = Some("SAN10")
          )
        ),
        clientNameStartChars = List("A", "V", "S")
      )

      val equivalentClientListExportList: ClientListExport = ClientListExport(
        clientList = List(
          ClientListDetails(
            utr = "12345",
            companyRegNo = "01234A",
            companyName = "ABC Limited",
            agentOwnRef = "AC10"
          ),
          ClientListDetails(
            utr = "12345",
            companyRegNo = "01234A",
            companyName = "VIRGIN MEDIA Limited",
            agentOwnRef = "AB0"
          ),
          ClientListDetails(
            utr = "1245",
            companyRegNo = "012",
            companyName = "SKY Limited",
            agentOwnRef = "SAN10"
          )
        )
      )
      when(mockConnector.getAllClients(any(), any(), any(), any())(any[HeaderCarrier]))
        .thenReturn(Future.successful(multipleClientsResponse))

      val result = service.getExportClientList(start, count, sort, order).futureValue

      result shouldBe equivalentClientListExportList

      verify(mockConnector).getAllClients(any(), any(), any(), any())(any[HeaderCarrier])
    }
    "delegate to connector and successfully return empty AllClients and transform into empty ClientListExport " in new Setup {
      val emptyClientListResponse: AllClients = AllClients(
        clientCount = 0,
        clientList = List.empty,
        clientNameStartChars = List.empty
      )

      val equivalentClientListExportList: ClientListExport = ClientListExport(
        clientList = List.empty
      )

      when(mockConnector.getAllClients(any(), any(), any(), any())(any[HeaderCarrier]))
        .thenReturn(Future.successful(emptyClientListResponse))

      val result: ClientListExport = service.getExportClientList(start, count, sort, order).futureValue

      result shouldBe equivalentClientListExportList

      verify(mockConnector).getAllClients(any(), any(), any(), any())(any[HeaderCarrier])
    }
    "delegate to connector and convert null fields into emptyString" in new Setup {
      val multipleClientsResponse: AllClients = AllClients(
        clientCount = 3,
        clientList = List(
          ClientList(
            utr = "12345",
            companyRegNo = None,
            companyName = "ABC Limited",
            agentOwnRef = None
          ),
          ClientList(
            utr = "12345",
            companyRegNo = None,
            companyName = "VIRGIN MEDIA Limited",
            agentOwnRef = Some("AB0")
          ),
          ClientList(
            utr = "1245",
            companyRegNo = Some("012"),
            companyName = "SKY Limited",
            agentOwnRef = None
          )
        ),
        clientNameStartChars = List("A", "V", "S")
      )

      val equivalentClientListExportList: ClientListExport = ClientListExport(
        clientList = List(
          ClientListDetails(
            utr = "12345",
            companyRegNo = "",
            companyName = "ABC Limited",
            agentOwnRef = ""
          ),
          ClientListDetails(
            utr = "12345",
            companyRegNo = "",
            companyName = "VIRGIN MEDIA Limited",
            agentOwnRef = "AB0"
          ),
          ClientListDetails(
            utr = "1245",
            companyRegNo = "012",
            companyName = "SKY Limited",
            agentOwnRef = ""
          )
        )
      )
      when(mockConnector.getAllClients(any(), any(), any(), any())(any[HeaderCarrier]))
        .thenReturn(Future.successful(multipleClientsResponse))

      val result = service.getExportClientList(start, count, sort, order).futureValue

      result shouldBe equivalentClientListExportList

      verify(mockConnector).getAllClients(any(), any(), any(), any())(any[HeaderCarrier])
    }
    "propagate any errors or exceptions from connector" in new Setup {
      when(mockConnector.getAllClients(any(), any(), any(), any())(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("error")))

      val ex: RuntimeException = intercept[RuntimeException] {
        service.getExportClientList(start, count, sort, order).futureValue
      }

      ex.getMessage must include("error")

      verify(mockConnector).getAllClients(any(), any(), any(), any())(any[HeaderCarrier])
    }
  }

}
