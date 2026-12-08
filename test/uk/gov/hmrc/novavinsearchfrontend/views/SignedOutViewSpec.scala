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
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.i18n.MessagesApi
import play.api.test.FakeRequest
import uk.gov.hmrc.novavinsearchfrontend.views.html.SignedOutView

class SignedOutViewSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite:

  private val request = FakeRequest()
  private val view    = app.injector.instanceOf[SignedOutView]

  private val document =
    Jsoup.parse(view()(request, app.injector.instanceOf[MessagesApi].preferred(request)).body)

  "SignedOutView" should:
    "have the page title" in:
      document.title shouldBe "For your security, we signed you out - Notification of Vehicle Arrivals - GOV.UK"

    "have the heading" in:
      document.select("h1.govuk-heading-l").text shouldBe "For your security, we signed you out"

    "have a Sign in button that goes to the search page" in:
      val button = document.select("main a.govuk-button")

      button.text         shouldBe "Sign in"
      button.attr("href") shouldBe "/nova-vin-search/search-vehicle"

    "have a back link" in:
      document.select("a.govuk-back-link").text shouldBe "Back"
