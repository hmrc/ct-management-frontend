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

// TODO: Temporary impl to test if the client list can be loaded
package services.manageClient

import connectors.manageClient.AllClientsConnector
import models.manageClient.AllClients
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.Future

class AllClientsService @Inject()(
                                   allClientsConnector: AllClientsConnector
                                 ) extends Logging {

  def getAllClients(start: Int)(implicit
                                                                                                               hc: HeaderCarrier
  ): Future[AllClients] = {
    logger.info(
      s"Calling connector for getting All Clients with start: $start"
    )
    
    allClientsConnector.getAllClients(start)
  }
}
