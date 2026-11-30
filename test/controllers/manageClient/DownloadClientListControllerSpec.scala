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

package controllers.manageClient

import base.SpecBase
import play.api.test.Helpers.redirectLocation
import models.manageClient.{ClientListDetails, ClientListExport}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.Application
import play.api.http.Status.{OK, SEE_OTHER}
import play.api.inject.bind
import play.api.i18n.Messages
import play.api.test.FakeRequest
import play.api.test.Helpers.{
  GET, contentAsString, contentType, defaultAwaitTimeout, headers, route, running, status, writeableOf_AnyContentAsEmpty
}
import services.manageClient.DownloadClientListService
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

class DownloadClientListControllerSpec extends SpecBase with MockitoSugar {

  private trait Fixture {
    implicit val hc: HeaderCarrier             = HeaderCarrier()
    val mockService: DownloadClientListService = mock[DownloadClientListService]

    val application: Application =
      applicationBuilder()
        .overrides(bind[DownloadClientListService].toInstance(mockService))
        .build()

    implicit val msgs: Messages = messages(application)

    val headerLine: String = List(
      msgs("agent.clientListSearch.utr"),
      msgs("agent.clientListSearch.clientName"),
      msgs("agent.clientListSearch.companyRegNo"),
      msgs("agent.clientListSearch.clientReference")
    ).mkString(",")

    val downloadUrl: String = routes.DownloadClientListController.downloadClientList(0, 30, 0, "ASC").url
  }

  "downloadClientList" - {

    "must return OK with emptyCSV file with proper headers if the service return empty Client List " in new Fixture {
      when(mockService.getExportClientList(any(), any(), any(), any())(any()))
        .thenReturn(Future.successful(ClientListExport(clientList = Nil)))

      running(application) {
        val request = FakeRequest(GET, downloadUrl)
        val result  = route(application, request).value

        status(result) mustEqual OK
        contentType(result) mustBe Some("text/csv")
        headers(result).get("Content-Disposition") mustBe Some("attachment; filename=CTAgentClientList.csv")
        contentAsString(result) mustEqual s"$headerLine\n"
      }
    }
    "must return OK with CSV containing a row for each file" in new Fixture {

      val clientListExport: ClientListExport = ClientListExport(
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
            companyName = "   +VIRGIN \"MEDIA\" Limited    ",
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

      when(mockService.getExportClientList(any(), any(), any(), any())(any()))
        .thenReturn(Future.successful(clientListExport))

      running(application) {
        val request = FakeRequest(GET, downloadUrl)
        val result  = route(application, request).value

        status(result) mustEqual OK
        contentType(result) mustBe Some("text/csv")
        headers(result).get("Content-Disposition") mustBe Some("attachment; filename=CTAgentClientList.csv")
        contentAsString(result) mustEqual
          s"""$headerLine
             |12345,ABC Limited,01234A,AC10
             |12345,"'+VIRGIN ""MEDIA"" Limited",01234A,AB0
             |1245,SKY Limited,012,SAN10
             |""".stripMargin
      }
    }
    "must return OK with CSV containing a row for each file with only one ClientList Export row" in new Fixture {

      val clientListExport: ClientListExport = ClientListExport(
        clientList = List(
          ClientListDetails(
            utr = "12345",
            companyRegNo = "01234A",
            companyName = "ABC Limited",
            agentOwnRef = "AC10"
          )
        )
      )

      when(mockService.getExportClientList(any(), any(), any(), any())(any()))
        .thenReturn(Future.successful(clientListExport))

      running(application) {
        val request = FakeRequest(GET, downloadUrl)
        val result  = route(application, request).value

        status(result) mustEqual OK
        contentType(result) mustBe Some("text/csv")
        headers(result).get("Content-Disposition") mustBe Some("attachment; filename=CTAgentClientList.csv")
        contentAsString(result) mustEqual
          s"""$headerLine
             |12345,ABC Limited,01234A,AC10
             |""".stripMargin
      }
    }
    "must redirect to Journey Recovery when the service fails" in new Fixture {
      when(mockService.getExportClientList(any(), any(), any(), any())(any()))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      running(application) {
        val request = FakeRequest(GET, downloadUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }
  }
}
