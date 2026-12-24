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
import uk.gov.hmrc.http.HttpReads.Implicits.*
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.http.{HeaderCarrier, StringContextOps}
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig
import uk.gov.hmrc.{http as StringContextOps, *}
import utils.PaginationHelper

import java.net.URL
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ClientsByNameConnector @Inject() (
  http: HttpClientV2,
  config: ServicesConfig,
  paginationHelper: PaginationHelper
)(implicit
  ec: ExecutionContext
) extends Logging {

  def getClientsByName(name: String, start: Int)(implicit
    hc: HeaderCarrier
  ): Future[AllClients] = {
    val baseUrl  = config.baseUrl("corporation-tax")
    val count    = paginationHelper.pageSize
    val url: URL =
      url"$baseUrl/corporation-tax/clients-by-name/$name?start=$start&count=$count"

    http
      .get(url)
      .execute[AllClients]
      .recover { case ex: Throwable =>
        logger.error(
          s"Error receiving clients by name for: $name - ${ex.getMessage}"
        )
        throw new RuntimeException(ex.getMessage)
      }
  }
}
