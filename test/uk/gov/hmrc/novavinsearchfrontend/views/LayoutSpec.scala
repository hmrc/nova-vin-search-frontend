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

package uk.gov.hmrc.novavinsearchfrontend.views

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.i18n.MessagesApi
import play.api.mvc.RequestHeader
import play.api.test.FakeRequest
import play.twirl.api.Html
import uk.gov.hmrc.http.SessionKeys
import uk.gov.hmrc.novavinsearchfrontend.config.AppConfig
import uk.gov.hmrc.novavinsearchfrontend.controllers.routes
import uk.gov.hmrc.novavinsearchfrontend.views.html.Layout

import java.net.URLEncoder

class LayoutSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite:

  private val layout      = app.injector.instanceOf[Layout]
  private val appConfig   = app.injector.instanceOf[AppConfig]
  private val messagesApi = app.injector.instanceOf[MessagesApi]

  private def render(request: RequestHeader): Document =
    Jsoup.parse(layout(pageTitle = Some("Title"))(Html("content"))(request, messagesApi.preferred(request)).body)

  private val signedOutDocument = render(FakeRequest())
  private val signedInDocument  = render(FakeRequest().withSession(SessionKeys.authToken -> "Bearer token"))

  "Layout" should:
    "link the service name to the search page" in:
      val link = signedOutDocument.select(".govuk-service-navigation__service-name a")

      link.text         shouldBe "Notification of Vehicle Arrivals"
      link.attr("href") shouldBe "/nova-vin-search/search-vehicle"

    "offer Welsh in the service navigation" in:
      val link = signedOutDocument.select(".govuk-service-navigation .hmrc-service-navigation-language-select a")

      link.attr("href") shouldBe "/nova-vin-search/hmrc-frontend/language/cy"

    "show the alpha banner" in:
      signedOutDocument.select(".govuk-phase-banner__content__tag").text shouldBe "Alpha"

    "link the alpha banner to the feedback form for this service" in:
      val feedbackUrl = signedOutDocument.select(".govuk-phase-banner a").attr("href")

      feedbackUrl should include("/contact/beta-feedback")
      feedbackUrl should include("service=nova-vin-search-frontend")

  "Layout when the user is signed in" should:
    val signOutUrl = signedInDocument.select("a.hmrc-sign-out-nav__link").attr("href")

    "let the user sign out" in:
      signedInDocument.select("a.hmrc-sign-out-nav__link").text shouldBe "Sign out"
      signOutUrl                                                shouldBe appConfig.signOutUrl

    "return the user to the signed out page after signing out" in:
      signOutUrl should endWith(URLEncoder.encode(routes.SignedOutController.onPageLoad.url, "UTF-8"))

    "warn the user before they time out" in:
      val dialog = signedInDocument.select("meta[name=hmrc-timeout-dialog]")

      dialog.attr("data-timeout")        shouldBe "900"
      dialog.attr("data-countdown")      shouldBe "120"
      dialog.attr("data-keep-alive-url") shouldBe "/nova-vin-search/hmrc-frontend/keep-alive"
      dialog.attr("data-sign-out-url")   shouldBe appConfig.signOutUrl

  "Layout when the user is signed out" should:
    "not offer sign out" in:
      signedOutDocument.select(".hmrc-sign-out-nav") shouldBe empty

    "not warn about timing out" in:
      signedOutDocument.select("meta[name=hmrc-timeout-dialog]") shouldBe empty
