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

package config

import com.google.inject.{Inject, Singleton}
import play.api.Configuration
import play.api.i18n.Lang
import play.api.mvc.RequestHeader

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Singleton
class FrontendAppConfig @Inject() (configuration: Configuration) {

  val host: String    = configuration.get[String]("host")
  val appName: String = configuration.get[String]("appName")

  private val contactHost                  = configuration.get[String]("contact-frontend.host")
  private val contactFormServiceIdentifier = "ct-management-frontend"

  def feedbackUrl(implicit request: RequestHeader): String =
    s"$contactHost/contact/beta-feedback?service=$contactFormServiceIdentifier&backUrl=${host + request.uri}"

  val loginUrl: String         = configuration.get[String]("urls.login")
  val loginContinueUrl: String = configuration.get[String]("urls.loginContinue")
  val signOutUrl: String       = configuration.get[String]("urls.signOut")

  private val exitSurveyBaseUrl: String = configuration.get[Service]("microservice.services.feedback-frontend").baseUrl
  val exitSurveyUrl: String             = s"$exitSurveyBaseUrl/feedback/ct-management-frontend"

  val languageTranslationEnabled: Boolean =
    configuration.get[Boolean]("features.welsh-translation")

  def languageMap: Map[String, Lang] = Map(
    "en" -> Lang("en"),
    "cy" -> Lang("cy")
  )

  val timeout: Int   = configuration.get[Int]("timeout-dialog.timeout")
  val countdown: Int = configuration.get[Int]("timeout-dialog.countdown")

  val cacheTtl: Long = configuration.get[Int]("mongodb.timeToLiveInSeconds")

  private val managementFrontendUrl: String =
    configuration.get[String]("urls.management-frontend.host").stripSuffix("/") +
      configuration.get[String]("urls.management-frontend.context-path")

  private val accountingFrontendUrl: String =
    configuration.get[String]("urls.accounting-frontend.host").stripSuffix("/") +
      configuration.get[String]("urls.accounting-frontend.context-path")

  val managementHomeUrl: String =
    s"$managementFrontendUrl/home"

  val viewClientsUrl: String =
    s"$managementFrontendUrl/view/clients"

  def organisationHomeUrl(journeyId: String): String =
    withJourneyId(managementHomeUrl, journeyId)

  def selectedClientUrl(journeyId: String): String =
    withJourneyId(s"$managementFrontendUrl/selectclient", journeyId)

  def findPaymentUrl(journeyId: String): String =
    withJourneyId(s"$accountingFrontendUrl/find-your-payment", journeyId)

  private def withJourneyId(url: String, journeyId: String): String = {
    val separator = if (url.contains("?")) "&" else "?"
    val encodedId = URLEncoder.encode(journeyId, StandardCharsets.UTF_8)

    s"$url${separator}journeyId=$encodedId"
  }
}
