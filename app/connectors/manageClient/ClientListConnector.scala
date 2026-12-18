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

package connectors.manageClient

import models.manageClient.AllClients

import javax.inject.Inject
import scala.concurrent.Future
import play.api.libs.json.*
import uk.gov.hmrc.http.HeaderCarrier

import play.api.Logging

class ClientListConnector @Inject() (
) extends Logging {
//todo replace with prev version from git repo with this below stub
  def getAllClients()(implicit
    hc: HeaderCarrier
  ): Future[AllClients] = {

    val stubJson = Json.parse("""
      {
        "clientCount": 10,
        "clientList": [ 
        {
            "utr": "9271327493",
            "companyRegNo": "12345678",
            "companyName": "Harvest Technologies Ltd",
            "agentOwnRef": "AGENT001"
          },
          {
            "utr": "5569607582",
            "companyRegNo": "23456789",
            "companyName": "proper Solutions Ltd",
            "agentOwnRef": "AGENT002"
          },
          {
            "utr": "2113725531",
            "companyRegNo": "23456733",
            "companyName": "maxwell Solutions Ltd",
            "agentOwnRef": "AGENT078"
          },
          {
            "utr": "8901324101",
            "companyRegNo": "12345678",
            "companyName": "ABC Technologies Ltd",
            "agentOwnRef": "AGENT001"
          },
          {
            "utr": "8754000131",
            "companyRegNo": "23456789",
            "companyName": "XYZ Solutions Ltd",
            "agentOwnRef": "AGENT002"
          },
          {
            "utr": "1111444444",
            "companyRegNo": "23456733",
            "companyName": "goowill Solutions Ltd",
            "agentOwnRef": "AGENT078"
          },
          {
            "utr": "8754000038",
            "companyRegNo": null,
            "companyName": "Global Trading Ltd",
            "agentOwnRef": "AGENT003"
          },
          {
            "utr": "1543423743",
            "companyRegNo": "45678901",
            "companyName": "Green Energy Ltd",
            "agentOwnRef": null
          },
          {
            "utr": "8754000130",
            "companyRegNo": null,
            "companyName": "Bright Future Consulting",
            "agentOwnRef": null
          },
          {
            "utr": "8754000133",
            "companyRegNo": "67890123",
            "companyName": "Prime Construction Ltd",
            "agentOwnRef": "AGENT006"
          },
          {
            "utr": "9369369363",
            "companyRegNo": "78901234",
            "companyName": "Digital Innovations Ltd",
            "agentOwnRef": "AGENT007"
          },
          {
            "utr": "8754000023",
            "companyRegNo": null,
            "companyName": "Sunrise Retail Ltd",
            "agentOwnRef": "AGENT008"
          },
          {
            "utr": "6216216212",
            "companyRegNo": "90123456",
            "companyName": "Elite Financial Services Ltd",
            "agentOwnRef": null
          },
          {
            "utr": "6212811176",
            "companyRegNo": "01234567",
            "companyName": "Northstar Logistics Ltd",
            "agentOwnRef": "AGENT010"
          }
        ],
        "clientNameStartChars": [
          "A", "B", "D", "E", "G", "N", "P", "S", "X"
        ]
      }
    """)

    Future.successful(stubJson.as[AllClients])

    /*
    val baseUrl = config.baseUrl("corporation-tax")
    val url: URL =
      url"$baseUrl/corporation-tax/all-clients"

    http
      .get(url)
      .execute[AllClients]
      .recover { case e: Throwable =>
        logger.error("Error Getting Client List")
        throw new RuntimeException(e.getMessage)
      }
     */
  }
}
