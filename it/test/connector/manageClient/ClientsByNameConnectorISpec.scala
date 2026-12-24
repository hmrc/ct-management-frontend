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

import com.github.tomakehurst.wiremock.client.WireMock.*
import connectors.manageClient.ClientsByNameConnector
import models.manageClient.{AllClients, ClientList}
import org.scalatest.BeforeAndAfterEach
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.test.Helpers.*
import uk.gov.hmrc.http.HeaderCarrier
import utils.PaginationHelper
import utils.ApplicationWithWiremock

class ClientsByNameConnectorISpec
  extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with ApplicationWithWiremock
    with BeforeAndAfterEach {

  implicit val hc: HeaderCarrier = HeaderCarrier()
  private val connector: ClientsByNameConnector = app.injector.instanceOf[ClientsByNameConnector]
  private val paginationHelper: PaginationHelper = app.injector.instanceOf[PaginationHelper]

  private val name: String = "ABC"
  private val start: Int = 0
  private val count: Int = paginationHelper.pageSize

  "getClientsByName" should {

    def url(name: String, start: Int, count: Int): String = s"/corporation-tax/clients-by-name/$name?start=$start&count=$count"

    "return successful response with single record in client list" in {
      stubFor(
        get(urlEqualTo(url(name, start, count)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody(
                """{
                  |  "clientCount": 1,
                  |  "clientList": [
                  |    {
                  |      "utr": "1111444444",
                  |      "companyRegNo": "12345678",
                  |      "companyName": "ABC Limited",
                  |      "agentOwnRef": "ABC10"
                  |    }
                  |  ],
                  |  "clientNameStartChars": ["A"]
                  |}""".stripMargin
              )
          )
      )

      val expectedClientResponse = AllClients(
        clientCount = 1,
        clientList = List(
          ClientList(
            utr = "1111444444",
            companyRegNo = Some("12345678"),
            companyName = "ABC Limited",
            agentOwnRef = Some("ABC10")
          )
        ),
        clientNameStartChars = List("A")
      )

      val result = connector.getClientsByName(name, start).futureValue
      result mustBe expectedClientResponse

      verify(getRequestedFor(urlEqualTo(url(name, start, count))))
    }

    "return successful response with empty record in client list" in {
      stubFor(
        get(urlEqualTo(url(name, start, count)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody(
                """{
                  |  "clientCount": 0,
                  |  "clientList": [],
                  |  "clientNameStartChars": [""]
                  |}""".stripMargin
              )
          )
      )

      val expectedClientResponse = AllClients(
        clientCount = 0,
        clientList = List.empty,
        clientNameStartChars = List("")
      )

      val result = connector.getClientsByName(name, start).futureValue
      result mustBe expectedClientResponse

      verify(getRequestedFor(urlEqualTo(url(name, start, count))))
    }

    "return successful response with multiple records in client list" in {
      stubFor(
        get(urlEqualTo(url(name, start, count)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody(
                """{
                  |  "clientCount": 2,
                  |  "clientList": [
                  |    {
                  |      "utr": "1111444444",
                  |      "companyRegNo": "12345678",
                  |      "companyName": "ABC Limited",
                  |      "agentOwnRef": "ABC10"
                  |    },
                  |    {
                  |      "utr": "2222444444",
                  |      "companyRegNo": "87654321",
                  |      "companyName": "ABC Services Limited",
                  |      "agentOwnRef": "ABC20"
                  |    }
                  |  ],
                  |  "clientNameStartChars": ["A"]
                  |}""".stripMargin
              )
          )
      )

      val expectedClientResponse = AllClients(
        clientCount = 2,
        clientList = List(
          ClientList(
            utr = "1111444444",
            companyRegNo = Some("12345678"),
            companyName = "ABC Limited",
            agentOwnRef = Some("ABC10")
          ),
          ClientList(
            utr = "2222444444",
            companyRegNo = Some("87654321"),
            companyName = "ABC Services Limited",
            agentOwnRef = Some("ABC20")
          )
        ),
        clientNameStartChars = List("A")
      )

      val result = connector.getClientsByName(name, start).futureValue
      result mustBe expectedClientResponse

      verify(getRequestedFor(urlEqualTo(url(name, start, count))))
    }

    "return successful response for the supplied start index" in {
      val start = count

      stubFor(
        get(urlEqualTo(url(name, start, count)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody(
                s"""{
                   |  "clientCount": ${count + 1},
                   |  "clientList": [
                   |    {
                   |      "utr": "1111444444",
                   |      "companyRegNo": "12345678",
                   |      "companyName": "ABC Limited",
                   |      "agentOwnRef": "ABC10"
                   |    }
                   |  ],
                   |  "clientNameStartChars": ["A"]
                   |}""".stripMargin
              )
          )
      )

      val expectedClientResponse = AllClients(
        clientCount = count + 1,
        clientList = List(
          ClientList(
            utr = "1111444444",
            companyRegNo = Some("12345678"),
            companyName = "ABC Limited",
            agentOwnRef = Some("ABC10")
          )
        ),
        clientNameStartChars = List("A")
      )

      val result = connector.getClientsByName(name, start).futureValue
      result mustBe expectedClientResponse

      verify(getRequestedFor(urlEqualTo(url(name, start, count))))
    }

    Seq(
      INTERNAL_SERVER_ERROR -> "Internal Server Error",
      BAD_REQUEST           -> "Bad Request",
      NOT_FOUND             -> "Not Found"
    ).foreach { case (status, description) =>

      s"fail for $description" in {
        stubFor(
          get(urlEqualTo(url(name, start, count)))
            .willReturn(
              aResponse()
                .withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBody(s"""{"error":"$description"}""")
            )
        )

        val result = connector.getClientsByName(name, start).failed.futureValue

        result mustBe a[RuntimeException]

        verify(getRequestedFor(urlEqualTo(url(name, start, count))))
      }
    }

    "fail when the response contains invalid JSON" in {
      stubFor(
        get(urlEqualTo(url(name, start, count)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody("""{"invalid":true}""")
          )
      )

      connector.getClientsByName(name, start).failed.futureValue mustBe a[RuntimeException]

      verify(getRequestedFor(urlEqualTo(url(name, start, count))))
    }
  }
}