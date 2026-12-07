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
import uk.gov.hmrc.novavinsearchfrontend.controllers.actions.{AllowlistAction, OgdIdentifierAction}
import uk.gov.hmrc.novavinsearchfrontend.models.SessionKeys
import uk.gov.hmrc.novavinsearchfrontend.views.html.NoVehicleFoundView
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendController

import javax.inject.{Inject, Singleton}

@Singleton
class NoVehicleFoundController @Inject() (
  controllerComponents: MessagesControllerComponents,
  identify: OgdIdentifierAction,
  allowlist: AllowlistAction,
  view: NoVehicleFoundView
) extends FrontendController(controllerComponents)
    with I18nSupport:

  val onPageLoad: Action[AnyContent] =
    (identify andThen allowlist):
      implicit request =>
        request.session.get(SessionKeys.searchedVin) match
          case Some(vin) => Ok(view(vin))
          case None      => Redirect(routes.LandingPageController.onPageLoad)
