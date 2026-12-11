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

import play.api.Logging
import play.api.http.Status.OK
import play.api.libs.json.Json
import play.api.libs.ws.JsonBodyWritables.*
import uk.gov.hmrc.http.HttpReads.Implicits.readRaw
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, StringContextOps, UpstreamErrorResponse}
import uk.gov.hmrc.novavinsearchfrontend.models.Vehicle
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import java.time.format.DateTimeFormatter
import java.time.{Clock, LocalDateTime, ZoneId}
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class ActiveMqProxyConnector @Inject() (http: HttpClientV2, servicesConfig: ServicesConfig, clock: Clock)(using ExecutionContext) extends Logging:

  private val baseUrl         = servicesConfig.baseUrl("activemq-proxy")
  private val logDateFormat   = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
  private val ukZone          = ZoneId.of("Europe/London")
  private val queueIdentifier = "NOVA_AuditShipping_IncomingQ"

  def sendVehicleSearchLog(vehicle: Vehicle)(using HeaderCarrier): Future[Unit] =
    http
      .post(url"$baseUrl/activemq-proxy/queue/send")
      .withBody(
        Json.obj(
          "queueIdentifier" -> queueIdentifier,
          "payload"         -> Json.stringify(
            Json.obj(
              "vin"           -> vehicle.vin,
              "status"        -> (if vehicle.secured then "secured" else "unsecured"),
              "novaReference" -> vehicle.novaRef,
              "date"          -> LocalDateTime.now(clock.withZone(ukZone)).format(logDateFormat)
            )
          )
        )
      )
      .transform(_.withFollowRedirects(false))
      .execute[HttpResponse]
      .flatMap: response =>
        response.status match
          case OK =>
            val correlationId = (response.json \ "correlationId").as[String]
            Future.successful(logger.info(s"Sent vehicle search log to $queueIdentifier with correlationId $correlationId"))
          case status => Future.failed(UpstreamErrorResponse(s"Vehicle search log send returned $status", status))
