package connector.manageClient

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import connectors.manageClient.DeleteClientReferenceConnector
import models.manageClient.DeleteClientReferenceStatus
import org.scalatest.{BeforeAndAfterAll, BeforeAndAfterEach}
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.Helpers.running
import uk.gov.hmrc.http.HeaderCarrier

class DeleteClientReferenceConnectorSpec
  extends AnyFreeSpec
    with Matchers
    with ScalaFutures
    with BeforeAndAfterAll
    with BeforeAndAfterEach {

  private val wireMockServer =
    new WireMockServer(
      wireMockConfig().dynamicPort()
    )

  private val utr = "1111444444"
  private val agentReference = "ABC123"

  private val endpoint =
    s"/corporation-tax/change-client-reference/$utr/$agentReference"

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

  private def application =
    new GuiceApplicationBuilder()
      .configure(
        "microservice.services.corporation-tax.host" ->
          "localhost",
        "microservice.services.corporation-tax.port" ->
          wireMockServer.port()
      )
      .build()

  "DeleteClientReferenceConnector" - {

    "must return a successful deletion response" in {

      wireMockServer.stubFor(
        delete(urlEqualTo(endpoint))
          .willReturn(
            aResponse()
              .withStatus(200)
              .withHeader(
                "Content-Type",
                "application/json"
              )
              .withBody("""{"deleteStatus":true}""")
          )
      )

      val app = application

      running(app) {

        val connector =
          app.injector.instanceOf[
            DeleteClientReferenceConnector
          ]

        connector.deleteClient(utr, agentReference)
          .futureValue mustEqual
          Right(DeleteClientReferenceStatus(true))

        wireMockServer.verify(
          1,
          deleteRequestedFor(urlEqualTo(endpoint))
        )
      }
    }

    "must return an unsuccessful deletion response" in {

      wireMockServer.stubFor(
        delete(urlEqualTo(endpoint))
          .willReturn(
            aResponse()
              .withStatus(200)
              .withHeader(
                "Content-Type",
                "application/json"
              )
              .withBody("""{"deleteStatus":false}""")
          )
      )

      val app = application

      running(app) {

        val connector =
          app.injector.instanceOf[
            DeleteClientReferenceConnector
          ]

        connector.deleteClient(utr, agentReference)
          .futureValue mustEqual
          Right(DeleteClientReferenceStatus(false))
      }
    }

    "must return an upstream error for Bad Request" in {

      wireMockServer.stubFor(
        delete(urlEqualTo(endpoint))
          .willReturn(
            aResponse().withStatus(400)
          )
      )

      val app = application

      running(app) {

        val connector =
          app.injector.instanceOf[
            DeleteClientReferenceConnector
          ]

        val result =
          connector.deleteClient(utr, agentReference)
            .futureValue

        result.isLeft mustBe true

        result.swap.toOption.get.statusCode mustEqual 400
      }
    }

    "must return an upstream error for Not Found" in {

      wireMockServer.stubFor(
        delete(urlEqualTo(endpoint))
          .willReturn(
            aResponse().withStatus(404)
          )
      )

      val app = application

      running(app) {

        val connector =
          app.injector.instanceOf[
            DeleteClientReferenceConnector
          ]

        val result =
          connector.deleteClient(utr, agentReference)
            .futureValue

        result.isLeft mustBe true

        result.swap.toOption.get.statusCode mustEqual 404
      }
    }

    "must return an upstream error for Internal Server Error" in {

      wireMockServer.stubFor(
        delete(urlEqualTo(endpoint))
          .willReturn(
            aResponse().withStatus(500)
          )
      )

      val app = application

      running(app) {

        val connector =
          app.injector.instanceOf[
            DeleteClientReferenceConnector
          ]

        val result =
          connector.deleteClient(utr, agentReference)
            .futureValue

        result.isLeft mustBe true

        result.swap.toOption.get.statusCode mustEqual 500
      }
    }
  }
}