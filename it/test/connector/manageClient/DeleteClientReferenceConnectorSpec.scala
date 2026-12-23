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

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import connectors.manageClient.DeleteClientReferenceConnector
import models.manageClient.RemoveClientResponse
import org.scalatest.{BeforeAndAfterAll, BeforeAndAfterEach}
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.Application
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.Helpers.*
import uk.gov.hmrc.http.HeaderCarrier

class DeleteClientReferenceConnectorSpec
  extends AnyFreeSpec
    with Matchers
    with ScalaFutures
    with BeforeAndAfterAll
    with BeforeAndAfterEach {

  private val wireMockServer =
    new WireMockServer(wireMockConfig().dynamicPort())

  private val utr = "1111444444"

  private val endpoint =
    s"/corporation-tax/remove-client-by-utr/$utr"

  private implicit val hc: HeaderCarrier = HeaderCarrier()

  override def beforeAll(): Unit = {
    super.beforeAll()
    wireMockServer.start()
  }

  override def beforeEach(): Unit = {
    super.beforeEach()
    wireMockServer.resetAll()
  }

  override def afterAll(): Unit = {
    try wireMockServer.stop()
    finally super.afterAll()
  }

  private def application: Application =
    new GuiceApplicationBuilder()
      .configure(
        "microservice.services.corporation-tax.host" -> "localhost",
        "microservice.services.corporation-tax.port" -> wireMockServer.port()
      )
      .build()

  private def withConnector(
                             test: DeleteClientReferenceConnector => Unit
                           ): Unit = {
    val app = application

    running(app) {
      val connector =
        app.injector.instanceOf[DeleteClientReferenceConnector]

      test(connector)
    }
  }

  private def verifyRequest(): Unit =
    wireMockServer.verify(
      1,
      deleteRequestedFor(urlEqualTo(endpoint))
    )

  "DeleteClientReferenceConnector" - {

    "must return a successful deletion response" in {

      wireMockServer.stubFor(
        delete(urlEqualTo(endpoint))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody("""{"changeStatus":true}""")
          )
      )

      withConnector { connector =>
        connector
          .deleteClient(utr)
          .futureValue mustEqual Right(RemoveClientResponse(true))

        verifyRequest()
      }
    }

    "must return an unsuccessful deletion response" in {

      wireMockServer.stubFor(
        delete(urlEqualTo(endpoint))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody("""{"changeStatus":false}""")
          )
      )

      withConnector { connector =>
        connector
          .deleteClient(utr)
          .futureValue mustEqual Right(RemoveClientResponse(false))

        verifyRequest()
      }
    }

    Seq(
      BAD_REQUEST           -> "Bad Request",
      NOT_FOUND             -> "Not Found",
      INTERNAL_SERVER_ERROR -> "Internal Server Error"
    ).foreach { case (status, description) =>

      s"must return an upstream error for $description" in {

        wireMockServer.stubFor(
          delete(urlEqualTo(endpoint))
            .willReturn(
              aResponse().withStatus(status)
            )
        )

        withConnector { connector =>
          val result =
            connector.deleteClient(utr).futureValue

          result match {
            case Left(error) =>
              error.statusCode mustEqual status

            case Right(response) =>
              fail(s"Expected upstream error $status but got $response")
          }

          verifyRequest()
        }
      }
    }
  }
}