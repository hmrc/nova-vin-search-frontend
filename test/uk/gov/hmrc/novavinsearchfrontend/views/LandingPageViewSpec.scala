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
import play.api.data.Form
import play.api.i18n.MessagesApi
import play.api.test.CSRFTokenHelper.*
import play.api.test.FakeRequest
import uk.gov.hmrc.novavinsearchfrontend.forms.VinSearchFormProvider
import uk.gov.hmrc.novavinsearchfrontend.views.html.LandingPageView

class LandingPageViewSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite:

  private val request = FakeRequest().withCSRFToken
  private val view    = app.injector.instanceOf[LandingPageView]
  private val form    = VinSearchFormProvider()()

  private def render(form: Form[String], agentName: Option[String] = None): Document =
    Jsoup.parse(view(form, agentName)(request, app.injector.instanceOf[MessagesApi].preferred(request)).body)

  private val document = render(form)

  "LandingPageView" should:

    "have the page title" in:
      document.title shouldBe "Search for vehicle - Notification of Vehicle Arrivals - GOV.UK"

    "have the heading" in:
      document.select("h1.govuk-heading-l").text shouldBe "Search for vehicle"

    "show the agent's name above the heading" in:
      render(form, Some("Chris Williams")).select("span.govuk-caption-l").text shouldBe "Chris Williams"

    "have no caption when there is no agent name" in:
      document.select("span.govuk-caption-l") shouldBe empty

    "explain what the vehicle identification number is" in:
      document.select("main p.govuk-body").first.text shouldBe
        "Use the vehicle identification number (VIN) to search for a vehicle. VIN is also known as the chassis or frame number. It can be up to 17 characters long. If it includes:"

    "list the characters to replace" in:
      document.select("main ul.govuk-list--bullet li").eachText should contain theSameElementsInOrderAs Seq(
        "O or Q, replace them with 0 (zero)",
        "I, replace it with 1 (one)"
      )

    "give an example" in:
      document.select("main p.govuk-body").get(1).text shouldBe "For example, 1ABCD2E03FG456789"

    "have the vehicle identification number field with its label and hint" in:
      document.select("label[for=value]").text    shouldBe "Enter the vehicle identification number"
      document.select("#value-hint").text         shouldBe "Enter the last 7 characters. If it’s less than 7 characters, enter the full number"
      document.select("input#value").attr("name") shouldBe "value"

    "have the search button posting to the search page" in:
      document.select("button.govuk-button").text shouldBe "Search"
      document.select("form").attr("action")      shouldBe "/nova-vin-search/search-vehicle"
      document.select("form").attr("method")      shouldBe "POST"

    "have a back link" in:
      document.select("a.govuk-back-link").text shouldBe "Back"

    "show the error in the title, the error summary and next to the field" in:
      val withError = render(form.bind(Map("value" -> "AB-123")))
      withError.title                                         shouldBe "Error: Search for vehicle - Notification of Vehicle Arrivals - GOV.UK"
      withError.select(".govuk-error-summary a").text         shouldBe "Enter the vehicle identification number in the correct format"
      withError.select(".govuk-error-summary a").attr("href") shouldBe "#value"
      withError.select("#value-error").text                     should include("Enter the vehicle identification number in the correct format")
      withError.select("input#value").attr("value")           shouldBe "AB-123"
