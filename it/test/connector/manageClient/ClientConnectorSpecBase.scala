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
import models.manageClient.{AllClients, ClientList}
import org.scalatest.{BeforeAndAfterAll, BeforeAndAfterEach}
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.Application
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import play.api.test.Helpers.*
import uk.gov.hmrc.http.HeaderCarrier

import scala.reflect.ClassTag

abstract class ClientConnectorSpecBase
  extends AnyFreeSpec
    with Matchers
    with ScalaFutures
    with BeforeAndAfterAll
    with BeforeAndAfterEach {

  protected val wireMockServer =
    new WireMockServer(wireMockConfig().dynamicPort())

  protected implicit val hc: HeaderCarrier = HeaderCarrier()

  protected val client =
    ClientList("1111444444", Some("12345678"), "Acme Ltd", Some("REF-1"))

  protected val paginatedResponse =
    AllClients(45, List(client), List("A"))

  protected val singleClientResponse =
    AllClients(1, List(client), List("A"))

  protected val emptyResponse =
    AllClients(0, Nil, Nil)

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
        "microservice.services.corporation-tax.port" -> wireMockServer.port(),
        "pagination.page-size" -> 20
      )
      .build()

  protected def withConnector[T: ClassTag](test: T => Unit): Unit = {
    val app = application

    running(app) {
      val connector = app.injector.instanceOf[T]

      test(connector)
    }
  }

  protected def stubResponse(endpoint: String, response: AllClients): Unit =
    wireMockServer.stubFor(
      get(urlEqualTo(endpoint))
        .willReturn(
          aResponse()
            .withStatus(OK)
            .withHeader("Content-Type", "application/json")
            .withBody(Json.stringify(Json.toJson(response)))
        )
    )

  protected def stubError(endpoint: String, status: Int): Unit =
    wireMockServer.stubFor(
      get(urlEqualTo(endpoint))
        .willReturn(
          aResponse().withStatus(status)
        )
    )

  protected def stubInvalidJson(endpoint: String): Unit =
    wireMockServer.stubFor(
      get(urlEqualTo(endpoint))
        .willReturn(
          aResponse()
            .withStatus(OK)
            .withHeader("Content-Type", "application/json")
            .withBody("""{"invalid":true}""")
        )
    )

  protected def verifyRequest(endpoint: String): Unit =
    wireMockServer.verify(
      1,
      getRequestedFor(urlEqualTo(endpoint))
    )
}