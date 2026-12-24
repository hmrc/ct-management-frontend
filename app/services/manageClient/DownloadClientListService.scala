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

package services.manageClient

import connectors.manageClient.AllClientsConnector
import models.manageClient.{ClientList, ClientListDetails, ClientListExport}
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier
import utils.Constants.emptyString

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class DownloadClientListService @Inject (allClientsConnector: AllClientsConnector)()(implicit ec: ExecutionContext)
    extends Logging {

  def getExportClientList(
    start: Int,
    count: Int,
    sort: Int,
    order: String
  )(implicit
    hc: HeaderCarrier
  ): Future[ClientListExport] =
    for {
      allClients <- allClientsConnector.getAllClients(start, count, sort, order)
    } yield {
      val clientDetailsList: List[ClientListDetails] =
        allClients.clientList.map(value => normaliseAndTransformClientList(value))
      ClientListExport(
        clientList = clientDetailsList
      )
    }

  private def normaliseAndTransformClientList(clientList: ClientList): ClientListDetails =
    ClientListDetails(
      utr = clientList.utr,
      companyRegNo = clientList.companyRegNo.getOrElse(emptyString),
      companyName = clientList.companyName,
      agentOwnRef = clientList.agentOwnRef.getOrElse(emptyString)
    )

}
