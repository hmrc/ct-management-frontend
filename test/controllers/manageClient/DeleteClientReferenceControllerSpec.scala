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

package controllers.manageClient

import base.SpecBase
import controllers.actions.*
import models.UserAnswers
import models.agentValidation.HasClient
import models.manageClient.{ClientList, RemoveClientResponse}
import models.session.JourneyAnswers
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.DeleteClientReferencePage
import play.api.libs.json.{Json, Writes}
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.agentValidation.HasClientService
import services.manageClient.DeleteClientReferenceService
import services.session.SessionManagementService
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import views.html.manageClient.DeleteClientReferenceView
import org.jsoup.Jsoup

import scala.concurrent.{ExecutionContext, Future}

class DeleteClientReferenceControllerSpec extends SpecBase with MockitoSugar with BeforeAndAfterEach {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val application = applicationBuilder().build()

  private val cc   =
    application.injector.instanceOf[MessagesControllerComponents]
  private val view =
    application.injector.instanceOf[DeleteClientReferenceView]

  private val formProvider =
    application.injector.instanceOf[forms.DeleteClientReferenceFormProvider]

  private val journeyId      = "tab-1"
  private val otherJourneyId = "tab-2"
  private val userId         = "test-user-id"
  private val utr            = "1111444444"
  private val agentReference = "ABC123"

  private val client = ClientList(
    utr = utr,
    companyRegNo = Some("12345678"),
    companyName = "Test Company Ltd",
    agentOwnRef = Some("REF-001")
  )

  private val otherClient = ClientList(
    utr = "2222444444",
    companyRegNo = None,
    companyName = "Other Company Ltd",
    agentOwnRef = Some("REF-002")
  )

  private val journey = JourneyAnswers(
    answers = Json.obj(
      "AgentSelectedClient" -> Json.toJson(client)
    )
  )

  private val otherJourney = JourneyAnswers(
    answers = Json.obj(
      "AgentSelectedClient" -> Json.toJson(otherClient)
    )
  )

  private val answersWithClient = UserAnswers(
    id = userId,
    journeys = Map(
      journeyId      -> journey,
      otherJourneyId -> otherJourney
    )
  )

  private val noUtr = UserAnswers(userId)

  private val deletedJourney =
    journey.set(DeleteClientReferencePage, client).get

  private val deleteService =
    mock[DeleteClientReferenceService]

  private val sessionService =
    mock[SessionManagementService]

  private val hasClientService =
    mock[HasClientService]

  private val clientFound: Future[HasClient] =
    Future.successful(HasClient(status = true))

  private val clientNotFound: Future[HasClient] =
    Future.successful(HasClient(status = false))

  private val unauthorisedUrl =
    controllers.routes.UnauthorisedController.onPageLoad().url

  private val journeyRecoveryUrl =
    controllers.routes.JourneyRecoveryController.onPageLoad().url

  private val getUrl =
    routes.DeleteClientReferenceController
      .onPageLoad(Some(journeyId))
      .url

  private val postUrl =
    routes.DeleteClientReferenceController
      .onSubmit(Some(journeyId))
      .url

  override def beforeEach(): Unit = {
    super.beforeEach()

    reset(
      deleteService,
      sessionService,
      hasClientService
    )
  }

  private def controllerFor(
    isAgent: Boolean = true,
    answers: Option[UserAnswers] = Some(answersWithClient),
    hasClient: Future[HasClient] = clientFound
  ): DeleteClientReferenceController = {

    when(sessionService.get(any[String]()))
      .thenReturn(Future.successful(answers))

    when(hasClientService.getHasClient(any())(any()))
      .thenReturn(hasClient)

    new DeleteClientReferenceController(
      cc.messagesApi,
      cc,
      new CTActions(
        new StubIdentifierAction(
          irAgentReference = if (isAgent) Some(agentReference) else None
        ),
        new DataRetrievalActionImpl(sessionService),
        new DataRequiredActionImpl(),
        new AgentClientOrgAuthorisationGuard(hasClientService)
      ),
      formProvider,
      deleteService,
      sessionService,
      view
    )
  }

  private def stubSuccessfulDeletion(): Unit = {

    when(
      deleteService.deleteClient(
        eqTo(utr),
        eqTo(agentReference)
      )(any[HeaderCarrier]())
    ).thenReturn(
      Future.successful(
        Right(RemoveClientResponse(true))
      )
    )

    when(
      sessionService.setJourneyAnswer[ClientList](
        eqTo(userId),
        eqTo(journeyId),
        eqTo(DeleteClientReferencePage),
        eqTo(client)
      )(any[Writes[ClientList]]())
    ).thenReturn(
      Future.successful(Some(deletedJourney))
    )
  }

  private def verifyNoJourneyUpdates(): Unit =
    verify(sessionService, never())
      .setJourneyAnswer[ClientList](
        any[String](),
        any[String](),
        any(),
        any[ClientList]()
      )(any[Writes[ClientList]]())

