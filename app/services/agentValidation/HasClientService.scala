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

package services.agentValidation

import connectors.agentValidation.HasClientConnector
import models.agentValidation.HasClient
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.Future

class HasClientService @Inject() (
  connector: HasClientConnector
) extends Logging {

  def getHasClient(utr: Option[Long])(implicit
    hc: HeaderCarrier
  ): Future[HasClient] = {
    logger.info(
      s"Calling HasClientConnector" + connector
    )
    utr match {
      // TODO when local testing is completed rollback to the org version form git
      case Some(value) => getHasClient(value)
      case None        =>
        Future.failed(new IllegalArgumentException(s"Invalid format provided for utr:$utr"))
    }

  }

  /** These UTRs 8754000131,8754000038 and 1543423743 return false values
    */
  private def getHasClient(utr: Long): Future[HasClient] =
    utr match {
      case 8901324101L => Future.successful(HasClient(true))
      case 8754000131L => Future.successful(HasClient(false))
      case 8754000038L => Future.successful(HasClient(false))
      case 1543423743L => Future.successful(HasClient(false))
      case 8754000130L => Future.successful(HasClient(true))
      case _           => Future.successful(HasClient(true))
    }
}
