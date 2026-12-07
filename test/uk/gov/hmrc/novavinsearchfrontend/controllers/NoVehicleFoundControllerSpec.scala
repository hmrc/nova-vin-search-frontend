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
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.FakeRetrievals.{dvlaAgent, individual}
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.FakeSuccessAuthConnector
import uk.gov.hmrc.novavinsearchfrontend.models.SessionKeys

class NoVehicleFoundControllerSpec extends AnyWordSpec with Matchers:

  private def application(authConnector: AuthConnector) =
    GuiceApplicationBuilder()
      .configure("bootstrap.filters.allowlist.enabled" -> true)
      .overrides(bind[AuthConnector].toInstance(authConnector))
      .build()

  private def requestFrom(ip: String) = FakeRequest().withHeaders("True-Client-IP" -> ip)

  private def searchedFrom(ip: String) = requestFrom(ip).withSession(SessionKeys.searchedVin -> "0211551")

  "onPageLoad" should:

    "show the searched VIN to an approved agent on their own IP address" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent))
      running(app):
        val result = app.injector.instanceOf[NoVehicleFoundController].onPageLoad(searchedFrom("192.0.2.1"))
        status(result)        shouldBe OK
        contentAsString(result) should include("No vehicle found for the vehicle identification number <strong>0211551</strong>.")

    "send an approved agent on another organisation's IP address to the no permission page" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent))
      running(app):
        val result = app.injector.instanceOf[NoVehicleFoundController].onPageLoad(searchedFrom("192.0.2.2"))
        status(result)           shouldBe SEE_OTHER
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)

    "send an approved agent on an unlisted IP address to the no permission page" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent))
      running(app):
        val result = app.injector.instanceOf[NoVehicleFoundController].onPageLoad(searchedFrom("203.0.113.9"))
        status(result)           shouldBe SEE_OTHER
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)

    "send a user without the OGD agent enrolment to the no permission page" in:
      val app = application(FakeSuccessAuthConnector(individual))
      running(app):
        val result = app.injector.instanceOf[NoVehicleFoundController].onPageLoad(searchedFrom("192.0.2.1"))
        status(result)           shouldBe SEE_OTHER
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)

    "send an approved agent who has not searched to the search page" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent))
      running(app):
        val result = app.injector.instanceOf[NoVehicleFoundController].onPageLoad(requestFrom("192.0.2.1"))
        status(result)           shouldBe SEE_OTHER
        redirectLocation(result) shouldBe Some(routes.LandingPageController.onPageLoad.url)
