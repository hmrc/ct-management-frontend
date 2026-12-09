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

package models

import models.manageClient.ClientList
import models.session.{JourneyAnswers, SessionActor}
import play.api.libs.functional.syntax.*
import play.api.libs.json.*
import queries.{Gettable, Settable}
import uk.gov.hmrc.mongo.play.json.formats.MongoJavatimeFormats

import java.time.Instant
import scala.util.{Failure, Success, Try}

/** The session document (Mongo `_id` is the sessionId).
  *
  * `data` is kept only so existing (non journey) pages keep working; it can go once they are migrated. Journey pages
  * read/write `journeys(<id>).sections`.
  */
final case class UserAnswers(
  id: String,
  data: JsObject = Json.obj(),
  lastUpdated: Instant = Instant.now,
  actor: Option[SessionActor] = None,
  clientLists: Seq[ClientList] = Seq.empty,
  journeys: Map[String, JourneyAnswers] = Map.empty
) {

  def get[A](page: Gettable[A])(implicit rds: Reads[A]): Option[A] =
    Reads.optionNoError(Reads.at(page.path)).reads(data).getOrElse(None)

  def set[A](page: Settable[A], value: A)(implicit writes: Writes[A]): Try[UserAnswers] = {

    val updatedData = data.setObject(page.path, Json.toJson(value)) match {
      case JsSuccess(jsValue, _) => Success(jsValue)
      case JsError(errors)       => Failure(JsResultException(errors))
    }

    updatedData.flatMap { d =>
      page.cleanup(Some(value), copy(data = d))
    }
  }

  def remove[A](page: Settable[A]): Try[UserAnswers] = {

    val updatedData = data.removeObject(page.path) match {
      case JsSuccess(jsValue, _) => Success(jsValue)
      case JsError(_)            => Success(data)
    }

    updatedData.flatMap { d =>
      page.cleanup(None, copy(data = d))
    }
  }

  /** A journey's sections viewed as a standalone UserAnswers, so get/set/remove work on it. */
  def journeyAnswers(journeyId: String): Option[UserAnswers] =
    journeys.get(journeyId).map { j =>
      UserAnswers(id = journeyId, data = j.sections, lastUpdated = j.lastUpdated)
    }
}

object UserAnswers {

  private val instantFormat = MongoJavatimeFormats.instantFormat

  val reads: Reads[UserAnswers] =
    (
      (__ \ "_id").read[String] and
        (__ \ "data").readWithDefault[JsObject](Json.obj()) and
        (__ \ "lastUpdated").read(instantFormat) and
        (__ \ "actor").readNullable[SessionActor] and
        (__ \ "clientLists").readWithDefault[Seq[ClientList]](Seq.empty) and
        (__ \ "journeys").readWithDefault[Map[String, JourneyAnswers]](Map.empty)
    )(UserAnswers.apply)

  val writes: OWrites[UserAnswers] = OWrites { ua =>
    Json.obj(
      "_id"         -> ua.id,
      "data"        -> ua.data,
      "lastUpdated" -> Json.toJson(ua.lastUpdated)(instantFormat),
      "journeys"    -> ua.journeys
    ) ++
      ua.actor.fold(Json.obj())(a => Json.obj("actor" -> a)) ++
      (if (ua.clientLists.nonEmpty) Json.obj("clientLists" -> ua.clientLists) else Json.obj())
  }

  implicit val format: OFormat[UserAnswers] = OFormat(reads, writes)
}
