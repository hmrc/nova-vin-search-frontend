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

import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.novavinsearchfrontend.connectors.RdsDatacacheProxyConnector
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.{AllowlistAction, OgdIdentifierAction}
import uk.gov.hmrc.novavinsearchfrontend.models.{ResultsPage, SessionKeys}
import uk.gov.hmrc.novavinsearchfrontend.views.html.VehicleDetailsView
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendController

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class VehicleDetailsController @Inject() (
  controllerComponents: MessagesControllerComponents,
  identify: OgdIdentifierAction,
  allowlist: AllowlistAction,
  rdsDatacacheProxyConnector: RdsDatacacheProxyConnector,
  view: VehicleDetailsView
)(using ExecutionContext)
    extends FrontendController(controllerComponents)
    with I18nSupport:

  def onPageLoad(page: Int): Action[AnyContent] =
    (identify andThen allowlist).async:
      implicit request =>
        request.session.get(SessionKeys.searchedVin) match
          case None      => Future.successful(Redirect(routes.LandingPageController.onPageLoad))
          case Some(vin) =>
            rdsDatacacheProxyConnector
              .vehicles(vin)
              .map(_.filter(_.secured))
              .map: vehicles =>
                val results = ResultsPage(vehicles, page)
                if vehicles.isEmpty then Redirect(routes.NoVehicleFoundController.onPageLoad)
                else if page < 1 || page > results.pages then Redirect(routes.VehicleDetailsController.onPageLoad(page.max(1).min(results.pages)))
                else Ok(view(results))
