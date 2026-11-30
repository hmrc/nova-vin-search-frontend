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

package uk.gov.hmrc.novavinsearchfrontend.forms

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.data.FormError

class VinSearchFormProviderSpec extends AnyWordSpec with Matchers:

  private val form = VinSearchFormProvider()()

  private def errorsFor(value: String) = form.bind(Map("value" -> value)).errors

  "VinSearchFormProvider" should:

    "bind up to 7 letters and numbers" in:
      Seq("1300112", "abc12", "A", "AbC1234").foreach: vin =>
        form.bind(Map("value" -> vin)).value shouldBe Some(vin)

    "trim spaces around the vehicle identification number" in:
      form.bind(Map("value" -> "  1300112 ")).value shouldBe Some("1300112")

    "fill the field with a vehicle identification number" in:
      form.fill("1300112")("value").value shouldBe Some("1300112")

    "not bind an empty value" in:
      errorsFor("") shouldBe Seq(FormError("value", "landingPage.error.required"))

    "not bind only spaces" in:
      errorsFor("   ") shouldBe Seq(FormError("value", "landingPage.error.required"))

    "not bind when the field is missing" in:
      form.bind(Map.empty[String, String]).errors shouldBe Seq(FormError("value", "landingPage.error.required"))

    "not bind more than 7 characters" in:
      errorsFor("13001123") shouldBe Seq(FormError("value", "landingPage.error.length"))

    "not bind characters other than letters and numbers" in:
      Seq("AB-123", "ab 12", "12/34", "VIN!", "é1234").foreach: vin =>
        errorsFor(vin) shouldBe Seq(FormError("value", "landingPage.error.format"))

    "show the length error rather than the format error when both apply" in:
      errorsFor("1234-678") shouldBe Seq(FormError("value", "landingPage.error.length"))
