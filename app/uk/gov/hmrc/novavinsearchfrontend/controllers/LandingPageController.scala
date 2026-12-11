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

import play.api.data.Form
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.novavinsearchfrontend.connectors.{ActiveMqProxyConnector, RdsDatacacheProxyConnector}
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.{AllowlistAction, OgdIdentifierAction}
import uk.gov.hmrc.novavinsearchfrontend.forms.VinSearchFormProvider
import uk.gov.hmrc.novavinsearchfrontend.models.SessionKeys
import uk.gov.hmrc.novavinsearchfrontend.views.html.LandingPageView
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendController

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class LandingPageController @Inject() (
  controllerComponents: MessagesControllerComponents,
  identify: OgdIdentifierAction,
  allowlist: AllowlistAction,
  formProvider: VinSearchFormProvider,
  rdsDatacacheProxyConnector: RdsDatacacheProxyConnector,
  activeMqProxyConnector: ActiveMqProxyConnector,
  view: LandingPageView
)(using ExecutionContext)
    extends FrontendController(controllerComponents)
    with I18nSupport:

  private val form: Form[String] = formProvider()

  val onPageLoad: Action[AnyContent] =
    (identify andThen allowlist):
      implicit request => Ok(view(form, request.agentName))

  val onSubmit: Action[AnyContent] =
    (identify andThen allowlist).async:
      implicit request =>
        form
          .bindFromRequest()
          .fold(
            formWithErrors => Future.successful(BadRequest(view(formWithErrors, request.agentName))),
            vin =>
              for
                vehicles <- rdsDatacacheProxyConnector.vehicles(vin)
                _        <-
                  vehicles.foldLeft(Future.unit)((previous, vehicle) => previous.flatMap(_ => activeMqProxyConnector.sendVehicleSearchLog(vehicle)))
              yield
                val nextPage =
                  if vehicles.exists(_.secured) then routes.VehicleDetailsController.onPageLoad()
                  else routes.NoVehicleFoundController.onPageLoad
                Redirect(nextPage).addingToSession(SessionKeys.searchedVin -> vin)
          )
