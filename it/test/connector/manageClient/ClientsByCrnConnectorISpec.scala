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
import connectors.manageClient.ClientsByCrnConnector
import models.manageClient.{AllClients, ClientList}
import org.scalatest.BeforeAndAfterEach
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.test.Helpers.*
import uk.gov.hmrc.http.HeaderCarrier
import utils.ApplicationWithWiremock

class ClientsByCrnConnectorISpec
  extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with ApplicationWithWiremock
    with BeforeAndAfterEach {

  implicit val hc: HeaderCarrier = HeaderCarrier()
  private val connector: ClientsByCrnConnector = app.injector.instanceOf[ClientsByCrnConnector]

  private val companyRegNo: String = "12345678"

  "getClientByCrn" should {

    def url(companyRegNo: String): String = s"/corporation-tax/clients-by-crn/$companyRegNo"

    "return successful response with single record in client list" in {
      stubFor(
        get(urlEqualTo(url(companyRegNo)))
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
            companyRegNo = Some(companyRegNo),
            companyName = "ABC Limited",
            agentOwnRef = Some("ABC10")
          )
        ),
        clientNameStartChars = List("A")
      )

      val result = connector.getClientByCrn(companyRegNo).futureValue
      result mustBe expectedClientResponse

      verify(getRequestedFor(urlEqualTo(url(companyRegNo))))
    }

    "return successful response with empty record in client list" in {
      stubFor(
        get(urlEqualTo(url(companyRegNo)))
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

      val result = connector.getClientByCrn(companyRegNo).futureValue
      result mustBe expectedClientResponse

      verify(getRequestedFor(urlEqualTo(url(companyRegNo))))
    }

    Seq(
      INTERNAL_SERVER_ERROR -> "Internal Server Error",
      BAD_REQUEST           -> "Bad Request",
      NOT_FOUND             -> "Not Found"
    ).foreach { case (status, description) =>

      s"fail for $description" in {
        stubFor(
          get(urlEqualTo(url(companyRegNo)))
            .willReturn(
              aResponse()
                .withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBody(s"""{"error":"$description"}""")
            )
        )

        val result = connector.getClientByCrn(companyRegNo).failed.futureValue

        result mustBe a[RuntimeException]

        verify(getRequestedFor(urlEqualTo(url(companyRegNo))))
      }
    }

    "fail when the response contains invalid JSON" in {
      stubFor(
        get(urlEqualTo(url(companyRegNo)))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody("""{"invalid":true}""")
          )
      )

      connector.getClientByCrn(companyRegNo).failed.futureValue mustBe a[RuntimeException]

      verify(getRequestedFor(urlEqualTo(url(companyRegNo))))
    }
  }
}