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

package repositories

import config.FrontendAppConfig
import models.UserAnswers
import models.manageClient.ClientList
import models.session.{JourneyAnswers, SessionActor}
import org.mongodb.scala.bson.conversions.Bson
import org.mongodb.scala.model.*
import play.api.libs.json.*
import queries.{Gettable, Settable}
import uk.gov.hmrc.mdc.Mdc
import uk.gov.hmrc.mongo.MongoComponent
import uk.gov.hmrc.mongo.play.json.{Codecs, PlayMongoRepository}
import uk.gov.hmrc.mongo.play.json.formats.MongoJavatimeFormats

import java.time.{Clock, Instant}
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

@Singleton
class SessionRepository @Inject() (
  mongoComponent: MongoComponent,
  appConfig: FrontendAppConfig,
  clock: Clock
)(implicit ec: ExecutionContext)
    extends PlayMongoRepository[UserAnswers](
      collectionName = "user-answers",
      mongoComponent = mongoComponent,
      domainFormat = UserAnswers.format,
      indexes = Seq(
        IndexModel(
          Indexes.ascending("lastUpdated"),
          IndexOptions()
            .name("lastUpdatedIdx")
            .expireAfter(appConfig.cacheTtl, TimeUnit.SECONDS)
        )
      )
    ) {

  implicit val instantFormat: Format[Instant] = MongoJavatimeFormats.instantFormat

  private def byId(id: String): Bson = Filters.equal("_id", id)

  private def nowBson(now: Instant) = Codecs.toBson(now)

  private val random = new SecureRandom()

  /** 43 character url-safe random id (32 bytes), safe to use as a Mongo field name and in a URL. */
  private def newJourneyId(): String = {
    val bytes = new Array[Byte](32)
    random.nextBytes(bytes)
    Base64.getUrlEncoder.withoutPadding.encodeToString(bytes)
  }

  def keepAlive(id: String): Future[Boolean] =
    collection
      .updateOne(
        filter = byId(id),
        update = Updates.set("lastUpdated", nowBson(Instant.now(clock)))
      )
      .toFuture()
      .map(_ => true)

  /** Reads the session and refreshes lastUpdated in a single round trip. */
  def get(id: String): Future[Option[UserAnswers]] =
    Mdc.preservingMdc {
      collection
        .findOneAndUpdate(
          filter = byId(id),
          update = Updates.set("lastUpdated", nowBson(Instant.now(clock))),
          options = FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        )
        .toFutureOption()
    }

  def set(answers: UserAnswers): Future[Boolean] = {

    val updatedAnswers = answers.copy(lastUpdated = Instant.now(clock))

    collection
      .replaceOne(
        filter = byId(updatedAnswers.id),
        replacement = updatedAnswers,
        options = ReplaceOptions().upsert(true)
      )
      .toFuture()
      .map(_ => true)
  }

  def clear(id: String): Future[Boolean] =
    collection
      .deleteOne(byId(id))
      .toFuture()
      .map(_ => true)

  // ---------------------------------------------------------------------------
  // Session (targeted updates, so one tab never overwrites another tab's journeys)
  // ---------------------------------------------------------------------------

  /** Creates the session if it does not exist (empty data and journeys), always refreshes actor and lastUpdated, and
    * returns the session. Existing journeys and clientLists are left untouched.
    */
  def ensureSession(id: String, actor: SessionActor): Future[UserAnswers] = {

    val emptyObj: JsObject = Json.obj()

    collection
      .findOneAndUpdate(
        filter = byId(id),
        update = Updates.combine(
          Updates.set("actor", Codecs.toBson(actor)),
          Updates.set("lastUpdated", nowBson(Instant.now(clock))),
          Updates.setOnInsert("data", Codecs.toBson(emptyObj)),
          Updates.setOnInsert("journeys", Codecs.toBson(emptyObj))
        ),
        options = FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
      )
      .toFuture()
  }

  /** Replaces the session's clientList list. */
  def setClients(id: String, clientLists: Seq[ClientList])(implicit writes: Writes[ClientList]): Future[Boolean] =
    collection
      .updateOne(
        filter = byId(id),
        update = Updates.combine(
          Updates.set("clientLists", Codecs.toBson(clientLists)),
          Updates.set("lastUpdated", nowBson(Instant.now(clock)))
        )
      )
      .toFuture()
      .map(_.getMatchedCount > 0)

  /** Sets one session-level (non journey) answer atomically. Does not run page.cleanup. */
  def setAnswer[A](id: String, page: Settable[A], value: A)(implicit writes: Writes[A]): Future[Boolean] = {

    val field = ("data" +: page.path.path.collect { case KeyPathNode(key) => key }).mkString(".")

    collection
      .updateOne(
        filter = byId(id),
        update = Updates.combine(
          Updates.set(field, Codecs.toBson(value)),
          Updates.set("lastUpdated", nowBson(Instant.now(clock)))
        )
      )
      .toFuture()
      .map(_.getMatchedCount > 0)
  }

  // ---------------------------------------------------------------------------
  // Clients
  // ---------------------------------------------------------------------------

  def addClients(id: String, clientLists: Seq[ClientList])(implicit writes: Writes[ClientList]): Future[Boolean] = {

    val now = Instant.now(clock)

    collection
      .updateOne(
        filter = byId(id),
        update = Updates.combine(
          Updates.addEachToSet("clientLists", clientLists.map(c => Codecs.toBson(c))*),
          Updates.set("lastUpdated", nowBson(now))
        )
      )
      .toFuture()
      .map(_.getMatchedCount > 0)
  }

  // ---------------------------------------------------------------------------
  // Journeys
  // ---------------------------------------------------------------------------

  /** Creates a journey with a generated random id and returns that id (None if the session does not exist).
    * initialSections e.g. Json.obj("AgentSelectedClient" -> Json.toJson(clientList)).
    */
  def addJourney(
    id: String,
    initialSections: JsObject = Json.obj()
  ): Future[Option[String]] = {

    val journeyId = newJourneyId()
    val now       = Instant.now(clock)

    val journey = JourneyAnswers(sections = initialSections, lastUpdated = now)

    collection
      .updateOne(
        filter = byId(id),
        update = Updates.combine(
          Updates.set(s"journeys.$journeyId", Codecs.toBson(journey)),
          Updates.set("lastUpdated", nowBson(now))
        )
      )
      .toFuture()
      .map { result =>
        if (result.getMatchedCount > 0) Some(journeyId) else None
      }
  }

  def getJourney(id: String, journeyId: String): Future[Option[JourneyAnswers]] =
    get(id).map(_.flatMap(_.journeys.get(journeyId)))

  /** Merges sectionData into sections.<section> of the journey, key by key, atomically. Existing keys not in
    * sectionData are kept. Updates the journey's and the session's lastUpdated.
    */
  def amendJourney(
    id: String,
    journeyId: String,
    section: String,
    sectionData: JsObject
  ): Future[Option[JourneyAnswers]] = {

    val now  = Instant.now(clock)
    val base = s"journeys.$journeyId"

    val fieldUpdates: Seq[Bson] = sectionData.fields.toSeq.map { case (key, value) =>
      Updates.set(s"$base.sections.$section.$key", Codecs.toBson(value))
    }

    val updates: Seq[Bson] = fieldUpdates ++ Seq(
      Updates.set(s"$base.lastUpdated", nowBson(now)),
      Updates.set("lastUpdated", nowBson(now))
    )

    collection
      .findOneAndUpdate(
        filter = Filters.and(byId(id), Filters.exists(base)),
        update = Updates.combine(updates*),
        options = FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
      )
      .toFutureOption()
      .map(_.flatMap(_.journeys.get(journeyId)))
  }

  /** Sets one answer inside a journey. Only that journey is written, so other tabs' journeys are untouched. */
  def setJourneyAnswer[A](
    id: String,
    journeyId: String,
    page: Settable[A],
    value: A
  )(implicit writes: Writes[A]): Future[Option[JourneyAnswers]] =
    get(id).flatMap {
      case None              => Future.successful(None)
      case Some(userAnswers) =>
        userAnswers.journeyAnswers(journeyId) match {
          case None                 => Future.successful(None)
          case Some(journeyAnswers) =>
            journeyAnswers.set(page, value) match {
              case Failure(_)       => Future.successful(None)
              case Success(updated) =>
                val now     = Instant.now(clock)
                val journey = JourneyAnswers(updated.data, now)
                val base    = s"journeys.$journeyId"

                collection
                  .updateOne(
                    filter = Filters.and(byId(id), Filters.exists(base)),
                    update = Updates.combine(
                      Updates.set(base, Codecs.toBson(journey)),
                      Updates.set("lastUpdated", nowBson(now))
                    )
                  )
                  .toFuture()
                  .map(r => if (r.getMatchedCount > 0) Some(journey) else None)
            }
        }
    }

  def getJourneyAnswer[A](
    id: String,
    journeyId: String,
    page: Gettable[A]
  )(implicit reads: Reads[A]): Future[Option[A]] =
    get(id).map { maybeSession =>
      maybeSession
        .flatMap(_.journeyAnswers(journeyId))
        .flatMap(_.get(page))
    }
}
