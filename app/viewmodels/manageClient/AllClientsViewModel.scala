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

import uk.gov.hmrc.govukfrontend.views.Aliases.Pagination
import models.manageClient.AllClients
import play.api.i18n.Messages
import play.api.mvc.Call
import utils.PaginationHelper
import viewmodels.Paginated
import views.ViewUtils.*
import utils.Constants.*

case class AllClientsViewModelRow(
  clientName: String,
  utr: String,
  companyRegNo: String,
  clientReference: String,
  action: String,
  isLink: Boolean,
  hrefClientName: Option[Call],
  hrefDelete: Option[Call]
)

case class AllClientsViewModel(
  rows: Seq[AllClientsViewModelRow],
  page: Paginated[AllClientsViewModelRow],
  pagination: Option[Pagination],
  paginationInfo: Option[String]
)

object AllClientsViewModel {

  def convertToViewModel(
    allClients: AllClients,
    pageUrl: Int => String,
    requestedPage: Option[Int],
    journeyId: Option[String],
    pageSize: Int
  )(implicit messages: Messages): AllClientsViewModel = {

    val allClientRows = allClients.clientList.map { clientList =>
      AllClientsViewModelRow(
        clientName = clientList.companyName,
        utr = clientList.utr,
        companyRegNo = clientList.companyRegNo.getOrElse(emptyString),
        clientReference = clientList.agentOwnRef.getOrElse(emptyString),
        action = messages("clientList.action.delete"),
        isLink = true,
        hrefClientName = Some(
          controllers.manageClient.routes.ClientListController.selectClient(journeyId, clientList.utr, Some(false))
        ),
        hrefDelete =
          Some(controllers.manageClient.routes.ClientListController.selectClient(journeyId, clientList.utr, Some(true)))
      )

    }

    val page = Paginated.alreadyPaginated(allClientRows, requestedPage, allClients.clientCount, pageSize)

    AllClientsViewModel(
      rows = page.items,
      page = page,
      pagination = PaginationHelper.toPagination(page, pageUrl),
      paginationInfo = PaginationHelper.paginationText(page)
    )
  }
}
