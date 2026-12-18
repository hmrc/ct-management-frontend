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

package base

import controllers.actions.*
import models.UserAnswers
import models.agentValidation.HasClient
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatest.{OptionValues, TryValues}
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.Application
import play.api.i18n.{Messages, MessagesApi}
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.FakeRequest
import services.agentValidation.HasClientService
import services.session.SessionManagementService
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

trait SpecBase
    extends AnyFreeSpec
    with Matchers
    with TryValues
    with OptionValues
    with ScalaFutures
    with IntegrationPatience {

  val userAnswersId: String = "id"

  val mockSessionService: SessionManagementService = mock[SessionManagementService]

  def emptyUserAnswers: UserAnswers = UserAnswers(userAnswersId)

  def sessionWithClient(id: String, utr: String): UserAnswers =
    UserAnswers(
      id,
      journeys = Map(
        "tab-1" -> models.session.JourneyAnswers(
          play.api.libs.json.Json.obj(
            "AgentSelectedClient" -> play.api.libs.json.Json.toJson(
              models.manageClient.ClientList(utr, None, "Test client", None)
            )
          )
        )
      )
    )

  def messages(app: Application): Messages = app.injector.instanceOf[MessagesApi].preferred(FakeRequest())

  protected def applicationBuilder(
    userAnswers: Option[UserAnswers] = None,
    identifier: Class[? <: IdentifierAction] = classOf[FakeIdentifierAction]
  ): GuiceApplicationBuilder =
    new GuiceApplicationBuilder()
      .overrides(
        bind[DataRequiredAction].to[DataRequiredActionImpl],
        bind[IdentifierAction].to(identifier),
        bind[DataRetrievalAction].toInstance(new FakeDataRetrievalAction(userAnswers))
      )

  protected def applicationBuilderWithAuthGuard(
    isAgent: Boolean,
    answers: Option[UserAnswers] = None,
    sessionService: SessionManagementService = mock[SessionManagementService],
    hasClientService: HasClientService = mock[HasClientService]
  ): GuiceApplicationBuilder = {

    when(sessionService.get(any[String]())).thenReturn(Future.successful(answers))
    when(hasClientService.getHasClient(any[Option[Long]]())(any[HeaderCarrier]))
      .thenReturn(Future.successful(HasClient(true)))
    new GuiceApplicationBuilder()
      .overrides(
        bind[IdentifierAction].toInstance(
          new StubIdentifierAction(irAgentReference = if (isAgent) Some("ABC123") else None)
        ),
        bind[SessionManagementService].toInstance(sessionService),
        bind[HasClientService].toInstance(hasClientService)
      )
  }

}
