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
import forms.AddOrChangeClientReferenceFormProvider
import models.UserAnswers
import models.manageClient.ClientList
import models.requests.DataRequest
import models.session.JourneyAnswers
import org.jsoup.Jsoup
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.Application
import play.api.i18n.Messages
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.data.Form
import play.api.mvc.{AnyContent, Call}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.session.SessionManagementService
import views.html.manageClient.AddOrChangeClientReferenceView

import java.time.Instant
import scala.concurrent.Future

class AddOrChangeClientReferenceControllerSpec extends SpecBase with MockitoSugar {

  private trait Fixture {
    val mockRepository: SessionRepository            = mock[SessionRepository]
    val mockSessionService: SessionManagementService = mock[SessionManagementService]

    val application: Application = applicationBuilderWithAuthGuard(true)
      .overrides(bind[SessionRepository].toInstance(mockRepository))
      .build()

    val formProvider            = new AddOrChangeClientReferenceFormProvider()
    implicit val msgs: Messages = messages(application)
    val utr                     = "12345678"
    val testClientName          = "Rubix Solutions"
    private val client          = ClientList(utr, None, testClientName, None)
    private val now             = Instant.parse("2026-01-01T00:00:00Z")
    val journeyId               = "123"

    private val journeys: Map[String, JourneyAnswers] = Map(
      journeyId -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson(client)), now)
    )

    val updatedJourneysAnswers: JourneyAnswers =
      JourneyAnswers(
        Json.obj("AgentSelectedClient" -> Json.toJson(client), "addOrChangeClientReference" -> Json.toJson("123456")),
        now
      )

    private val journeysNoClient: Map[String, JourneyAnswers] = Map(
      journeyId -> JourneyAnswers(Json.obj("AgentSelectedClient" -> Json.toJson("")), now)
    )

    val userAnswersNoClient: UserAnswers = UserAnswers(
      id = "id",
      journeys = journeysNoClient
    )

    val userAnswers: UserAnswers = UserAnswers(
      id = "id",
      journeys = journeys
    )

    lazy val postAction: Call =
      controllers.manageClient.routes.AddOrChangeClientReferenceController.onSubmit(Some(journeyId))

    val onPageLoad: String                 =
      controllers.manageClient.routes.AddOrChangeClientReferenceController.onPageLoad(Some(journeyId)).url
    val onPageLoadWithoutJourneyId: String =
      controllers.manageClient.routes.AddOrChangeClientReferenceController.onPageLoad(None).url
    val onSubmit: String                   =
      controllers.manageClient.routes.AddOrChangeClientReferenceController.onSubmit(Some(journeyId)).url
    val onSubmitWithoutJourneyId: String   =
      controllers.manageClient.routes.AddOrChangeClientReferenceController.onSubmit(None).url

    val form: Form[String] = formProvider(utr)

    val fakeDataRequest: DataRequest[AnyContent] =
      DataRequest(
        request = FakeRequest(),
        userId = "user-id",
        userAnswers = userAnswers,
        utr = Some("1234567890"),
        irAgentReference = Some("IR-AGENT-REF")
      )

  }

  "AddOrChangeClientReferenceController" - {

    "onPageLoad" - {
      "must return OK and the correct view for a GET when user is an agent" in new Fixture {
        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoad)
          val result  = route(application, request).value
          val page    = contentAsString(result)
          val view    = application.injector.instanceOf[AddOrChangeClientReferenceView]

          contentAsString(result) mustEqual view(form, journeyId)(
            request,
            messages(application)
          ).toString

          status(result) mustEqual OK
          page must include("What is your client reference?")
          page must include(
            "It must be 20 characters or less and cannot be the same as the client’s Unique Taxpayer Reference (UTR)."
          )

        }
      }

      "must redirect to unauthorised when there is no journey Id" in new Fixture {

        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswers))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoadWithoutJourneyId)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url

        }

      }

      "must redirect to Journey recovery when the UTR is not associated with the client" in new Fixture {
        override val application: Application = applicationBuilderWithAuthGuard(true, None)
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoad)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

        }
      }

      "must redirect to unauthorised when there is no selected client in the journey" in new Fixture {
        override val application: Application = applicationBuilderWithAuthGuard(true, Some(userAnswersNoClient))
          .build()

        running(application) {

          val request = FakeRequest(GET, onPageLoad)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url

        }
      }
    }

    "onSubmit" - {
      "must redirect to the confirm page when valid data is submitted" in new Fixture {
        when(
          mockSessionService.setJourneyAnswer(
            any(),
            any(),
            any(),
            any()
          )(any())
        ).thenReturn(Future.successful(Some(updatedJourneysAnswers)))

        override val application: Application =
          applicationBuilderWithAuthGuard(
            true,
            Some(userAnswers),
            mockSessionService
          ).build()
        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "123456")
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual controllers.manageClient.routes.ConfirmClientReferenceController
            .onPageLoad(Some(journeyId))
            .url
        }
      }

      "must return a Bad Request and errors when invalid data is submitted" in new Fixture {
        when(
          mockSessionService.setJourneyAnswer(
            any(),
            any(),
            any(),
            any()
          )(any())
        ).thenReturn(Future.successful(Some(updatedJourneysAnswers)))

        override val application: Application =
          applicationBuilderWithAuthGuard(
            true,
            Some(userAnswers),
            mockSessionService
          ).build()
        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "")
          val result  = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          val document = Jsoup.parse(contentAsString(result))

          document.select(".govuk-error-summary").size() mustEqual 1
          document.select(".govuk-error-message").size() mustEqual 1
        }
      }

      "must return a Bad Request and an error when the reference matches the UTR" in new Fixture {
        when(
          mockSessionService.setJourneyAnswer(
            any(),
            any(),
            any(),
            any()
          )(any())
        ).thenReturn(Future.successful(Some(updatedJourneysAnswers)))

        override val application: Application =
          applicationBuilderWithAuthGuard(
            true,
            Some(userAnswers),
            mockSessionService
          ).build()
        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> utr)
          val result  = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          val document = Jsoup.parse(contentAsString(result))

          document.select(".govuk-error-summary").size() mustEqual 1
          document.select(".govuk-error-message").size() mustEqual 1
        }
      }

      "must redirect to journey recovery when user answers not updated" in new Fixture {
        when(
          mockSessionService.setJourneyAnswer(
            any(),
            any(),
            any(),
            any()
          )(any())
        ).thenReturn(Future.successful(None))

        override val application: Application =
          applicationBuilderWithAuthGuard(
            true,
            Some(userAnswers),
            mockSessionService
          ).build()
        running(application) {

          val request = FakeRequest(POST, onSubmit).withFormUrlEncodedBody("value" -> "123456")
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

        }
      }
    }
  }
}
