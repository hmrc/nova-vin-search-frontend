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

package uk.gov.hmrc.novavinsearchfrontend.models

import play.api.libs.functional.syntax.*
import play.api.libs.json.{Reads, __}

import java.time.LocalDate

final case class Vehicle(
  vin: String,
  novaRef: Option[String],
  make: Option[String],
  model: Option[String],
  mileage: Option[Int],
  firstRegDate: Option[LocalDate],
  restrictionDate: Option[LocalDate],
  secured: Boolean
)

object Vehicle:
  given Reads[Vehicle] = (
    (__ \ "vin").read[String] and
      (__ \ "novaRef").readNullable[String] and
      (__ \ "make").readNullable[String] and
      (__ \ "model").readNullable[String] and
      (__ \ "mileage").readNullable[Int] and
      (__ \ "firstRegDate").readNullable[LocalDate] and
      (__ \ "restrictionDate").readNullable[LocalDate] and
      (__ \ "secured").read[Boolean]
  )(Vehicle.apply)
