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

package viewmodels.manageClient

import controllers.manageClient.routes
import models.manageClient.{ClientList, DeleteClientReference}
import play.api.data.Form
import play.api.i18n.Messages
import play.api.mvc.Call
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.radios.{RadioItem, Radios}
import viewmodels.LegendSize
import viewmodels.govuk.all.*

case class DeleteClientReferenceViewModel(
  form: Form[DeleteClientReference],
  postAction: Call,
  clientName: String,
  journeyId: String,
  radios: Radios
)

object DeleteClientReferenceViewModel {

  def from(
    client: ClientList,
    journeyId: String,
    form: Form[DeleteClientReference]
  )(implicit messages: Messages): DeleteClientReferenceViewModel =
    DeleteClientReferenceViewModel(
      form = form,
      postAction = routes.DeleteClientReferenceController
        .onSubmit(Some(journeyId)),
      clientName = client.companyName,
      journeyId = journeyId,
      radios = RadiosViewModel(
        field = form("value"),
        legend = LegendViewModel(
          messages("manageClient.deleteClientReference.heading", client.companyName)
        ).asPageHeading(LegendSize.Large),
        items = Seq(
          RadioItem(
            value = Some("true"),
            content = Text(messages("site.yes"))
          ),
          RadioItem(
            value = Some("false"),
            content = Text(messages("site.no"))
          )
        )
      ).inline()
    )
}
