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

import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{mock, never, verify, when}
import org.scalatest.OptionValues
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.CSRFTokenHelper.*
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.retrieve.~
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import uk.gov.hmrc.novavinsearchfrontend.config.AppConfig
import uk.gov.hmrc.novavinsearchfrontend.connectors.RdsDatacacheProxyConnector
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.FakeRetrievals.{dvlaAgent, individual}
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.{FakeFailingAuthConnector, FakeSuccessAuthConnector}
import uk.gov.hmrc.novavinsearchfrontend.models.{SessionKeys, Vehicle}

import scala.concurrent.Future

class LandingPageControllerSpec extends AnyWordSpec with Matchers with OptionValues:

  private def application(authConnector: AuthConnector, connector: RdsDatacacheProxyConnector = mock(classOf[RdsDatacacheProxyConnector])) =
    GuiceApplicationBuilder()
      .configure("bootstrap.filters.allowlist.enabled" -> true)
      .overrides(
        bind[AuthConnector].toInstance(authConnector),
        bind[RdsDatacacheProxyConnector].toInstance(connector)
      )
      .build()

  private def requestFrom(ip: String) = FakeRequest().withHeaders("True-Client-IP" -> ip).withCSRFToken

  private def searchFrom(ip: String, vin: String) =
    FakeRequest(POST, routes.LandingPageController.onSubmit.url)
      .withHeaders("True-Client-IP" -> ip)
      .withFormUrlEncodedBody("value" -> vin)
      .withCSRFToken

  private val vehicle = Vehicle("VSTSMK97E1300112", Some("Audi"), Some("A1"), Some(161), None, None)

  private def connectorReturning(result: Future[Seq[Vehicle]]) =
    val connector = mock(classOf[RdsDatacacheProxyConnector])
    when(connector.vehicles(any())(using any[HeaderCarrier])).thenReturn(result)
    connector

  "onPageLoad" should:

    "show the search page to an approved agent on their own IP address" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent))
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onPageLoad(requestFrom("192.0.2.1"))
        status(result)        shouldBe OK
        contentAsString(result) should include("Search for vehicle")
        contentAsString(result) should include("Chris Williams")

    "send an approved agent on another organisation's IP address to the no permission page" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent))
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onPageLoad(requestFrom("192.0.2.2"))
        status(result)           shouldBe SEE_OTHER
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)

    "send an individual to the no permission page" in:
      val app = application(FakeSuccessAuthConnector(individual))
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onPageLoad(requestFrom("192.0.2.1"))
        status(result)           shouldBe SEE_OTHER
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)

    "send a signed out user to sign in" in:
      val app = application(FakeFailingAuthConnector(new MissingBearerToken))
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onPageLoad(requestFrom("192.0.2.1"))
        status(result)               shouldBe SEE_OTHER
        redirectLocation(result).value should startWith(app.injector.instanceOf[AppConfig].loginUrl)

  "onSubmit" should:

    "send the agent to the vehicle found page and keep the searched VIN when a vehicle is found" in:
      val connector = connectorReturning(Future.successful(Seq(vehicle)))
      val app       = application(FakeSuccessAuthConnector(dvlaAgent), connector)
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onSubmit(searchFrom("192.0.2.1", " 1300112 "))
        status(result)                               shouldBe SEE_OTHER
        redirectLocation(result)                     shouldBe Some(routes.VehicleDetailsController.onPageLoad().url)
        session(result).get(SessionKeys.searchedVin) shouldBe Some("1300112")
        verify(connector).vehicles(eqTo("1300112"))(using any[HeaderCarrier])

    "send the agent to the no vehicle found page and keep the searched VIN when no vehicle is found" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.successful(Nil)))
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onSubmit(searchFrom("192.0.2.1", "0211551"))
        status(result)                               shouldBe SEE_OTHER
        redirectLocation(result)                     shouldBe Some(routes.SearchResultPlaceholderController.noVehicleFound.url)
        session(result).get(SessionKeys.searchedVin) shouldBe Some("0211551")

    "show the error without searching when the VIN is not valid" in:
      Seq(
        ""         -> "Enter the vehicle identification number",
        "13001123" -> "The vehicle identification number must be 7 characters or less",
        "AB-123"   -> "Enter the vehicle identification number in the correct format"
      ).foreach: (vin, error) =>
        val connector = mock(classOf[RdsDatacacheProxyConnector])
        val app       = application(FakeSuccessAuthConnector(dvlaAgent), connector)
        running(app):
          val result = app.injector.instanceOf[LandingPageController].onSubmit(searchFrom("192.0.2.1", vin))
          status(result)        shouldBe BAD_REQUEST
          contentAsString(result) should include(error)
          verify(connector, never()).vehicles(any())(using any[HeaderCarrier])

    "fail when the vehicle lookup fails" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.failed(UpstreamErrorResponse("boom", 500))))
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onSubmit(searchFrom("192.0.2.1", "1300112"))
        an[UpstreamErrorResponse] should be thrownBy status(result)

    "send an individual to the no permission page without searching" in:
      val connector = mock(classOf[RdsDatacacheProxyConnector])
      val app       = application(FakeSuccessAuthConnector(individual), connector)
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onSubmit(searchFrom("192.0.2.1", "1300112"))
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)
        verify(connector, never()).vehicles(any())(using any[HeaderCarrier])

    "send an approved agent on another organisation's IP address to the no permission page without searching" in:
      val connector = mock(classOf[RdsDatacacheProxyConnector])
      val app       = application(FakeSuccessAuthConnector(dvlaAgent), connector)
      running(app):
        val result = app.injector.instanceOf[LandingPageController].onSubmit(searchFrom("192.0.2.2", "1300112"))
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)
        verify(connector, never()).vehicles(any())(using any[HeaderCarrier])
