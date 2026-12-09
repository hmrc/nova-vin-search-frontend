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

import play.api.http.Status.{NOT_FOUND, OK}
import uk.gov.hmrc.http.HttpReads.Implicits.readRaw
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, StringContextOps, UpstreamErrorResponse}
import uk.gov.hmrc.novavinsearchfrontend.models.Vehicle
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class RdsDatacacheProxyConnector @Inject() (http: HttpClientV2, servicesConfig: ServicesConfig)(using ExecutionContext):

  private val baseUrl = servicesConfig.baseUrl("rds-datacache-proxy")

  def vehicles(vin: String)(using HeaderCarrier): Future[Seq[Vehicle]] =
    http
      .get(url"$baseUrl/rds-datacache-proxy/nova/vehicle-status?vin=$vin")
      .execute[HttpResponse]
      .flatMap: response =>
        response.status match
          case OK        => Future.successful(response.json.as[Seq[Vehicle]].filter(_.secured))
          case NOT_FOUND => Future.successful(Nil)
          case status    => Future.failed(UpstreamErrorResponse(s"Vehicle status lookup returned $status", status))
