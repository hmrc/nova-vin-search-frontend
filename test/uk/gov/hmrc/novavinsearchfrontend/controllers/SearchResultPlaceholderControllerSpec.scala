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

package uk.gov.hmrc.novavinsearchfrontend.controllers

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.retrieve.~
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.FakeRetrievals.{dvlaAgent, individual}
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.FakeSuccessAuthConnector
import uk.gov.hmrc.novavinsearchfrontend.models.SessionKeys

class SearchResultPlaceholderControllerSpec extends AnyWordSpec with Matchers:

  private def application(authConnector: AuthConnector) =
    GuiceApplicationBuilder()
      .configure("bootstrap.filters.allowlist.enabled" -> true)
      .overrides(bind[AuthConnector].toInstance(authConnector))
      .build()

  private val request = FakeRequest().withHeaders("True-Client-IP" -> "192.0.2.1").withSession(SessionKeys.searchedVin -> "1300112")

  "vehicleFound" should:

    "show the searched VIN" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent))
      running(app):
        val result = app.injector.instanceOf[SearchResultPlaceholderController].vehicleFound(request)
        status(result)        shouldBe OK
        contentAsString(result) should include("Vehicle identification number: 1300112")

    "send an individual to the no permission page" in:
      val app = application(FakeSuccessAuthConnector(individual))
      running(app):
        val result = app.injector.instanceOf[SearchResultPlaceholderController].vehicleFound(request)
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)

  "noVehicleFound" should:

    "show the searched VIN" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent))
      running(app):
        val result = app.injector.instanceOf[SearchResultPlaceholderController].noVehicleFound(request)
        status(result)        shouldBe OK
        contentAsString(result) should include("No vehicle found")
        contentAsString(result) should include("Vehicle identification number: 1300112")

    "send an individual to the no permission page" in:
      val app = application(FakeSuccessAuthConnector(individual))
      running(app):
        val result = app.injector.instanceOf[SearchResultPlaceholderController].noVehicleFound(request)
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)
