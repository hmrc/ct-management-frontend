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

package viewmodels.govuk.clients.AddOrChangeClientReferenceSummarySpec

import base.SpecBase
import controllers.actions.FakeAgentIdentifierAction
import play.api.i18n.Messages
import play.api.test.Helpers.running
import viewmodels.checkAnswers.AddOrChangeClientReferenceSummary

class AddOrChangeClientReferenceSummarySpec extends SpecBase {
  
  private def agentApplication =
    applicationBuilder(identifier = classOf[FakeAgentIdentifierAction]).build()
    
  "AddOrChangeClientReferenceSummary" - {
    
    "must return summary list row with updated ref" in {
      val application = agentApplication
      
      running(application) {

        implicit val msgs: Messages = messages(application)
        
        val result = AddOrChangeClientReferenceSummary.row("updated ref")

        result.key.content.asHtml.toString() mustEqual msgs("addOrChangeClientReference.checkYourAnswersLabel")
        result.actions.get.items.size mustEqual 1
        result.actions.get.items.head.content.asHtml.toString() must include(msgs("site.edit"))
      }
    }
  }

}
