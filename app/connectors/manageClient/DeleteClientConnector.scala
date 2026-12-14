package connectors.manageClient

import models.agentValidation.HasClient
import models.manageClient.DeleteClientStatus
import play.api.Logging
import uk.gov.hmrc.http.{HeaderCarrier, StringContextOps, UpstreamErrorResponse}
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import java.net.URL
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class DeleteClientConnector @Inject()(http: HttpClientV2, config: ServicesConfig)(implicit
                                                                                  ec: ExecutionContext
) extends Logging {

  def deleteClient(utr: String)(implicit
                           hc: HeaderCarrier
  ): Future[DeleteClientStatus] = {
    val baseUrl = config.baseUrl("corporation-tax")
    val url: URL = url"$baseUrl/corporation-tax/has-client/$utr"

    http
      .get(url)
      .execute[DeleteClientStatus]
      .recover {
        case u: UpstreamErrorResponse =>
          logger.error(
            s"Error from Upstream : $u"
          )
          throw u
        case ex: Throwable =>
          logger.error(
            s"Exception from BE: $ex"
          )
          throw new RuntimeException(ex.getMessage)
      }
  }

}
