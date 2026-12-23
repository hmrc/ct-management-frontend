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
import models.manageClient.ClientList
import play.api.i18n.Messages
import play.api.test.Helpers.running
import viewmodels.checkAnswers.ManageClientReferenceSummary

class ManageClientReferenceSummarySpec extends SpecBase {

  private def agentApplication =
    applicationBuilder(identifier = classOf[FakeAgentIdentifierAction]).build()

  private val client: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("Company Reg"),
    companyName = "Company Name ltd",
    agentOwnRef = Some("Agent Ref")
  )

  private val clientNoAgentRef: ClientList = ClientList(
    utr = "123456789",
    companyRegNo = Some("Company Reg"),
    companyName = "Company Name ltd",
    agentOwnRef = None
  )

  "AddOrChangeClientReferenceSummary" - {

    "must return summary list rows when agent own ref is present" in {
      val application = agentApplication

      running(application) {

        implicit val msgs: Messages = messages(application)

        val result = ManageClientReferenceSummary.rows(client, "tab-1")

        result.map(_.key.content.asHtml.toString()) mustEqual Seq(
          msgs("manageClientReference.name"),
          msgs("manageClientReference.utr"),
          msgs("manageClientReference.agentOwnRef")
        )

        result.map(_.value.content.asHtml.toString()) mustEqual Seq(
          client.companyName,
          client.utr,
          client.agentOwnRef.getOrElse("")
        )

        result(2).actions.get.items.map(_.content.asHtml.toString()).mkString must include(msgs("site.change"))
        result(2).actions.get.items.map(_.content.asHtml.toString()).mkString must include(msgs("site.delete"))
      }
    }

    "must return summary list rows when agent own ref is not present" in {
      val application = agentApplication

      running(application) {

        implicit val msgs: Messages = messages(application)

        val result = ManageClientReferenceSummary.rows(clientNoAgentRef, "tab-1")

        result.map(_.key.content.asHtml.toString()) mustEqual Seq(
          msgs("manageClientReference.name"),
          msgs("manageClientReference.utr"),
          msgs("manageClientReference.agentOwnRef")
        )

        result.map(_.value.content.asHtml.toString()) mustEqual Seq(
          clientNoAgentRef.companyName,
          clientNoAgentRef.utr,
          clientNoAgentRef.agentOwnRef.getOrElse("")
        )

        result(2).actions.get.items.map(_.content.asHtml.toString()).mkString must include(
          msgs("manageClientReference.add")
        )
      }
    }
  }
}
