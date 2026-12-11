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

import ch.qos.logback.classic.{Level, Logger as LogbackLogger}
import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.MappingBuilder
import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import com.github.tomakehurst.wiremock.http.Fault
import org.scalatest.Inside
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.JsResultException
import play.api.{Application, Logger}
import uk.gov.hmrc.http.test.WireMockSupport
import uk.gov.hmrc.http.{Authorization, HeaderCarrier, UpstreamErrorResponse}
import uk.gov.hmrc.novavinsearchfrontend.models.Vehicle
import uk.gov.hmrc.play.bootstrap.tools.LogCapturing

import java.time.{Clock, Instant, ZoneOffset}

class ActiveMqProxyConnectorIntegrationSpec
    extends AnyWordSpec
    with Matchers
    with Inside
    with ScalaFutures
    with IntegrationPatience
    with GuiceOneAppPerSuite
    with WireMockSupport
    with LogCapturing:

  override def fakeApplication(): Application =
    GuiceApplicationBuilder()
      .configure(
        "microservice.services.activemq-proxy.host" -> wireMockHost,
        "microservice.services.activemq-proxy.port" -> wireMockPort
      )
      .overrides(bind[Clock].toInstance(Clock.fixed(Instant.parse("2026-07-05T13:30:00Z"), ZoneOffset.UTC)))
      .build()

  private given HeaderCarrier = HeaderCarrier(authorization = Some(Authorization("Bearer agent-token")))

  private val connector = app.injector.instanceOf[ActiveMqProxyConnector]
  private val path      = "/activemq-proxy/queue/send"

  private val securedVehicle = Vehicle("VSTSMK97E1300112", Some("NOVA97E130194"), Some("Audi"), Some("A1"), Some(161), None, None, true)

  private val securedVehicleLogRequest =
    """{"queueIdentifier":"NOVA_AuditShipping_IncomingQ","payload":"{\"vin\":\"VSTSMK97E1300112\",\"status\":\"secured\",\"novaReference\":\"NOVA97E130194\",\"date\":\"05/07/2026 14:30:00\"}"}"""

  private val correlationIdResponse = """{"correlationId":"0123456789abcdef0123456789abcdef"}"""

  private def sendRequestMatching(requestBody: String): MappingBuilder =
    post(urlEqualTo(path))
      .withHeader("Authorization", equalTo("Bearer agent-token"))
      .withRequestBody(equalToJson(requestBody))

  "sendVehicleSearchLog" should:

    "send a secured vehicle's log to NOVA_AuditShipping_IncomingQ in UK time, passing on the user's authorisation" in:
      wireMockServer.stubFor(sendRequestMatching(securedVehicleLogRequest).willReturn(okJson(correlationIdResponse)))

      connector.sendVehicleSearchLog(securedVehicle).futureValue shouldBe ()

    "send status unsecured and a null novaReference for an unsecured vehicle with no NOVA reference" in:
      wireMockServer.stubFor(
        sendRequestMatching(
          """{"queueIdentifier":"NOVA_AuditShipping_IncomingQ","payload":"{\"vin\":\"6666666\",\"status\":\"unsecured\",\"novaReference\":null,\"date\":\"05/07/2026 14:30:00\"}"}"""
        ).willReturn(okJson(correlationIdResponse))
      )

      connector.sendVehicleSearchLog(Vehicle("6666666", None, None, None, None, None, None, false)).futureValue shouldBe ()

    "log the correlationId the proxy returns" in:
      wireMockServer.stubFor(sendRequestMatching(securedVehicleLogRequest).willReturn(okJson(correlationIdResponse)))

      withCaptureOfLoggingFrom(Logger(classOf[ActiveMqProxyConnector])): events =>
        connector.sendVehicleSearchLog(securedVehicle).futureValue
        events.map(event => event.getLevel -> event.getFormattedMessage) should contain(
          Level.INFO -> "Sent vehicle search log to NOVA_AuditShipping_IncomingQ with correlationId 0123456789abcdef0123456789abcdef"
        )

    "fail when the proxy refuses the message" in:
      List(403, 500).foreach: code =>
        wireMockServer.stubFor(sendRequestMatching(securedVehicleLogRequest).willReturn(aResponse().withStatus(code)))

        inside(connector.sendVehicleSearchLog(securedVehicle).failed.futureValue):
          case error: UpstreamErrorResponse => error.statusCode shouldBe code

    "fail without following a redirect from the proxy" in:
      val otherHost = WireMockServer(wireMockConfig().dynamicPort().bindAddress("127.0.0.1"))
      otherHost.start()
      try
        otherHost.stubFor(any(urlEqualTo("/redirected")).willReturn(okJson(correlationIdResponse)))
        List(302, 303, 307).foreach: code =>
          otherHost.resetRequests()
          wireMockServer.stubFor(
            sendRequestMatching(securedVehicleLogRequest).willReturn(
              aResponse().withStatus(code).withHeader("Location", s"http://127.0.0.1:${otherHost.port()}/redirected")
            )
          )

          inside(connector.sendVehicleSearchLog(securedVehicle).failed.futureValue):
            case error: UpstreamErrorResponse => error.statusCode shouldBe code
          otherHost.verify(0, anyRequestedFor(anyUrl()))
      finally otherHost.stop()

    "fail when the proxy cannot be reached" in:
      wireMockServer.stubFor(sendRequestMatching(securedVehicleLogRequest).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)))

      connector.sendVehicleSearchLog(securedVehicle).failed.futureValue should not be an[UpstreamErrorResponse]

    "fail when the proxy's 200 response has no correlationId, even with info logging off" in:
      wireMockServer.stubFor(sendRequestMatching(securedVehicleLogRequest).willReturn(okJson("{}")))

      val connectorLogger = Logger(classOf[ActiveMqProxyConnector]).logger.asInstanceOf[LogbackLogger]
      val originalLevel   = connectorLogger.getLevel
      connectorLogger.setLevel(Level.WARN)
      try connector.sendVehicleSearchLog(securedVehicle).failed.futureValue shouldBe a[JsResultException]
      finally connectorLogger.setLevel(originalLevel)
