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

import org.scalatest.matchers.must.Matchers
import org.scalatest.matchers.should.Matchers.shouldBe
import org.scalatest.wordspec.AnyWordSpec

class WriteToCSVSpec extends AnyWordSpec with Matchers {

  private val header = List("UTR", "Client Name", "Company Registration Number", "Your client reference")

  private val headerLine = "UTR,Client Name,Company Registration Number,Your client reference"

  private def lines(ls: String*): String = ls.map(_ + "\n").mkString

  "toCSV" should {
    "write the header followed by each row without quoting plain values" in {
      val rows = List(
        List("12345", "ABC Limited", "01234A", "ABC10"),
        List("67890", "XYZ Limited", "05678B", "XYZ20")
      )

      WriteToCSV.toCsv(header, rows) mustBe lines(
        headerLine,
        "12345,ABC Limited,01234A,ABC10",
        "67890,XYZ Limited,05678B,XYZ20"
      )
    }

    "quote a value containing double quotes and escape them by doubling" in {
      val rows = List(List("12345", """abc "Holdings" limited""", "01234A", "ABC10"))

      WriteToCSV.toCsv(header, rows) mustBe lines(
        headerLine,
        "12345,\"abc \"\"Holdings\"\" limited\",01234A,ABC10"
      )
    }
  }

  "csvEscape" should {
    "return the string unchanged if the string is empty" in {
      val emptyString = ""

      val result = WriteToCSV.csvEscape(emptyString)

      result shouldBe ""

    }
    "add '(single-quote) in front of first character of the string if it starts with +" in {
      val input = "+abc"

      val result = WriteToCSV.csvEscape(input)

      result shouldBe "'+abc"

    }
    "prefix the string with '(singleQuote) if it starts with -" in {
      val input  = "-abc Holdings Limited "
      val result = WriteToCSV.csvEscape(input)

      result shouldBe "'-abc Holdings Limited"

    }
    "prefix the string with '(singleQuote) if it starts with =" in {
      val input  = "=abc Holdings Limited "
      val result = WriteToCSV.csvEscape(input)

      result shouldBe "'=abc Holdings Limited"
    }
    "prefix the string with '(singleQuote) if it starts with @" in {
      val input  = "@abc Holdings Limited "
      val result = WriteToCSV.csvEscape(input)

      result shouldBe "'@abc Holdings Limited"
    }
    "prefix the string with '(singleQuote ) if it has leading spaces and starts with +=@-" in {
      val input  = "      =abc Holdings Limited"
      val result = WriteToCSV.csvEscape(input)

      result shouldBe "'=abc Holdings Limited"
    }
    "don't prefix the string with '(singleQuote ) if it doesn't start with +=@-" in {
      val input = "      abc Holdings Limited"

      val result = WriteToCSV.csvEscape(input)
      result shouldBe "abc Holdings Limited"
    }

    "should strip all leading and trailing spaces from a string" in {
      val input = "   =abc \"Holdings\" Limited       "

      val result = WriteToCSV.csvEscape(input)
      result shouldBe "'=abc \"Holdings\" Limited"
    }
  }

}
