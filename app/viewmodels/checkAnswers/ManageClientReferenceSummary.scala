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

package viewmodels.checkAnswers

import models.manageClient.ClientList
import play.api.i18n.Messages
import play.twirl.api.HtmlFormat
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.HtmlContent
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object ManageClientReferenceSummary {

  def rows(client: ClientList, journeyId: String)(implicit messages: Messages): Seq[SummaryListRow] =
    Seq(
      SummaryListRowViewModel(
        key = "manageClientReference.name",
        value = ValueViewModel(
          HtmlContent(client.companyName)
        )
      ),
      SummaryListRowViewModel(
        key = "manageClientReference.utr",
        value = ValueViewModel(
          HtmlContent(client.utr)
        )
      ),
      client.agentOwnRef match {
        case Some(ref) =>
          SummaryListRowViewModel(
            key = "manageClientReference.agentOwnRef",
            value = ValueViewModel(
              HtmlContent(HtmlFormat.escape(ref))
            ),
            actions = Seq(
              ActionItemViewModel(
                "site.change",
                controllers.manageClient.routes.AddOrChangeClientReferenceController.onPageLoad(Some(journeyId)).url
              ).withAttribute("id" -> "change-client-reference"),
              ActionItemViewModel(
                "site.delete",
                controllers.manageClient.routes.DeleteClientReferenceController.onPageLoad(Some(journeyId)).url
              ).withAttribute("id" -> "delete-client-reference")
            )
          )
        case _         =>
          SummaryListRowViewModel(
            key = "manageClientReference.agentOwnRef",
            value = ValueViewModel(
              HtmlContent("")
            ),
            actions = Seq(
              ActionItemViewModel(
                "manageClientReference.add",
                controllers.manageClient.routes.AddOrChangeClientReferenceController.onPageLoad(Some(journeyId)).url
              ).withAttribute("id" -> "add-client-reference")
            )
          )
      }
    )

}
