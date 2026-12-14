package models.manageClient

import play.api.libs.json.{Json, OFormat}

case class DeleteClientStatus(removed:Boolean, message:String)

object DeleteClientStatus {
  implicit val format: OFormat[DeleteClientStatus] = Json.format[DeleteClientStatus]
}
