package services.manageClient

import connectors.manageClient.{ClientListConnector, DeleteClientConnector}
import models.manageClient.{AllClients, DeleteClientStatus}
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.Future


class DeleteClientService @Inject() (
                                    connector: DeleteClientConnector
                                  ) extends Logging {

  def getAllClients(utr:String)(implicit hc: HeaderCarrier): Future[DeleteClientStatus] = {
    logger.info("Invoking delete operation for client ")
    connector.deleteClient(utr)
  }
}
