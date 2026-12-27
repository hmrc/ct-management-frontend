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

package viewmodels

import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.breadcrumbs.{Breadcrumbs, BreadcrumbsItem}
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.Text

object PageBreadcrumbs {

  def clientDeleted(journeyId: String)(implicit messages: Messages): Breadcrumbs =
    Breadcrumbs(
      items = Seq(
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.home")),
          href = Some(
            controllers.routes.IndexController
              .onPageLoad(Some(journeyId))
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.ViewClients")),
          href = Some(
            controllers.manageClient.routes.AllClientsController
              .onPageLoad(Some(journeyId))
              .url
          )
        )
      )
    )

  def clientRefDeleted(journeyId: String)(implicit messages: Messages): Breadcrumbs =
    Breadcrumbs(
      items = Seq(
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.home")),
          href = Some(
            controllers.routes.IndexController.onPageLoad(Some(journeyId)).url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.ViewClients")),
          href = Some(
            controllers.manageClient.routes.AllClientsController
              .onPageLoad(Some(journeyId))
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.clientsName")),
          href = Some(
            controllers.manageClient.routes.ViewClientController
              .onPageLoad(Some(journeyId))
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.manageClient")),
          href = Some(
            controllers.manageClient.routes.ManageClientReferenceController
              .onPageLoad(Some(journeyId))
              .url
          )
        )
      )
    )

  def clientRefUpdatedCompleted(journeyId: Option[String])(implicit messages: Messages): Breadcrumbs =
    Breadcrumbs(
      items = Seq(
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.home")),
          href = Some(
            controllers.routes.IndexController.onPageLoad(journeyId).url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.ViewClients")),
          href = Some(
            controllers.manageClient.routes.AllClientsController
              .onPageLoad(journeyId)
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.clientsName")),
          href = Some(
            controllers.manageClient.routes.ViewClientController
              .onPageLoad(journeyId)
              .url
          )
        )
        /*     //todo Add the below when its merged
           BreadcrumbsItem(
             content = Text(messages("breadcrumbs.manageClient")),
             href = Some(
               controllers.manageClient.routes.ManageClientReferenceController
                 .onPageLoad(journeyId).url
             )
           )*/
      )
    )
  def clientRefUpdated(implicit messages: Messages): Breadcrumbs =
    // TODO: Add hrefs
    Breadcrumbs(
      items = Seq(
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.home")),
          href = Some("/")
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.ViewClients")),
          href = Some("/clients/view-clients")
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.clientsName")),
          href = Some("/clients/clientName")
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.manageClient")),
          href = Some("/clients/manageClient")
        )
      )
    )

  def addOrChangeClientRef(journeyId: String)(implicit messages: Messages): Breadcrumbs =
    Breadcrumbs(
      items = Seq(
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.home")),
          href = Some(
            controllers.routes.IndexController
              .onPageLoad(None)
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.ViewClients")),
          href = Some(
            controllers.manageClient.routes.AllClientsController
              .onPageLoad(Some(journeyId))
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.clientsName")),
          href = Some(
            controllers.manageClient.routes.ViewClientController
              .onPageLoad(Some(journeyId))
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.manageClient")),
          href = Some(
            controllers.manageClient.routes.ManageClientReferenceController
              .onPageLoad(Some(journeyId))
              .url
          )
        )
      )
    )

  def viewClient(journeyId: Option[String])(implicit
    messages: Messages
  ): Breadcrumbs =
    Breadcrumbs(
      items = Seq(
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.home")),
          href = Some(
            controllers.routes.IndexController
              .onPageLoad(None)
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.ViewClients")),
          href = Some(
            controllers.manageClient.routes.AllClientsController
              .onPageLoad(journeyId)
              .url
          )
        )
      )
    )

  def viewClients(journeyId: Option[String])(implicit
    messages: Messages
  ): Breadcrumbs =
    Breadcrumbs(
      items = Seq(
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.home")),
          href = Some(
            controllers.routes.IndexController
              .onPageLoad(None)
              .url
          )
        )
      )
    )

  def manageClient(journeyId: String)(implicit messages: Messages): Breadcrumbs =
    // TODO add href for client name
    Breadcrumbs(
      items = Seq(
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.home")),
          href = Some(
            controllers.routes.IndexController
              .onPageLoad(None)
              .url
          )
        ),
        BreadcrumbsItem(
          content = Text(messages("breadcrumbs.ViewClients")),
          href = Some(
            controllers.manageClient.routes.AllClientsController
              .onPageLoad(Some(journeyId))
              .url
          )
        )
      )
    )
}
