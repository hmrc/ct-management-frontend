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

package connectors.manageClient

import models.manageClient.AllClients
import play.api.Logging
import uk.gov.hmrc.*
import uk.gov.hmrc.http.HttpReads.Implicits.*
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.http.{HeaderCarrier, StringContextOps, UpstreamErrorResponse}
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig
import utils.PaginationHelper

import java.net.URL
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class AllClientsConnector @Inject() (
  http: HttpClientV2,
  appConfig: ServicesConfig,
  paginationHelper: PaginationHelper
)(implicit
  ec: ExecutionContext
) extends Logging {

  def getAllClients(start: Int)(implicit
    hc: HeaderCarrier
  ): Future[AllClients] =
    getAllClients(start, paginationHelper.pageSize, 0, "ASC")

  def getAllClients(start: Int, count: Int, sort: Int, order: String)(implicit
    hc: HeaderCarrier
  ): Future[AllClients] = {

    val base = appConfig.baseUrl("corporation-tax")

    val url: URL = url"$base/corporation-tax/all-clients?start=$start&count=$count&sort=$sort&order=$order"

    http
      .get(url)
      .execute[AllClients]
      .recover {
        case e: UpstreamErrorResponse =>
          logger.error(
            s"Upstream error - ${e.getMessage}"
          )
          throw e
        case e: Throwable             =>
          logger.error(
            s" Error while retrieving client list: ${e.getMessage}"
          )
          throw new RuntimeException(e.getMessage)
      }
  }
}
