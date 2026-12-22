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

package utils

import org.apache.commons.csv
import org.apache.commons.csv.{CSVFormat, CSVPrinter}

import java.io.StringWriter
import scala.util.Using

object WriteToCSV {

  private val csvInjectors: String = "@-+=\t\r\n"

  private val csvFormat: CSVFormat =
    CSVFormat.DEFAULT
      .builder()
      .setRecordSeparator("\n")
      .build()

  def toCsv(header: List[String], rows: List[List[String]]): String = {
    val writer = new StringWriter()
    Using.resource(new CSVPrinter(writer, csvFormat)) { printer =>
      printer.printRecord(header: _*)
      rows.foreach(row => printer.printRecord(row.map(csvEscape): _*))
    }
    writer.toString
  }

  // This method prevents Formula injection in CSV by adding '(speech mark ) in front of the first character if it starts with +=@-
  private[utils] def csvEscape(raw: String): String =
    if (raw.isBlank) {
      raw
    } else {
      val trimLeading                     = raw.stripLeading()
      val hasCSVInjectorsAsFirstCharacter = csvInjectors.contains(trimLeading.head)
      val neutralised                     = if (hasCSVInjectorsAsFirstCharacter) s"'$trimLeading" else trimLeading
      neutralised.trim()
    }
}
