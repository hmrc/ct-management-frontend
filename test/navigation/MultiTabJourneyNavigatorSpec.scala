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

package navigation

import base.SpecBase
import controllers.routes
import models.*
import pages.Page

class MultiTabJourneyNavigatorSpec extends SpecBase {
  private val navigator = new MultiTabJourneyNavigator()
  private case object UnknownPage extends Page

  "MultiTabJourneyNavigator" - {
    "must retain the journey ID in normal mode" in {
      navigator.nextJourneyPage(UnknownPage, NormalMode, "tab-1", emptyUserAnswers) mustBe routes.IndexController
        .onPageLoad(Some("tab-1"))
    }
    "must retain the journey ID in check mode" in {
      navigator.nextJourneyPage(
        UnknownPage,
        CheckMode,
        "tab-2",
        emptyUserAnswers
      ) mustBe routes.CheckYourAnswersController.onPageLoad(Some("tab-2"))
    }
  }
}
