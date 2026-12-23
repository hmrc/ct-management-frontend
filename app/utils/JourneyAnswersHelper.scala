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

package utils

import models.manageClient.ClientList
import models.requests.DataRequest
import models.session.JourneyAnswers
import models.{JourneyAnswersError, JourneyAnswersNotFoundError, JourneyIdNotFoundError, UserAnswers}
import models.manageClient.ClientList
import pages.manageClient.AgentSelectedClientPage
import play.api.mvc.AnyContent

object JourneyAnswersHelper {

  def getSelectedClient(
    journeyId: Option[String],
    userAnswers: UserAnswers
  ): Option[(String, ClientList)] =
    for {
      id      <- journeyId
      journey <- userAnswers.journeyAnswers(id)
      client  <- journey.get(AgentSelectedClientPage)
    } yield (id, client)

  def getJourneyAnswers(
    journeyId: Option[String]
  )(implicit request: DataRequest[AnyContent]): Either[JourneyAnswersError, (JourneyAnswers, String)] =
    for {
      journeyId      <- journeyId.toRight(
                          JourneyIdNotFoundError(s"journeyId:$journeyId")
                        )
      journeyAnswers <- request.userAnswers
                          .journeyAnswers(journeyId)
                          .toRight(
                            JourneyAnswersNotFoundError(
                              s"Cannot retrieve JourneyAnswers journeyId:$journeyId"
                            )
                          )
    } yield (journeyAnswers, journeyId)

  def getSelectedClient(
    journeyId: Option[String],
    userAnswers: UserAnswers
  ): Option[(String, ClientList)] =
    for {
      id      <- journeyId
      journey <- userAnswers.journeyAnswers(id)
      client  <- journey.get(AgentSelectedClientPage)
    } yield (id, client)

}
