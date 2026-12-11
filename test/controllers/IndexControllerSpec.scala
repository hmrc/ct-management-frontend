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
import config.FrontendAppConfig
import controllers.actions.HomeIdentifierAction
import models.UserAnswers
import models.agentValidation.ClientListDownloadStatusTransformed
import models.agentValidation.ClientListDownloadStatusTransformed.{Failed, InProgress, InitiateDownload, Succeeded}
import models.manageClient.{AllClients, ClientList}
import models.requests.IdentifierRequest
import models.session.{AgentActor, JourneyAnswers, OrganisationActor, SessionActor}
import play.api.libs.json.Json
import java.time.Instant
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import play.api.i18n.Messages
import play.api.mvc.*
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.agentValidation.ClientListDownloadStatusService
import services.manageClient.AllClientsService
import uk.gov.hmrc.auth.core.AuthConnector
import uk.gov.hmrc.http.HeaderCarrier
import views.html.*

import scala.concurrent.{ExecutionContext, Future}

class IndexControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application             = applicationBuilder().build()
  private val cc                      = application.injector.instanceOf[MessagesControllerComponents]
  private val bodyParsers             = application.injector.instanceOf[BodyParsers.Default]
  private val appConfig               = application.injector.instanceOf[FrontendAppConfig]
  private val orgView                 = application.injector.instanceOf[OrgHomeView]
  private val agentView               = application.injector.instanceOf[AgentHomeView]
  private val downloadInProgressView  = application.injector.instanceOf[AgentDownloadProgressView]
  private val downloadFailedView      = application.injector.instanceOf[AgentDownloadFailedView]
  private implicit val msgs: Messages = messages(application)

  private val userId = "test-user-id"

  private val clients = AllClients(
    2,
    List(
      ClientList("1234567890", Some("12345678"), "Acme Ltd", Some("REF-1")),
      ClientList("0987654321", None, "Beta Ltd", None)
    ),
    List("A", "B")
  )

  private val emptyClients = AllClients(0, Nil, Nil)

  /** HomeIdentifierAction with authentication bypassed: builds the request the real action would build. `status` is
    * None for an organisation, or the client list download status for an agent.
    */
  private class StubHomeIdentifier(status: Option[ClientListDownloadStatusTransformed])
      extends HomeIdentifierAction(
        mock[AuthConnector],
        mock[ClientListDownloadStatusService],
        appConfig,
        bodyParsers
      ) {
    override def invokeBlock[A](request: Request[A], block: IdentifierRequest[A] => Future[Result]): Future[Result] =
      status match {
        case None    => block(IdentifierRequest(request, userId, Some("1234567890"), None))
        case Some(s) =>
          block(
            IdentifierRequest(
              request.addAttr(ClientListDownloadStatusTransformed.RequestKey, s),
              userId,
              None,
              Some("ABC123")
            )
          )
      }
  }

  private def controllerFor(
    status: Option[ClientListDownloadStatusTransformed],
    repo: SessionRepository,
    service: AllClientsService
  ) =
    new IndexController(
      cc,
      new StubHomeIdentifier(status),
      repo,
      service,
      orgView,
      agentView,
      downloadInProgressView,
      downloadFailedView
    )

  private def mocks(existing: Option[UserAnswers] = None) = {
    val repo    = mock[SessionRepository]
    val service = mock[AllClientsService]
    when(repo.ensureSession(any[String](), any[SessionActor]()))
      .thenReturn(Future.successful(existing.getOrElse(UserAnswers(userId))))
    when(repo.setClients(userId, clients.clientList)).thenReturn(Future.successful(true))
    when(repo.setClients(userId, emptyClients.clientList)).thenReturn(Future.successful(true))
    (repo, service)
  }

  private val request = FakeRequest(GET, "/")

  "IndexController" - {

    "must redirect an unknown journey to home without a journey ID" in {
      val (repo, service) = mocks()
      when(repo.getJourney(userId, "missing")).thenReturn(Future.successful(None))
      val result          = controllerFor(None, repo, service).onPageLoad(Some("missing"))(request)
      redirectLocation(result).value mustEqual routes.IndexController.onPageLoad(None).url
      verifyNoInteractions(service)
    }

    "must accept an existing journey" in {
      val journeyId       = "tab-1"
      val journey         = JourneyAnswers(Json.obj(), Instant.now)
      val existing        = UserAnswers(id = userId, journeys = Map(journeyId -> journey))
      val (repo, service) = mocks(Some(existing))

      when(repo.getJourney(userId, journeyId)).thenReturn(Future.successful(Some(journey)))

      val journeyRequest = FakeRequest(GET, routes.IndexController.onPageLoad(Some(journeyId)).url)
      val result         = controllerFor(None, repo, service).onPageLoad(Some(journeyId))(journeyRequest)

      status(result) mustEqual OK
      contentAsString(result) mustEqual orgView(Some(journeyId))(journeyRequest, msgs).toString
      verify(repo).ensureSession(userId, OrganisationActor(Some("1234567890")))
      verifyNoInteractions(service)
    }

    "for an organisation" - {

      "when no session exists" - {

        "must create an empty session, not call the client service, and show the org home" in {
          val (repo, service) = mocks()

          val result = controllerFor(None, repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          contentAsString(result) mustEqual orgView(None)(request, msgs).toString
          verifyNoInteractions(service)

          verify(repo).ensureSession(userId, OrganisationActor(Some("1234567890")))
        }
      }

      "when a session already exists" - {

        "must not overwrite it, and show the org home" in {
          val (repo, service) = mocks(Some(UserAnswers(userId)))

          val result = controllerFor(None, repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          contentAsString(result) mustEqual orgView(None)(request, msgs).toString

          verifyNoInteractions(service)
        }
      }
    }

    "for an agent whose client list download has succeeded" - {

      "when no session exists" - {

        "must save all clients in the session and show the agent home with clients" in {
          val (repo, service) = mocks()
          when(service.getAllClients(any[HeaderCarrier]())).thenReturn(Future.successful(clients))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          contentAsString(result) mustEqual agentView(true)(request, msgs).toString

          verify(repo).ensureSession(userId, AgentActor(Some("ABC123")))
          verify(repo).setClients(userId, clients.clientList)
        }

        "must show the agent home without clients when the client list is empty" in {
          val (repo, service) = mocks()
          when(service.getAllClients(any[HeaderCarrier]())).thenReturn(Future.successful(emptyClients))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          contentAsString(result) mustEqual agentView(false)(request, msgs).toString
        }

        "must still load the page, without clients, when the clients cannot be retrieved" in {
          val (repo, service) = mocks()
          when(service.getAllClients(any[HeaderCarrier]()))
            .thenReturn(Future.failed(new RuntimeException("boom")))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          contentAsString(result) mustEqual agentView(false)(request, msgs).toString
          // A failed refresh must not write a client list.
          verify(repo, never()).setClients(userId, clients.clientList)
        }
      }

      "when a session already exists" - {

        "must call the client service, replace the stored clients, and show the agent home with clients" in {
          val oldClients      = AllClients(1, List(ClientList("1111111111", None, "Old Ltd", None)), List("O"))
          val existing        = UserAnswers(userId, clientLists = oldClients.clientList)
          val (repo, service) = mocks(Some(existing))
          when(service.getAllClients(any[HeaderCarrier]())).thenReturn(Future.successful(clients))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          contentAsString(result) mustEqual agentView(true)(request, msgs).toString
          verify(service).getAllClients(any[HeaderCarrier]())
          verify(repo).setClients(userId, clients.clientList)
        }

        "must store the clients when the session exists but has none stored" in {
          val (repo, service) = mocks(Some(UserAnswers(userId)))
          when(service.getAllClients(any[HeaderCarrier]())).thenReturn(Future.successful(clients))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          contentAsString(result) mustEqual agentView(true)(request, msgs).toString
          verify(repo).setClients(userId, clients.clientList)
        }

        "must replace stored clients with an empty list and show the agent home without clients" in {
          val existing        = UserAnswers(userId, clientLists = clients.clientList)
          val (repo, service) = mocks(Some(existing))
          when(service.getAllClients(any[HeaderCarrier]())).thenReturn(Future.successful(emptyClients))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          contentAsString(result) mustEqual agentView(false)(request, msgs).toString
          verify(repo).setClients(userId, emptyClients.clientList)
        }

        "must refresh clients without replacing the session document" in {
          val existing        =
            UserAnswers(userId, journeys = Map("tab-1" -> JourneyAnswers(Json.obj("answer" -> "value"), Instant.now)))
          val (repo, service) = mocks(Some(existing))
          when(service.getAllClients(any[HeaderCarrier]())).thenReturn(Future.successful(clients))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          verify(repo).setClients(userId, clients.clientList)

        }

        "must keep the previously stored clients and still load the page when the refresh fails" in {
          val existing        = UserAnswers(userId, clientLists = clients.clientList)
          val (repo, service) = mocks(Some(existing))
          when(service.getAllClients(any[HeaderCarrier]()))
            .thenReturn(Future.failed(new RuntimeException("boom")))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          contentAsString(result) mustEqual agentView(true)(request, msgs).toString
          verify(repo, never()).setClients(userId, clients.clientList)
        }

        "must show no clients when the refresh fails and none were stored" in {
          val (repo, service) = mocks(Some(UserAnswers(userId)))
          when(service.getAllClients(any[HeaderCarrier]()))
            .thenReturn(Future.failed(new RuntimeException("boom")))

          val result = controllerFor(Some(Succeeded), repo, service).onPageLoad(None)(request)

          status(result) mustEqual OK
          contentAsString(result) mustEqual agentView(false)(request, msgs).toString
          verify(repo, never()).setClients(userId, clients.clientList)
        }
      }
    }

    "for an agent whose client list download has not succeeded" - {

      "must show the in-progress page, and touch neither the session nor the client service, when in progress" in {
        val (repo, service) = mocks()

        val result = controllerFor(Some(InProgress), repo, service).onPageLoad(None)(request)

        status(result) mustEqual OK
        contentAsString(result) mustEqual downloadInProgressView()(request, msgs).toString
        verifyNoInteractions(repo)
        verifyNoInteractions(service)
      }

      "must show the in-progress page when the download must be initiated" in {
        val (repo, service) = mocks()

        val result = controllerFor(Some(InitiateDownload), repo, service).onPageLoad(None)(request)

        status(result) mustEqual OK
        contentAsString(result) mustEqual downloadInProgressView()(request, msgs).toString
        verifyNoInteractions(repo)
        verifyNoInteractions(service)
      }

      "must show the failed page when the download failed" in {
        val (repo, service) = mocks()

        val result = controllerFor(Some(Failed), repo, service).onPageLoad(None)(request)

        status(result) mustEqual OK
        contentAsString(result) mustEqual downloadFailedView()(request, msgs).toString
        verifyNoInteractions(repo)
        verifyNoInteractions(service)
      }
    }
  }
}
