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

import base.SpecBase
import config.FrontendAppConfig
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.i18n.{Messages, MessagesApi}
import play.api.test.FakeRequest
import viewmodels.Paginated

class PaginationHelperSpec extends SpecBase with MockitoSugar {

  private val application = applicationBuilder().build()

  private implicit val messages: Messages =
    application.injector.instanceOf[MessagesApi].preferred(FakeRequest())

  private val pageUrl: Int => String =
    page => s"/view-clients?page=$page"

  private def helper(pageSize: Int): PaginationHelper = {
    val appConfig = mock[FrontendAppConfig]

    when(appConfig.paginationPageSize).thenReturn(pageSize)

    new PaginationHelper(appConfig)
  }

  private def paginated(
    page: Int,
    totalPages: Int,
    totalItems: Int,
    firstItemNumber: Int,
    lastItemNumber: Int,
    needsPagination: Boolean = true
  ): Paginated[String] = {
    val result = mock[Paginated[String]]

    when(result.page).thenReturn(page)
    when(result.totalPages).thenReturn(totalPages)
    when(result.totalItems).thenReturn(totalItems)
    when(result.firstItemNumber).thenReturn(firstItemNumber)
    when(result.lastItemNumber).thenReturn(lastItemNumber)
    when(result.needsPagination).thenReturn(needsPagination)

    result
  }

