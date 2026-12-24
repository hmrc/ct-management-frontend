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

package connector.manageClient

import com.github.tomakehurst.wiremock.client.WireMock.{aResponse, get, stubFor, urlEqualTo}
import connectors.manageClient.AllClientsConnector
import models.manageClient.{AllClients, ClientList}
import org.scalatest.BeforeAndAfterEach
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.http.Status.{BAD_REQUEST, INTERNAL_SERVER_ERROR, NOT_FOUND, OK}
import uk.gov.hmrc.http.HeaderCarrier
import utils.ApplicationWithWiremock

class AllClientsConnectorISpec
  extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with ApplicationWithWiremock
    with BeforeAndAfterEach {

  implicit val hc: HeaderCarrier = HeaderCarrier()
  private val connector: AllClientsConnector = app.injector.instanceOf[AllClientsConnector]

  private val start: Int = 0

  "getAllClients" should {

    def url(start: Int, count: Int = 10, sort: Int = 0, order: String = "ASC"): String =
      s"/corporation-tax/all-clients?start=$start&count=$count&sort=$sort&order=$order"

    "return successful response with single record in client list" in {
      stubFor(
        get(urlEqualTo(url(start)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withBody(
                s"""{
                   |  "clientCount": 1,
                   |  "clientList": [
                   |    {
                   |      "utr": "12345",
                   |      "companyRegNo": "01234A",
                   |      "companyName": "ABC Limited",
                   |      "agentOwnRef": "ABC10"
                   |    }
                   |  ],
                   |  "clientNameStartChars": [
                   |    "A"
                   |  ]
                   |}""".stripMargin

              )
          )
      )

      val expectedClientResponse = AllClients(
        clientCount = 1,
        clientList = List(
          ClientList(
            utr = "12345",
            companyRegNo = Some("01234A"),
            companyName = "ABC Limited",
            agentOwnRef = Some("ABC10")
          )
        ),
        clientNameStartChars = List("A")
      )

      val result = connector.getAllClients(start).futureValue
      result mustBe expectedClientResponse
    }
    "return successful response with empty record in client list" in {
      stubFor(
        get(urlEqualTo(url(start)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withBody(
                s"""{
                   |  "clientCount": 0,
                   |  "clientList": [],
                   |  "clientNameStartChars": [
                   |    ""
                   |  ]
                   |}""".stripMargin

              )
          )
      )

      val expectedEmptyClientResponse = AllClients(
        clientCount = 0,
        clientList = List.empty,
        clientNameStartChars = List("")
      )

      val result = connector.getAllClients(start).futureValue
      result mustBe expectedEmptyClientResponse
    }
    "return successful response with multiple records in client list" in {
      stubFor(
        get(urlEqualTo(url(start)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withBody(
                s"""{
                   |  "clientCount": 3,
                   |  "clientList": [
                   |    {
                   |      "utr": "12345",
                   |      "companyRegNo": "01234A",
                   |      "companyName": "ABC Limited",
                   |      "agentOwnRef": "AC10"
                   |    },
                   |     {
                   |      "utr": "12345",
                   |      "companyRegNo": "01234A",
                   |      "companyName": "VIRGIN MEDIA Limited",
                   |      "agentOwnRef": "AB0"
                   |    },
                   |     {
                   |      "utr": "1245",
                   |      "companyRegNo": "012",
                   |      "companyName": "SKY Limited",
                   |      "agentOwnRef": "SAN10"
                   |    }
                   |  ],
                   |  "clientNameStartChars": [
                   |    "A", "V" , "S"
                   |  ]
                   |}""".stripMargin

              )
          )
      )

      val expectedClientResponse = AllClients(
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
          ),
        ),
        clientNameStartChars = List("A", "V", "S")
      )

      val result = connector.getAllClients(start).futureValue
      result mustBe expectedClientResponse
    }
    "return successful response when retrieving all clients for download" in {
      stubFor(
        get(urlEqualTo(url(start, -1, 0, "ASC")))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withBody(
                s"""{
                   |  "clientCount": 1,
                   |  "clientList": [
                   |    {
                   |      "utr": "12345",
                   |      "companyRegNo": "01234A",
                   |      "companyName": "ABC Limited",
                   |      "agentOwnRef": "ABC10"
                   |    }
                   |  ],
                   |  "clientNameStartChars": [
                   |    "A"
                   |  ]
                   |}""".stripMargin

              )
          )
      )

      val expectedClientResponse = AllClients(
        clientCount = 1,
        clientList = List(
          ClientList(
            utr = "12345",
            companyRegNo = Some("01234A"),
            companyName = "ABC Limited",
            agentOwnRef = Some("ABC10")
          )
        ),
        clientNameStartChars = List("A")
      )

      val result = connector.getAllClients(start, -1, 0, "ASC").futureValue
      result mustBe expectedClientResponse
    }
    "return INTERNAL_ERROR when service failed" in {
      stubFor(
        get(urlEqualTo(url(start)))
          .willReturn(
            aResponse()
              .withStatus(INTERNAL_SERVER_ERROR)
              .withBody(
                s"""{
                   |error" :"Failed to retrieve all clients"
                   |}""".stripMargin
              )
          )
      )

      val ex = intercept[Exception] {
        connector.getAllClients(start).futureValue
      }
      ex.getMessage.toLowerCase must include("error")
    }
    "return BAD_REQUEST when service failed" in {
      stubFor(
        get(urlEqualTo(url(start)))
          .willReturn(
            aResponse()
              .withStatus(BAD_REQUEST)
              .withBody(
                s"""{
                   |error":"Invalid Request"
                   |}""".stripMargin
              )
          )
      )

      val ex = intercept[Exception] {
        connector.getAllClients(start).futureValue
      }
      ex.getMessage must include("Invalid Request")
    }
    "return NOT_FOUND when service failed" in {
      stubFor(
        get(urlEqualTo(url(start)))
          .willReturn(
            aResponse()
              .withStatus(NOT_FOUND)
              .withBody(
                s"""{
                   |error":"Not found"
                   |}""".stripMargin
              )
          )
      )

      val ex = intercept[Exception] {
        connector.getAllClients(start).futureValue
      }
      ex.getMessage must include("Not found")
    }

  }
}