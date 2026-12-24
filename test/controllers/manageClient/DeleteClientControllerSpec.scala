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
import forms.DeleteClientFormProvider
import models.UserAnswers
import models.manageClient.{ClientList, DeleteClientStatus, RemoveClient}
import models.requests.DataRequest
import models.session.JourneyAnswers
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import play.api.Application
import play.api.data.Form
import play.api.i18n.Messages
import play.api.inject.bind
import play.api.libs.json.{Json, Writes}
import play.api.mvc.{AnyContent, Call}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.manageClient.DeleteClientService
import services.session.SessionManagementService
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import views.html.manageClient.DeleteClientView

import java.time.Instant
import scala.concurrent.Future

class DeleteClientControllerSpec extends SpecBase with MockitoSugar {

  private trait Fixture {
    val mockService: DeleteClientService             = mock[DeleteClientService]
    val mockRepository: SessionRepository            = mock[SessionRepository]
    val mockSessionService: SessionManagementService = mock[SessionManagementService]

    val application: Application = applicationBuilderWithAuthGuard(true)
      .overrides(bind[DeleteClientService].toInstance(mockService))
      .overrides(bind[SessionRepository].toInstance(mockRepository))
      .build()

    val formProvider = new DeleteClientFormProvider()

    implicit val msgs: Messages = messages(application)

    val utr = "12345678"

    val testClientName = "Rubix Solutions"

    private val client = ClientList(utr, None, testClientName, None)

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    val journeyId = "123"

    private val journeys: Map[String, JourneyAnswers] = Map(
      journeyId -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(client)), now)
    )

    val userAnswers: UserAnswers = UserAnswers(
      id = "id",
      journeys = journeys
    )

    lazy val postAction: Call = controllers.manageClient.routes.DeleteClientController.onSubmit(Some(journeyId))

    val onPageLoad: String                 = controllers.manageClient.routes.DeleteClientController.onPageLoad(Some(journeyId)).url
    val onPageLoadWithoutJourneyId: String = controllers.manageClient.routes.DeleteClientController.onPageLoad(None).url
    val onSubmit: String                   = controllers.manageClient.routes.DeleteClientController.onSubmit(Some(journeyId)).url
    val onSubmitWithoutJourneyId: String   = controllers.manageClient.routes.DeleteClientController.onSubmit(None).url

    val form: Form[RemoveClient] = formProvider(testClientName)

    val deleteClientStatus: DeleteClientStatus = DeleteClientStatus(
      changeStatus = true
    )

    val fakeDataRequest: DataRequest[AnyContent] =
      DataRequest(
        request = FakeRequest(),
        userId = "user-id",
        userAnswers = userAnswers,
        utr = Some("1234567890"),
        irAgentReference = Some("IR-AGENT-REF")
      )

  }

  "DeleteClientController" - {
    "onPageLoad" - {
      "must return OK and the correct view when journeyId and JourneyAnswers can be retrieved from request" in new Fixture {

        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Right(deleteClientStatus)))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoad)
          val result  = route(application, request).value

          val view = application.injector.instanceOf[DeleteClientView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual view(form, postAction, testClientName, journeyId)(
            request,
            messages(application)
          ).toString

          verifyNoInteractions(mockService)

        }

      }
      "must redirect to Journey Recovery when there is no journeyId" in new Fixture {
        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Right(deleteClientStatus)))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoadWithoutJourneyId)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url

          verifyNoInteractions(mockService)

        }

      }
      "must redirect to Journey Recovery when no JourneyAnswers" in new Fixture {
        val emptyUserAnswers: UserAnswers = UserAnswers("id")

        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Right(deleteClientStatus)))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(emptyUserAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoad)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url

          verifyNoInteractions(mockService)

        }
      }
    }
    "onSubmit" - {
      "must redirect to Journey Recovery when there is no journeyId on submitting" in new Fixture {
        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Right(deleteClientStatus)))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(POST, onSubmitWithoutJourneyId)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url

          verifyNoInteractions(mockService)

        }

      }
      "must redirect to Journey Recovery when no JourneyAnswers on submitting" in new Fixture {
        val emptyUserAnswers: UserAnswers = UserAnswers("id")

        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Right(deleteClientStatus)))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(emptyUserAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(POST, onSubmit)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url

          verifyNoInteractions(mockService)

        }
      }
      "must return BAD_REQUEST and show errors when nothing is selected" in new Fixture {
        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Right(deleteClientStatus)))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "")
          val result  = route(application, request).value

          status(result) mustEqual BAD_REQUEST

          verifyNoInteractions(mockService)

        }

      }
      "must redirect to Unauthorised when the service returns FORBIDDEN when user selects YES " in new Fixture {
        val upstreamErrorResponse: UpstreamErrorResponse = UpstreamErrorResponse("Forbidden", FORBIDDEN)

        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Left(upstreamErrorResponse)))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "true")
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url

          verify(mockService, times(1)).deleteClient(any())(any[HeaderCarrier])
          verifyNoMoreInteractions(mockService)

        }
      }
      "must redirect to ClientConfirmationController when the service returns Right(DeleteClient(true) when user selects YES" in new Fixture {
        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Right(deleteClientStatus)))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "true")
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.manageClient.routes.ClientDeleteConfirmationController
            .onPageLoad(Some(journeyId))
            .url
          verify(mockService, times(1)).deleteClient(any())(any[HeaderCarrier])
          verifyNoMoreInteractions(mockService)
        }
      }
      "must redirect to System Error when the service returns UpstreamError when the user selects Yes" in new Fixture {
        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(Left(UpstreamErrorResponse("500", INTERNAL_SERVER_ERROR))))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "true")
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url

          verify(mockService, times(1)).deleteClient(any())(any[HeaderCarrier])
          verifyNoMoreInteractions(mockService)

        }
      }
      "must redirect to System Error when the service returns Exception when the user selects Yes" in new Fixture {
        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.failed(new RuntimeException("Boom")))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "true")
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url

          verify(mockService, times(1)).deleteClient(any())(any[HeaderCarrier])
          verifyNoMoreInteractions(mockService)

        }
      }
      "must redirect AllClients controller when the user selects No " in new Fixture {

        when(mockService.deleteClient(any())(any[HeaderCarrier]))
          .thenReturn(Future.failed(new RuntimeException("Boom")))

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .overrides(bind[DeleteClientService].toInstance(mockService))
          .build()

        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "false")
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.manageClient.routes.ClientListController
            .onPageLoad(Some(1), Some(journeyId), None, None)
            .url

          verifyNoInteractions(mockService)

        }
      }
    }
  }
}
