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

import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.HtmlContent
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object AddOrChangeClientReferenceSummary {

  def row(
    answerText: String,
    editUrl: String = controllers.manageClient.routes.AddOrChangeClientReferenceController.onPageLoad().url
  )(implicit messages: Messages): SummaryListRow = {
    // TODO update so value is pulled from session once in place
    val value = ValueViewModel(
      HtmlContent(answerText)
    )

    SummaryListRowViewModel(
      key = "addOrChangeClientReference.checkYourAnswersLabel",
      value = value,
      actions = Seq(
        ActionItemViewModel(
          "site.edit",
          editUrl
        )
      )
    )
  }
}
