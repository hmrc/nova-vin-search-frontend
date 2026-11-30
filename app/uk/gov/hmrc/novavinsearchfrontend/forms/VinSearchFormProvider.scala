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

import play.api.data.Form
import play.api.data.Forms.{default, text}
import play.api.data.validation.{Constraint, Invalid, Valid}

import javax.inject.Inject

class VinSearchFormProvider @Inject():

  import VinSearchFormProvider.*

  def apply(): Form[String] =
    Form("value" -> default(text, "").transform[String](_.trim, identity).verifying(vin))

  private val vin: Constraint[String] = Constraint:
    case value if value.isEmpty            => Invalid("landingPage.error.required")
    case value if value.length > MaxLength => Invalid("landingPage.error.length")
    case value if !value.matches(VinRegex) => Invalid("landingPage.error.format")
    case _                                 => Valid

object VinSearchFormProvider:
  val MaxLength: Int   = 7
  val VinRegex: String = "^[A-Za-z0-9]+$"
