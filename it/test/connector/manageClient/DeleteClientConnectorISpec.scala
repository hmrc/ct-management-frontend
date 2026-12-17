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
import com.github.tomakehurst.wiremock.http.Fault
import connectors.manageClient.DeleteClientConnector
import models.manageClient.DeleteClientStatus
import org.scalatest.{BeforeAndAfterEach, EitherValues}
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.http.Status.{BAD_REQUEST, CONFLICT, FORBIDDEN, INTERNAL_SERVER_ERROR, NOT_FOUND, OK}
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import utils.ApplicationWithWiremock

class DeleteClientConnectorISpec
  extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with EitherValues
    with IntegrationPatience
    with ApplicationWithWiremock
    with BeforeAndAfterEach {

  implicit val hc: HeaderCarrier = HeaderCarrier()
  private val connector: DeleteClientConnector = app.injector.instanceOf[DeleteClientConnector]

  "deleteClient" should {

    def url(utr: String): String = s"/corporation-tax/remove-client/$utr"

    "return Right(DeleteClientStatus) when client delete operation succeeds" in {
      stubFor(
        get(urlEqualTo(url("1234")))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withBody(
                s"""{
                   |"changeStatus": true
                   |}
                   |""".stripMargin

              )
          )
      )

      val deleteClientStatus = DeleteClientStatus(
        changeStatus = true
      )

      val result = connector.deleteClient("1234").futureValue
      result mustBe Right(deleteClientStatus)

    }
    "return Left(UpstreamErrorResponse) when client delete operation returns 403 FORBIDDEN" in {
      stubFor(
        get(urlEqualTo(url("1234")))
          .willReturn(
            aResponse()
              .withStatus(FORBIDDEN)
              .withBody(
                s"""{
                   |"error": "Access Denied"
                   |}
                   |  """".stripMargin

              )
          )
      )

      val result = connector.deleteClient("1234").futureValue

      result.isLeft mustBe true
      val resultValue = result.left.value

      resultValue.statusCode mustBe FORBIDDEN
      resultValue.message must include("Access Denied")

    }
    "return Left(UpstreamErrorResponse) when client delete operation returns 409 CONFLICT" in {
      stubFor(
        get(urlEqualTo(url("1234")))
          .willReturn(
            aResponse()
              .withStatus(CONFLICT)
              .withBody(
                s"""{
                   |"error": "multiple clients found"
                   |}
                   |  """".stripMargin

              )
          )
      )

      val result = connector.deleteClient("1234").futureValue

      result.isLeft mustBe true
      val resultValue = result.left.value

      resultValue.statusCode mustBe CONFLICT
      resultValue.message must include("multiple clients found")


    }
    "return Left(UpstreamErrorResponse) when client delete operation returns 404 NOT_FOUND" in {
      stubFor(
        get(urlEqualTo(url("1234")))
          .willReturn(
            aResponse()
              .withStatus(NOT_FOUND)
              .withBody(
                s"""{
                   |"error": "not found"
                   |}
                   |  """".stripMargin

              )
          )
      )
      val result = connector.deleteClient("1234").futureValue

      result.isLeft mustBe true
      val resultValue = result.left.value

      resultValue.statusCode mustBe NOT_FOUND
      resultValue.message must include("not found")
    }
    "return Left(UpstreamErrorResponse) when client delete operation returns 400 BAD_REQUEST" in {
      stubFor(
        get(urlEqualTo(url("1234")))
          .willReturn(
            aResponse()
              .withStatus(BAD_REQUEST)
              .withBody(
                s"""{
                   |"error": "error in request"
                   |}
                   |  """".stripMargin

              )
          )
      )
      val result = connector.deleteClient("1234").futureValue

      result.isLeft mustBe true
      val resultValue = result.left.value

      resultValue.statusCode mustBe BAD_REQUEST
      resultValue.message must include("error in request")
    }
    "return Left(UpstreamErrorResponse) when client delete operation returns 500" in {
      stubFor(
        get(urlEqualTo(url("1234")))
          .willReturn(
            aResponse()
              .withStatus(INTERNAL_SERVER_ERROR)
              .withBody(
                s"""{
                   |"error": "error in processing the request"
                   |}
                   |  """".stripMargin

              )
          )
      )
      val result = connector.deleteClient("1234").futureValue

      result.isLeft mustBe true
      val resultValue = result.left.value

      resultValue.statusCode mustBe INTERNAL_SERVER_ERROR
      resultValue.message must include("error in processing the request")
    }
    "return Left(Exception) when client delete operation returns 500" in {
      stubFor(
        get(urlEqualTo(url("1234")))
          .willReturn(
            aResponse()
              .withStatus(INTERNAL_SERVER_ERROR)
              .withBody(
                s"""{
                   |"error": "error in processing the request"
                   |}
                   |  """".stripMargin

              )
          )
      )
      val result = connector.deleteClient("1234").futureValue

      result.isLeft mustBe true
      val resultValue = result.left.value

      resultValue.statusCode mustBe INTERNAL_SERVER_ERROR
      resultValue.message must include("error in processing the request")
    }

    "fail with a RuntimeException when the connection is dropped" in {
      stubFor(
        get(urlEqualTo(url("1234")))
          .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER))
      )

      val ex = connector.deleteClient("1234").failed.futureValue

      ex.getClass mustBe classOf[RuntimeException]
    }


  }
}