  "DeleteClientReferenceController" - {

    "onPageLoad" - {

      "must return OK and display the selected client" in {

        val request = FakeRequest(GET, getUrl)

        val result = controllerFor()
          .onPageLoad(Some(journeyId))(request)

        status(result) mustEqual OK

        val document = Jsoup.parse(contentAsString(result))

        document.select("h1").text() must include(
          client.companyName
        )

        document.select("form").attr("action") mustEqual postUrl

        document.select("input[type=radio]").size() mustEqual 2

        document.select("input[value=true]").size() mustEqual 1

        document.select("input[value=false]").size() mustEqual 1

        verifyNoInteractions(deleteService)

        verifyNoJourneyUpdates()
      }

      "must display the client belonging to the current journey" in {

        val url =
          routes.DeleteClientReferenceController
            .onPageLoad(Some(otherJourneyId))
            .url

        val request = FakeRequest(GET, url)

        val result = controllerFor()
          .onPageLoad(Some(otherJourneyId))(request)

        status(result) mustEqual OK

        contentAsString(result) must include(
          otherClient.companyName
        )

        contentAsString(result) must not include (
          client.companyName
        )

        verifyNoInteractions(deleteService)
      }

      "must redirect to journey recovery when the journey parameter is missing" in {

        val request = FakeRequest(GET, getUrl)

        val result = controllerFor()
          .onPageLoad(None)(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          journeyRecoveryUrl
      }
    }

    "onSubmit" - {

      "must return Bad Request and display validation errors when no option is selected" in {

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "")

        val result = controllerFor()
          .onSubmit(Some(journeyId))(request)

        status(result) mustEqual BAD_REQUEST

        val document = Jsoup.parse(contentAsString(result))

        document.select("h1").text() must include(
          client.companyName
        )

        document.select(".govuk-error-summary").size() mustEqual 1

        document.select(".govuk-error-message").size() mustEqual 1

        document.select("form").attr("action") mustEqual postUrl

        document.select("input[type=radio]").size() mustEqual 2

        verifyNoInteractions(deleteService)

        verifyNoJourneyUpdates()
      }

      "must return Bad Request when an invalid option is selected" in {

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "invalid")

        val result = controllerFor()
          .onSubmit(Some(journeyId))(request)

        status(result) mustEqual BAD_REQUEST

        verifyNoInteractions(deleteService)

        verifyNoJourneyUpdates()
      }

      "must redirect to ViewClient when No is selected" in {

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "false")

        val result = controllerFor()
          .onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.ViewClientController
            .onPageLoad(Some(journeyId))
            .url

        verifyNoInteractions(deleteService)

        verifyNoJourneyUpdates()
      }

      "must redirect to confirmation after successful deletion" in {

        val controller = controllerFor()

        stubSuccessfulDeletion()

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          controller.onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.ClientReferenceDeleteConfirmationController
            .onPageLoad(Some(journeyId))
            .url

        verify(deleteService).deleteClient(
          eqTo(utr),
          eqTo(agentReference)
        )(any[HeaderCarrier]())

        verify(sessionService)
          .setJourneyAnswer[ClientList](
            eqTo(userId),
            eqTo(journeyId),
            eqTo(DeleteClientReferencePage),
            eqTo(client)
          )(any[Writes[ClientList]]())
      }

      "must not update another journey after successful deletion" in {

        val controller = controllerFor()

        stubSuccessfulDeletion()

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          controller.onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.ClientReferenceDeleteConfirmationController
            .onPageLoad(Some(journeyId))
            .url

        verify(sessionService, never())
          .setJourneyAnswer[ClientList](
            eqTo(userId),
            eqTo(otherJourneyId),
            any(),
            any[ClientList]()
          )(any[Writes[ClientList]]())
      }

