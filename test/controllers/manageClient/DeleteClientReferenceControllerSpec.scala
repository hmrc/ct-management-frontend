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
import forms.DeleteClientReferenceFormProvider
import models.UserAnswers
import models.session.JourneyAnswers
import models.agentValidation.HasClient
import models.manageClient.{ClientList, DeleteClientReference, RemoveClientResponse}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.manageClient.DeleteClientReferencePage
import play.api.i18n.MessagesApi
import play.api.libs.json.{Json, Writes}
import play.api.mvc.MessagesControllerComponents
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.agentValidation.HasClientService
import services.manageClient.DeleteClientReferenceService
import services.session.SessionManagementService
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import views.html.manageClient.DeleteClientReferenceView

import scala.concurrent.{ExecutionContext, Future}

class DeleteClientReferenceControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val userId    = "test-user-id"
  private val journeyId = "tab-1"

  private val client = ClientList(
    utr = "1111444444",
    companyRegNo = Some("12345678"),
    companyName = "Test Company Ltd",
    agentOwnRef = Some("REF-1")
  )

  private val journey = JourneyAnswers(
    answers = Json.obj(
      "AgentSelectedClient" -> Json.toJson(client)
    )
  )

  private val userAnswers = UserAnswers(
    id = userId,
    journeys = Map(journeyId -> journey)
  )

  private val onPageLoadUrl =
    routes.DeleteClientReferenceController
      .onPageLoad(Some(journeyId))
      .url

  private val onSubmitUrl =
    routes.DeleteClientReferenceController
      .onSubmit(Some(journeyId))
      .url

  private val recoveryUrl =
    controllers.routes.JourneyRecoveryController.onPageLoad().url

  private val unauthorisedUrl =
    controllers.routes.UnauthorisedController.onPageLoad().url

  private val confirmationUrl =
    routes.ClientReferenceDeleteConfirmationController
      .onPageLoad(Some(journeyId))
      .url

  private val manageReferenceUrl =
    routes.ManageClientReferenceController
      .onPageLoad(Some(journeyId))
      .url

  private class Fixture(
    answers: UserAnswers = userAnswers,
    isAgent: Boolean = true
  ) {

    val sessionService   = mock[SessionManagementService]
    val deleteService    = mock[DeleteClientReferenceService]
    val hasClientService = mock[HasClientService]

    val application = applicationBuilder().build()

    val messagesApi =
      application.injector.instanceOf[MessagesApi]

    val controllerComponents =
      application.injector.instanceOf[MessagesControllerComponents]

    val view =
      application.injector.instanceOf[DeleteClientReferenceView]

    val formProvider = new DeleteClientReferenceFormProvider()

    when(sessionService.get(any[String]()))
      .thenReturn(Future.successful(Some(answers)))

    when(hasClientService.getHasClient(any[Option[Long]]())(any[HeaderCarrier]()))
      .thenReturn(Future.successful(HasClient(status = true)))

    val ctActions = new CTActions(
      new StubIdentifierAction(
        irAgentReference = if (isAgent) Some("ABC123") else None
      ),
      new DataRetrievalActionImpl(sessionService),
      new DataRequiredActionImpl(),
      new AgentClientOrgAuthorisationGuard(hasClientService)
    )

    val controller = new DeleteClientReferenceController(
      messagesApi,
      controllerComponents,
      ctActions,
      formProvider,
      deleteService,
      sessionService,
      view
    )

    def stubDeleteResponse(
      response: Either[UpstreamErrorResponse, RemoveClientResponse]
    ): Unit =
      when(deleteService.deleteClient(any[String]())(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response))

    def stubSaveResponse(response: Option[JourneyAnswers]): Unit =
      when(
        sessionService.setJourneyAnswer[ClientList](
          any[String](),
          any[String](),
          any(),
          any[ClientList]()
        )(any[Writes[ClientList]]())
      ).thenReturn(Future.successful(response))

    def verifyDeletion(): Unit =
      verify(deleteService).deleteClient(eqTo(client.utr))(any[HeaderCarrier]())

    def verifySavedDeletion(): Unit =
      verify(sessionService).setJourneyAnswer[ClientList](
        eqTo(userId),
        eqTo(journeyId),
        eqTo(DeleteClientReferencePage),
        eqTo(client)
      )(any[Writes[ClientList]]())

    def verifyNoDeletionSaved(): Unit =
      verify(sessionService, never()).setJourneyAnswer[ClientList](
        any[String](),
        any[String](),
        any(),
        any[ClientList]()
      )(any[Writes[ClientList]]())

    def submitYes() =
      controller.onSubmit(Some(journeyId))(
        FakeRequest(POST, onSubmitUrl)
          .withFormUrlEncodedBody(
            "value" -> DeleteClientReference.Yes.toString
          )
      )
  }

  "DeleteClientReferenceController" - {

    "onPageLoad" - {

      "must return OK and display the selected company name" in new Fixture {

        running(application) {

          val request = FakeRequest(GET, onPageLoadUrl)
          val result  = controller.onPageLoad(Some(journeyId))(request)

          status(result) mustEqual OK
          contentAsString(result) must include(client.companyName)

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must redirect to journey recovery when no selected client is found" in new Fixture {

        running(application) {

          val request = FakeRequest(GET, onPageLoadUrl)
          val result  = controller.onPageLoad(Some("unknown-journey"))(request)

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must redirect to journey recovery when journeyId is None" in new Fixture {

        running(application) {

          val request = FakeRequest(GET, onPageLoadUrl)
          val result  = controller.onPageLoad(None)(request)

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must redirect to unauthorised when the agent does not have the client" in new Fixture {

        when(hasClientService.getHasClient(any[Option[Long]]())(any[HeaderCarrier]()))
          .thenReturn(Future.successful(HasClient(status = false)))

        running(application) {

          val request = FakeRequest(GET, onPageLoadUrl)
          val result  = controller.onPageLoad(Some(journeyId))(request)

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual unauthorisedUrl

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }
    }

    "onSubmit" - {

      "must delete the client reference and redirect to the confirmation page when Yes is selected" in new Fixture {

        stubDeleteResponse(Right(RemoveClientResponse(true)))
        stubSaveResponse(Some(journey))

        running(application) {

          val result = submitYes()

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual confirmationUrl

          verifyDeletion()
          verifySavedDeletion()
        }
      }

      "must redirect to manage client reference when No is selected" in new Fixture {

        running(application) {

          val request = FakeRequest(POST, onSubmitUrl)
            .withFormUrlEncodedBody(
              "value" -> DeleteClientReference.No.toString
            )

          val result = controller.onSubmit(Some(journeyId))(request)

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual manageReferenceUrl

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must return BadRequest when no answer is submitted" in new Fixture {

        running(application) {

          val request = FakeRequest(POST, onSubmitUrl)
            .withFormUrlEncodedBody("value" -> "")

          val result = controller.onSubmit(Some(journeyId))(request)

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) must include(client.companyName)

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must return BadRequest when an invalid answer is submitted" in new Fixture {

        running(application) {

          val request = FakeRequest(POST, onSubmitUrl)
            .withFormUrlEncodedBody("value" -> "invalid")

          val result = controller.onSubmit(Some(journeyId))(request)

          status(result) mustEqual BAD_REQUEST

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must redirect to journey recovery when deletion is unsuccessful" in new Fixture {

        stubDeleteResponse(Right(RemoveClientResponse(false)))

        running(application) {

          val result = submitYes()

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyDeletion()
          verifyNoDeletionSaved()
        }
      }

      "must redirect to journey recovery when the service returns an upstream error" in new Fixture {

        stubDeleteResponse(
          Left(UpstreamErrorResponse("Backend error", INTERNAL_SERVER_ERROR))
        )

        running(application) {

          val result = submitYes()

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyDeletion()
          verifyNoDeletionSaved()
        }
      }

      "must redirect to journey recovery when the service fails" in new Fixture {

        when(deleteService.deleteClient(any[String]())(any[HeaderCarrier]()))
          .thenReturn(Future.failed(new RuntimeException("error")))

        running(application) {

          val result = submitYes()

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyDeletion()
          verifyNoDeletionSaved()
        }
      }

      "must redirect to journey recovery when saving the deletion result returns None" in new Fixture {

        stubDeleteResponse(Right(RemoveClientResponse(true)))
        stubSaveResponse(None)

        running(application) {

          val result = submitYes()

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyDeletion()
          verifySavedDeletion()
        }
      }

      "must redirect to journey recovery when saving the deletion result fails" in new Fixture {

        stubDeleteResponse(Right(RemoveClientResponse(true)))

        when(
          sessionService.setJourneyAnswer[ClientList](
            any[String](),
            any[String](),
            any(),
            any[ClientList]()
          )(any[Writes[ClientList]]())
        ).thenReturn(Future.failed(new RuntimeException("error")))

        running(application) {

          val result = submitYes()

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyDeletion()
          verifySavedDeletion()
        }
      }

      "must redirect to journey recovery when no selected client is found" in new Fixture {

        running(application) {

          val request = FakeRequest(POST, onSubmitUrl)
            .withFormUrlEncodedBody(
              "value" -> DeleteClientReference.Yes.toString
            )

          val result = controller.onSubmit(Some("unknown-journey"))(request)

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must redirect to journey recovery when journeyId is None" in new Fixture {

        running(application) {

          val request = FakeRequest(POST, onSubmitUrl)
            .withFormUrlEncodedBody(
              "value" -> DeleteClientReference.Yes.toString
            )

          val result = controller.onSubmit(None)(request)

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryUrl

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must redirect to unauthorised when the request is not from an agent" in new Fixture(
        isAgent = false
      ) {

        running(application) {

          val result = submitYes()

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual unauthorisedUrl

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }

      "must redirect to unauthorised when the agent does not have the client" in new Fixture {

        when(hasClientService.getHasClient(any[Option[Long]]())(any[HeaderCarrier]()))
          .thenReturn(Future.successful(HasClient(status = false)))

        running(application) {

          val result = submitYes()

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual unauthorisedUrl

          verifyNoInteractions(deleteService)
          verifyNoDeletionSaved()
        }
      }
    }
  }
}
