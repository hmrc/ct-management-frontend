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

package controllers

import base.SpecBase
import controllers.actions.StubIdentifierAction
import models.UserAnswers
import models.manageClient.{AllClients, ClientList}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.AllClientsPage
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.manageClient.AllClientsService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.IndexView

import scala.concurrent.{ExecutionContext, Future}

class IndexControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()
  private val cc          = application.injector.instanceOf[MessagesControllerComponents]
  private val view        = application.injector.instanceOf[IndexView]

  private val userId = "test-user-id"

  private val clients = AllClients(
    2,
    List(
      ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1")),
      ClientList("0987654321", None, "Beta Ltd", None)
    ),
    List("A", "B")
  )

  private val allClientsUrl = controllers.manageClient.routes.AllClientsController.onPageLoad().url

  private def controllerFor(isAgent: Boolean, repo: SessionRepository, service: AllClientsService) =
    new IndexController(
      cc,
      new StubIdentifierAction(
        irAgentReference = if (isAgent) Some("ABC123") else None,
        isAgentUser = isAgent
      ),
      repo,
      service,
      view
    )

  private def savedAnswers(repo: SessionRepository): UserAnswers = {
    val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
    verify(repo).set(captor.capture())
    captor.getValue
  }

  private def mocks(existing: Option[UserAnswers] = None) = {
    val repo    = mock[SessionRepository]
    val service = mock[AllClientsService]
    when(repo.get(any[String]())).thenReturn(Future.successful(existing))
    when(repo.set(any[UserAnswers]())).thenReturn(Future.successful(true))
    (repo, service)
  }

  "IndexController" - {

    "when no session exists" - {

      "for an agent" - {

        "must save all clients in the session and show the All clients link" in {
          val (repo, service) = mocks()
          when(service.getAllClients(any[HeaderCarrier]())).thenReturn(Future.successful(clients))

          val result = controllerFor(true, repo, service).onPageLoad()(FakeRequest(GET, "/"))

          status(result) mustEqual OK
          contentAsString(result) must include(allClientsUrl)

          val saved = savedAnswers(repo)
          saved.id mustEqual userId
          saved.get(AllClientsPage) mustEqual Some(clients)
        }

        "must not show the link when the client list is empty" in {
          val (repo, service) = mocks()
          when(service.getAllClients(any[HeaderCarrier]()))
            .thenReturn(Future.successful(AllClients(0, Nil, Nil)))

          val result = controllerFor(true, repo, service).onPageLoad()(FakeRequest(GET, "/"))

          status(result) mustEqual OK
          contentAsString(result) mustNot include(allClientsUrl)
        }

        "must still load the page, without the link, when the clients cannot be retrieved" in {
          val (repo, service) = mocks()
          when(service.getAllClients(any[HeaderCarrier]()))
            .thenReturn(Future.failed(new RuntimeException("boom")))

          val result = controllerFor(true, repo, service).onPageLoad()(FakeRequest(GET, "/"))

          status(result) mustEqual OK
          contentAsString(result) mustNot include(allClientsUrl)
          savedAnswers(repo).get(AllClientsPage) mustBe None
        }
      }

      "for an organisation" - {

        "must create an empty session, not call the client service and show no link" in {
          val (repo, service) = mocks()

          val result = controllerFor(false, repo, service).onPageLoad()(FakeRequest(GET, "/"))

          status(result) mustEqual OK
          contentAsString(result) mustNot include(allClientsUrl)
          verifyNoInteractions(service)
          savedAnswers(repo).get(AllClientsPage) mustBe None
        }
      }
    }

    "when a session already exists" - {

      "must not overwrite the session or call the client service, and show the link when clients are stored" in {
        val existing        = UserAnswers(userId).set(AllClientsPage, clients).get
        val (repo, service) = mocks(Some(existing))

        val result = controllerFor(true, repo, service).onPageLoad()(FakeRequest(GET, "/"))

        status(result) mustEqual OK
        contentAsString(result) must include(allClientsUrl)
        verify(repo, never()).set(any[UserAnswers]())
        verifyNoInteractions(service)
      }

      "must not show the link when the stored client list is empty" in {
        val existing        = UserAnswers(userId).set(AllClientsPage, AllClients(0, Nil, Nil)).get
        val (repo, service) = mocks(Some(existing))

        val result = controllerFor(true, repo, service).onPageLoad()(FakeRequest(GET, "/"))

        status(result) mustEqual OK
        contentAsString(result) mustNot include(allClientsUrl)
        verify(repo, never()).set(any[UserAnswers]())
        verifyNoInteractions(service)
      }

      "must not show the link when no clients are stored" in {
        val (repo, service) = mocks(Some(UserAnswers(userId)))

        val result = controllerFor(true, repo, service).onPageLoad()(FakeRequest(GET, "/"))

        status(result) mustEqual OK
        contentAsString(result) mustNot include(allClientsUrl)
        verify(repo, never()).set(any[UserAnswers]())
        verifyNoInteractions(service)
      }

      "must not write to the session for an organisation" in {
        val (repo, service) = mocks(Some(UserAnswers(userId)))

        val result = controllerFor(false, repo, service).onPageLoad()(FakeRequest(GET, "/"))

        status(result) mustEqual OK
        verify(repo, never()).set(any[UserAnswers]())
        verifyNoInteractions(service)
      }
    }
  }
}