  "PaginationHelper" - {

    "pageSize" - {

      "must return the configured page size" in {
        helper(10).pageSize mustEqual 10
      }

      "must return a different configured page size" in {
        helper(20).pageSize mustEqual 20
      }
    }

    "configured startIndexCountHelper" - {

      "must return zero when no page number is provided" in {
        helper(10).startIndexCountHelper(None) mustEqual 0
      }

      "must return zero for the first page" in {
        helper(10).startIndexCountHelper(Some(1)) mustEqual 0
      }

      "must return the correct start index for the second page" in {
        helper(10).startIndexCountHelper(Some(2)) mustEqual 10
      }

      "must return the correct start index for the third page" in {
        helper(10).startIndexCountHelper(Some(3)) mustEqual 20
      }

      "must use the configured page size when calculating the start index" in {
        val paginationHelper = helper(25)

        paginationHelper.startIndexCountHelper(Some(2)) mustEqual 25
        paginationHelper.startIndexCountHelper(Some(3)) mustEqual 50
      }
    }

    "startIndexCountHelper" - {

      "must return zero when no page number is provided" in {
        PaginationHelper.startIndexCountHelper(None, 10) mustEqual 0
      }

      "must return zero for the first page" in {
        PaginationHelper.startIndexCountHelper(Some(1), 10) mustEqual 0
      }

      "must return the correct start index for the second page" in {
        PaginationHelper.startIndexCountHelper(Some(2), 10) mustEqual 10
      }

      "must return the correct start index for the third page" in {
        PaginationHelper.startIndexCountHelper(Some(3), 10) mustEqual 20
      }

      "must calculate the start index using the supplied count" in {
        PaginationHelper.startIndexCountHelper(Some(3), 20) mustEqual 40
      }
    }

    "paginationText" - {

      "must return None when pagination is not required" in {
        val result = paginated(
          page = 1,
          totalPages = 1,
          totalItems = 5,
          firstItemNumber = 1,
          lastItemNumber = 5,
          needsPagination = false
        )

        PaginationHelper.paginationText(result) mustBe None
      }

      "must return pagination information for the first page" in {
        val result = paginated(
          page = 1,
          totalPages = 5,
          totalItems = 47,
          firstItemNumber = 1,
          lastItemNumber = 10
        )

        PaginationHelper.paginationText(result) mustEqual
          Some(messages("paginationInfo", 1, 10, 47))
      }

      "must return pagination information for the second page" in {
        val result = paginated(
          page = 2,
          totalPages = 5,
          totalItems = 47,
          firstItemNumber = 11,
          lastItemNumber = 20
        )

        PaginationHelper.paginationText(result) mustEqual
          Some(messages("paginationInfo", 11, 20, 47))
      }

      "must return pagination information for the last page" in {
        val result = paginated(
          page = 5,
          totalPages = 5,
          totalItems = 47,
          firstItemNumber = 41,
          lastItemNumber = 47
        )

        PaginationHelper.paginationText(result) mustEqual
          Some(messages("paginationInfo", 41, 47, 47))
      }
    }

    "toPagination" - {

      "must return None when pagination is not required" in {
        val result = paginated(
          page = 1,
          totalPages = 1,
          totalItems = 5,
          firstItemNumber = 1,
          lastItemNumber = 5,
          needsPagination = false
        )

        PaginationHelper.toPagination(result, pageUrl) mustBe None
      }

      "must return a next link and no previous link for the first page" in {
        val result = paginated(
          page = 1,
          totalPages = 5,
          totalItems = 47,
          firstItemNumber = 1,
          lastItemNumber = 10
        )

        val pagination =
          PaginationHelper.toPagination(result, pageUrl).value

        pagination.previous mustBe None
        pagination.next.value.href mustEqual pageUrl(2)
        pagination.next.value.text mustEqual
          Some(messages("paginationInfo.text.next"))
        pagination.next.value.labelText mustEqual
          Some(messages("paginationInfo.labelText.next"))
      }

      "must return previous and next links for a middle page" in {
        val result = paginated(
          page = 3,
          totalPages = 5,
          totalItems = 47,
          firstItemNumber = 21,
          lastItemNumber = 30
        )

        val pagination =
          PaginationHelper.toPagination(result, pageUrl).value

        pagination.previous.value.href mustEqual pageUrl(2)
        pagination.next.value.href mustEqual pageUrl(4)

        pagination.previous.value.text mustEqual
          Some(messages("paginationInfo.text.previous"))
        pagination.previous.value.labelText mustEqual
          Some(messages("paginationInfo.labelText.previous"))
      }

      "must return a previous link and no next link for the last page" in {
        val result = paginated(
          page = 5,
          totalPages = 5,
          totalItems = 47,
          firstItemNumber = 41,
          lastItemNumber = 47
        )

        val pagination =
          PaginationHelper.toPagination(result, pageUrl).value

        pagination.previous.value.href mustEqual pageUrl(4)
        pagination.next mustBe None
      }

      "must mark the current page as selected" in {
        val result = paginated(
          page = 3,
          totalPages = 5,
          totalItems = 47,
          firstItemNumber = 21,
          lastItemNumber = 30
        )

        val pagination =
          PaginationHelper.toPagination(result, pageUrl).value

        val currentItems =
          pagination.items.value.filter(_.current.contains(true))

        currentItems.size mustEqual 1
        currentItems.head.number mustEqual Some("3")
        currentItems.head.href mustEqual pageUrl(3)
      }

      "must include the first and last pages" in {
        val result = paginated(
          page = 5,
          totalPages = 10,
          totalItems = 100,
          firstItemNumber = 41,
          lastItemNumber = 50
        )

        val pagination =
          PaginationHelper.toPagination(result, pageUrl).value

        val pageNumbers =
          pagination.items.value.flatMap(_.number)

        pageNumbers mustEqual Seq("1", "4", "5", "6", "10")
      }

      "must include ellipsis between non-consecutive pages" in {
        val result = paginated(
          page = 5,
          totalPages = 10,
          totalItems = 100,
          firstItemNumber = 41,
          lastItemNumber = 50
        )

        val pagination =
          PaginationHelper.toPagination(result, pageUrl).value

        val items = pagination.items.value

        items.size mustEqual 7
        items(1).ellipsis mustEqual Some(true)
        items(5).ellipsis mustEqual Some(true)
      }

      "must not include ellipsis when all pages are consecutive" in {
        val result = paginated(
          page = 2,
          totalPages = 3,
          totalItems = 25,
          firstItemNumber = 11,
          lastItemNumber = 20
        )

        val pagination =
          PaginationHelper.toPagination(result, pageUrl).value

        val items = pagination.items.value

        items.flatMap(_.number) mustEqual Seq("1", "2", "3")
        items.exists(_.ellipsis.contains(true)) mustBe false
      }

      "must generate the correct URL for each page" in {
        val result = paginated(
          page = 2,
          totalPages = 3,
          totalItems = 25,
          firstItemNumber = 11,
          lastItemNumber = 20
        )

        val pagination =
          PaginationHelper.toPagination(result, pageUrl).value

        pagination.items.value.map(_.href) mustEqual Seq(
          pageUrl(1),
          pageUrl(2),
          pageUrl(3)
        )
      }

      "must preserve search criteria and journey ID in pagination links" in {
        val result = paginated(
          page = 2,
          totalPages = 3,
          totalItems = 25,
          firstItemNumber = 11,
          lastItemNumber = 20
        )

        val filteredPageUrl: Int => String =
          page => s"/view-clients?page=$page&journeyId=tab-1&search=Acme&filter=clientName"

        val pagination =
          PaginationHelper.toPagination(result, filteredPageUrl).value

        pagination.previous.value.href mustEqual filteredPageUrl(1)
        pagination.next.value.href mustEqual filteredPageUrl(3)

        pagination.items.value.map(_.href) mustEqual Seq(
          filteredPageUrl(1),
          filteredPageUrl(2),
          filteredPageUrl(3)
        )
      }
    }
  }
}
