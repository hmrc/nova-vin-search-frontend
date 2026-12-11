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

package uk.gov.hmrc.novavinsearchfrontend.connectors

import com.github.tomakehurst.wiremock.client.WireMock.*
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Application
import play.api.inject.guice.GuiceApplicationBuilder
import uk.gov.hmrc.http.test.WireMockSupport
import uk.gov.hmrc.http.{Authorization, HeaderCarrier, UpstreamErrorResponse}
import uk.gov.hmrc.novavinsearchfrontend.models.Vehicle

import java.time.LocalDate

class RdsDatacacheProxyConnectorIntegrationSpec
    extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with GuiceOneAppPerSuite
    with WireMockSupport:

  override def fakeApplication(): Application =
    GuiceApplicationBuilder()
      .configure(
        "microservice.services.rds-datacache-proxy.host" -> wireMockHost,
        "microservice.services.rds-datacache-proxy.port" -> wireMockPort
      )
      .build()

  private given HeaderCarrier = HeaderCarrier(authorization = Some(Authorization("Bearer agent-token")))

  private val connector = app.injector.instanceOf[RdsDatacacheProxyConnector]
  private val path      = "/rds-datacache-proxy/nova/vehicle-status"

  "vehicles" should:

    "return the vehicle the proxy finds, passing on the user's authorisation" in:
      wireMockServer.stubFor(
        get(urlPathEqualTo(path))
          .withQueryParam("vin", equalTo("1300112"))
          .withHeader("Authorization", equalTo("Bearer agent-token"))
          .willReturn(
            okJson(
              """[{"vin":"VSTSMK97E1300112","novaRef":"NOVA97E130194","make":"Audi","model":"A1","mileage":161,"firstRegDate":"2024-01-15","secured":true,"restrictionDate":"2026-02-14","imported":false}]"""
            )
          )
      )

      connector.vehicles("1300112").futureValue shouldBe
        List(
          Vehicle(
            "VSTSMK97E1300112",
            Some("NOVA97E130194"),
            Some("Audi"),
            Some("A1"),
            Some(161),
            Some(LocalDate.of(2024, 1, 15)),
            Some(LocalDate.of(2026, 2, 14)),
            true
          )
        )

    "return a vehicle that is not secured" in:
      wireMockServer.stubFor(
        get(urlPathEqualTo(path))
          .withQueryParam("vin", equalTo("1300112"))
          .willReturn(
            okJson(
              """[{"vin":"VSTSMK97E1300112","novaRef":null,"make":null,"model":null,"mileage":null,"firstRegDate":null,"secured":false,"restrictionDate":null,"imported":false}]"""
            )
          )
      )

      connector.vehicles("1300112").futureValue shouldBe List(Vehicle("VSTSMK97E1300112", None, None, None, None, None, None, false))

    "return no vehicles when the proxy finds none" in:
      wireMockServer.stubFor(
        get(urlPathEqualTo(path))
          .withQueryParam("vin", equalTo("0211551"))
          .willReturn(notFound().withBody("""{"code":"VEHICLE_NOT_FOUND","message":"No vehicle found for VIN 0211551"}"""))
      )

      connector.vehicles("0211551").futureValue shouldBe empty

    "fail when the proxy returns any other status" in:
      wireMockServer.stubFor(get(urlPathEqualTo(path)).willReturn(serverError()))

      connector.vehicles("1300112").failed.futureValue shouldBe a[UpstreamErrorResponse]
