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
import uk.gov.hmrc.novavinsearchfrontend.views.html.NoVehicleFoundView

import scala.jdk.CollectionConverters.*

class NoVehicleFoundViewSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite:

  private val request = FakeRequest()
  private val view    = app.injector.instanceOf[NoVehicleFoundView]

  private val document =
    Jsoup.parse(view("0211551")(request, app.injector.instanceOf[MessagesApi].preferred(request)).body)

  private def mainParagraph(index: Int) = document.select("main p.govuk-body").eq(index)

  "NoVehicleFoundView" should:
    "have the page title" in:
      document.title shouldBe "No vehicle found - Notification of Vehicle Arrivals - GOV.UK"

    "have the heading" in:
      document.select("h1.govuk-heading-l").text shouldBe "No vehicle found"

    "show the searched VIN in bold" in:
      mainParagraph(0).text                  shouldBe "No vehicle found for the vehicle identification number 0211551."
      mainParagraph(0).select("strong").text shouldBe "0211551"

    "escape the searched VIN" in:
      val escaped = Jsoup.parse(view("<i>x</i>")(request, app.injector.instanceOf[MessagesApi].preferred(request)).body)
      escaped.select("main p.govuk-body strong").text shouldBe "<i>x</i>"
      escaped.select("main p.govuk-body i").size      shouldBe 0

    "list what the user can do next" in:
      mainParagraph(1).text                                                shouldBe "You can either:"
      document.select("main ul.govuk-list--bullet li").asScala.map(_.text) shouldBe Seq(
        "check the vehicle identification number and try again",
        "contact HMRC"
      )

    "have a Try again button that goes to the search page" in:
      val button = document.select("main a.govuk-button")

      button.text         shouldBe "Try again"
      button.attr("href") shouldBe "/nova-vin-search/search-vehicle"

    "have a back link" in:
      document.select("a.govuk-back-link").text shouldBe "Back"