      "must delete the client reference belonging to the second journey" in {

        val controller = controllerFor()

        val otherDeletedJourney =
          otherJourney
            .set(DeleteClientReferencePage, otherClient)
            .get

        when(
          deleteService.deleteClient(
            eqTo(otherClient.utr),
            eqTo(agentReference)
          )(any[HeaderCarrier]())
        ).thenReturn(
          Future.successful(
            Right(RemoveClientResponse(true))
          )
        )

        when(
          sessionService.setJourneyAnswer[ClientList](
            eqTo(userId),
            eqTo(otherJourneyId),
            eqTo(DeleteClientReferencePage),
            eqTo(otherClient)
          )(any[Writes[ClientList]]())
        ).thenReturn(
          Future.successful(Some(otherDeletedJourney))
        )

        val url =
          routes.DeleteClientReferenceController
            .onSubmit(Some(otherJourneyId))
            .url

        val request =
          FakeRequest(POST, url)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          controller.onSubmit(Some(otherJourneyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.ClientReferenceDeleteConfirmationController
            .onPageLoad(Some(otherJourneyId))
            .url

        verify(deleteService).deleteClient(
          eqTo(otherClient.utr),
          eqTo(agentReference)
        )(any[HeaderCarrier]())

        verify(deleteService, never()).deleteClient(
          eqTo(utr),
          any[String]()
        )(any[HeaderCarrier]())

        verify(sessionService)
          .setJourneyAnswer[ClientList](
            eqTo(userId),
            eqTo(otherJourneyId),
            eqTo(DeleteClientReferencePage),
            eqTo(otherClient)
          )(any[Writes[ClientList]]())

        verify(sessionService, never())
          .setJourneyAnswer[ClientList](
            eqTo(userId),
            eqTo(journeyId),
            any(),
            any[ClientList]()
          )(any[Writes[ClientList]]())
      }

      "must redirect to journey recovery when deleteStatus is false" in {

        val controller = controllerFor()

        when(
          deleteService.deleteClient(
            eqTo(utr),
            eqTo(agentReference)
          )(any[HeaderCarrier]())
        ).thenReturn(
          Future.successful(
            Right(RemoveClientResponse(false))
          )
        )

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          controller.onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          journeyRecoveryUrl

        verifyNoJourneyUpdates()
      }

      "must redirect to journey recovery for an upstream error" in {

        val controller = controllerFor()

        when(
          deleteService.deleteClient(
            eqTo(utr),
            eqTo(agentReference)
          )(any[HeaderCarrier]())
        ).thenReturn(
          Future.successful(
            Left(
              UpstreamErrorResponse("Backend error", 500)
            )
          )
        )

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          controller.onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          journeyRecoveryUrl

        verifyNoJourneyUpdates()
      }

      "must redirect to journey recovery when the service fails" in {

        val controller = controllerFor()

        when(
          deleteService.deleteClient(
            eqTo(utr),
            eqTo(agentReference)
          )(any[HeaderCarrier]())
        ).thenReturn(
          Future.failed(
            new RuntimeException("Connection failed")
          )
        )

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          controller.onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          journeyRecoveryUrl

        verifyNoJourneyUpdates()
      }

      "must redirect to journey recovery when deletion evidence cannot be saved" in {

        val controller = controllerFor()

        stubSuccessfulDeletion()

        when(
          sessionService.setJourneyAnswer[ClientList](
            eqTo(userId),
            eqTo(journeyId),
            eqTo(DeleteClientReferencePage),
            eqTo(client)
          )(any[Writes[ClientList]]())
        ).thenReturn(
          Future.successful(None)
        )

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          controller.onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          journeyRecoveryUrl
      }

      "must redirect to journey recovery when saving deletion evidence fails with an exception" in {

        val controller = controllerFor()

        stubSuccessfulDeletion()

        when(
          sessionService.setJourneyAnswer[ClientList](
            eqTo(userId),
            eqTo(journeyId),
            eqTo(DeleteClientReferencePage),
            eqTo(client)
          )(any[Writes[ClientList]]())
        ).thenReturn(
          Future.failed(
            new RuntimeException("Session update failed")
          )
        )

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          controller.onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          journeyRecoveryUrl
      }

      "must redirect to journey recovery when the journey parameter is missing" in {

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result = controllerFor()
          .onSubmit(None)(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          journeyRecoveryUrl

        verifyNoInteractions(deleteService)

        verifyNoJourneyUpdates()
      }
    }

    "client authorisation guard" - {

      "must redirect to unauthorised when the agent has no client relationship" in {

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result = controllerFor(
          hasClient = clientNotFound
        ).onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          unauthorisedUrl

        verifyNoInteractions(deleteService)

        verifyNoJourneyUpdates()
      }

      "must redirect to unauthorised when there is no selected client in the journey" in {

        val request = FakeRequest(GET, getUrl)

        val result = controllerFor(
          answers = Some(noUtr)
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          unauthorisedUrl

        verifyNoInteractions(deleteService)
      }

      "must redirect to journey recovery when the has-client call fails" in {

        val request =
          FakeRequest(POST, postUrl)
            .withFormUrlEncodedBody("value" -> "true")

        val result = controllerFor(
          hasClient = Future.failed(
            new RuntimeException("upstream")
          )
        ).onSubmit(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          journeyRecoveryUrl

        verifyNoInteractions(deleteService)

        verifyNoJourneyUpdates()
      }

      "must redirect to unauthorised when the journey ID is missing from the request" in {

        val result = controllerFor()
          .onPageLoad(None)(FakeRequest())

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          unauthorisedUrl

        verifyNoInteractions(deleteService)
      }

      "must redirect to unauthorised when the user is not an agent" in {

        val request = FakeRequest(GET, getUrl)

        val result = controllerFor(
          isAgent = false
        ).onPageLoad(Some(journeyId))(request)

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          unauthorisedUrl

        verifyNoInteractions(deleteService)
      }
    }
  }
}
