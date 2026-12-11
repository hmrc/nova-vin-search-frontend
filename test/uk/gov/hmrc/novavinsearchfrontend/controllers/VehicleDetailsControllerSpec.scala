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
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.retrieve.~
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import uk.gov.hmrc.novavinsearchfrontend.connectors.RdsDatacacheProxyConnector
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.FakeRetrievals.{dvlaAgent, individual}
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.FakeSuccessAuthConnector
import uk.gov.hmrc.novavinsearchfrontend.models.{SessionKeys, Vehicle}

import scala.concurrent.Future

class VehicleDetailsControllerSpec extends AnyWordSpec with Matchers:

  private def application(authConnector: AuthConnector, connector: RdsDatacacheProxyConnector) =
    GuiceApplicationBuilder()
      .configure("bootstrap.filters.allowlist.enabled" -> true)
      .overrides(
        bind[AuthConnector].toInstance(authConnector),
        bind[RdsDatacacheProxyConnector].toInstance(connector)
      )
      .build()

  private def requestFrom(ip: String) = FakeRequest().withHeaders("True-Client-IP" -> ip)

  private val request = requestFrom("192.0.2.1").withSession(SessionKeys.searchedVin -> "1300112")

  private def vehicles(count: Int) =
    (1 to count).map(number => Vehicle(f"VSTSMK97E13$number%05d", None, Some("Audi"), Some("A1"), Some(161), None, None, true))

  private val securedVehicle = Vehicle("VSTSMK97E1300001", None, Some("Audi"), Some("A1"), Some(161), None, None, true)

  private val unsecuredVehicle = Vehicle("VSTSMK97E1300002", None, Some("Audi"), Some("A1"), Some(161), None, None, false)

  private def connectorReturning(result: Future[Seq[Vehicle]]) =
    val connector = mock(classOf[RdsDatacacheProxyConnector])
    when(connector.vehicles(any())(using any[HeaderCarrier])).thenReturn(result)
    connector

  "onPageLoad" should:

    "show the vehicle found for the searched VIN" in:
      val connector = connectorReturning(Future.successful(vehicles(1)))
      val app       = application(FakeSuccessAuthConnector(dvlaAgent), connector)
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(1)(request)
        status(result)        shouldBe OK
        contentAsString(result) should include("Vehicle identification number: VSTSMK97E1300001")
        verify(connector).vehicles(eqTo("1300112"))(using any[HeaderCarrier])

    "show the requested page when there are more than 10 vehicles" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.successful(vehicles(30))))
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(2)(request)
        status(result)        shouldBe OK
        contentAsString(result) should include("Vehicle details (page 2 of 3)")
        contentAsString(result) should include("Vehicle identification number: VSTSMK97E1300011")
        contentAsString(result) should not include "Vehicle identification number: VSTSMK97E1300010"

    "send the agent to the last page when the page is past the end" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.successful(vehicles(30))))
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(9)(request)
        redirectLocation(result) shouldBe Some(routes.VehicleDetailsController.onPageLoad(3).url)

    "send the agent to the first page when the page is less than 1" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.successful(vehicles(30))))
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(0)(request)
        redirectLocation(result) shouldBe Some(routes.VehicleDetailsController.onPageLoad().url)

    "send the agent to the no vehicle found page when no vehicle is found" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.successful(Nil)))
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(1)(request)
        redirectLocation(result) shouldBe Some(routes.NoVehicleFoundController.onPageLoad.url)

    "leave out vehicles that are not secured" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.successful(List(securedVehicle, unsecuredVehicle))))
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(1)(request)
        status(result)        shouldBe OK
        contentAsString(result) should include("Vehicle identification number: VSTSMK97E1300001")
        contentAsString(result) should not include "VSTSMK97E1300002"

    "send the agent to the no vehicle found page when no vehicle found is secured" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.successful(List(unsecuredVehicle))))
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(1)(request)
        redirectLocation(result) shouldBe Some(routes.NoVehicleFoundController.onPageLoad.url)

    "send the agent to the search page without searching when no VIN has been searched" in:
      val connector = mock(classOf[RdsDatacacheProxyConnector])
      val app       = application(FakeSuccessAuthConnector(dvlaAgent), connector)
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(1)(requestFrom("192.0.2.1"))
        redirectLocation(result) shouldBe Some(routes.LandingPageController.onPageLoad.url)
        verify(connector, never()).vehicles(any())(using any[HeaderCarrier])

    "fail when the vehicle lookup fails" in:
      val app = application(FakeSuccessAuthConnector(dvlaAgent), connectorReturning(Future.failed(UpstreamErrorResponse("boom", 500))))
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(1)(request)
        an[UpstreamErrorResponse] should be thrownBy status(result)

    "send an individual to the no permission page without searching" in:
      val connector = mock(classOf[RdsDatacacheProxyConnector])
      val app       = application(FakeSuccessAuthConnector(individual), connector)
      running(app):
        val result = app.injector.instanceOf[VehicleDetailsController].onPageLoad(1)(request)
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)
        verify(connector, never()).vehicles(any())(using any[HeaderCarrier])

    "send an approved agent on another organisation's IP address to the no permission page without searching" in:
      val connector = mock(classOf[RdsDatacacheProxyConnector])
      val app       = application(FakeSuccessAuthConnector(dvlaAgent), connector)
      running(app):
        val result =
          app.injector.instanceOf[VehicleDetailsController].onPageLoad(1)(requestFrom("192.0.2.2").withSession(SessionKeys.searchedVin -> "1300112"))
        redirectLocation(result) shouldBe Some(routes.UnauthorisedController.onPageLoad.url)
        verify(connector, never()).vehicles(any())(using any[HeaderCarrier])
