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
import play.api.test.FakeRequest
import uk.gov.hmrc.novavinsearchfrontend.models.{ResultsPage, Vehicle}
import uk.gov.hmrc.novavinsearchfrontend.views.html.VehicleDetailsView

import java.time.LocalDate

class VehicleDetailsViewSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite:

  private val request = FakeRequest()
  private val view    = app.injector.instanceOf[VehicleDetailsView]

  private val volvo =
    Vehicle(
      "VIN59999801234567",
      None,
      Some("Volvo"),
      Some("Sport 1.6TDi"),
      Some(11111),
      Some(LocalDate.of(2026, 1, 1)),
      Some(LocalDate.of(2026, 2, 14)),
      true
    )

  private def vehicles(count: Int) =
    (1 to count).map(number => Vehicle(f"VSTSMK97E13$number%05d", None, Some("Audi"), Some("A1"), Some(161), None, None, true))

  private def render(vehicles: Seq[Vehicle], page: Int = 1): Document =
    Jsoup.parse(view(ResultsPage(vehicles, page))(request, app.injector.instanceOf[MessagesApi].preferred(request)).body)

  private val document = render(Seq(volvo))

  private def card(document: Document, index: Int) = document.select(".govuk-summary-card").get(index)

  "VehicleDetailsView" should:

    "have the page title" in:
      document.title shouldBe "Vehicle details - Notification of Vehicle Arrivals - GOV.UK"

    "have the heading" in:
      document.select("h1.govuk-heading-l").text shouldBe "Vehicle details"

    "show the vehicle identification number as the card title" in:
      document.select(".govuk-summary-card__title").text shouldBe "Vehicle identification number: VIN59999801234567"

    "show the vehicle's details" in:
      document.select(".govuk-summary-list__key").eachText should contain theSameElementsInOrderAs
        Seq("Make", "Model", "Mileage", "Date of first registration", "Restriction date")
      document.select(".govuk-summary-list__value").eachText should contain theSameElementsInOrderAs
        Seq("Volvo", "Sport 1.6TDi", "11111", "01/01/2026", "14/02/2026")

    "leave out the restriction date when the vehicle has none" in:
      render(Seq(volvo.copy(restrictionDate = None))).select(".govuk-summary-list__key").eachText should not contain "Restriction date"

    "leave out the details the vehicle does not have" in:
      render(List(Vehicle("VIN59999801234567", None, None, None, None, None, None, true))).select(".govuk-summary-list__row") shouldBe empty

    "show a card for each vehicle" in:
      val twoVehicles = render(Seq(volvo, volvo.copy(vin = "VSTSMK97E1300112", make = Some("Audi"))))
      twoVehicles.select(".govuk-summary-card")                              should have size 2
      card(twoVehicles, 1).select(".govuk-summary-card__title").text       shouldBe "Vehicle identification number: VSTSMK97E1300112"
      card(twoVehicles, 1).select(".govuk-summary-list__value").first.text shouldBe "Audi"

    "have a record count but no pagination when there are 10 vehicles or fewer" in:
      val tenVehicles = render(vehicles(10))
      tenVehicles.select(".govuk-summary-card") should have size 10
      tenVehicles.select("h1 + p").text       shouldBe "Showing 1 to 10 of 10 records"
      tenVehicles.select(".govuk-pagination") shouldBe empty

    "show 10 vehicles on a page when there are more" in:
      val firstPage = render(vehicles(30))
      firstPage.select(".govuk-summary-card")                                      should have size 10
      card(firstPage, 0).select(".govuk-summary-card__title").text               shouldBe "Vehicle identification number: VSTSMK97E1300001"
      card(render(vehicles(30), 3), 9).select(".govuk-summary-card__title").text shouldBe "Vehicle identification number: VSTSMK97E1300030"

    "show which records are on the page after the heading" in:
      val showing = render(vehicles(25), 3).select("h1 + p.govuk-body")
      showing.text                                          shouldBe "Showing 21 to 25 of 25 records"
      showing.select("strong").eachText                       should contain theSameElementsInOrderAs Seq("21", "25", "25")
      render(vehicles(30)).select("h1 + p.govuk-body").text shouldBe "Showing 1 to 10 of 30 records"

    "put the page number in the title when there is more than one page" in:
      render(vehicles(30), 2).title shouldBe "Vehicle details (page 2 of 3) - Notification of Vehicle Arrivals - GOV.UK"

    "link to every page and mark the current one" in:
      val secondPage = render(vehicles(30), 2)
      secondPage.select(".govuk-pagination__item a").eachText         should contain theSameElementsInOrderAs Seq("1", "2", "3")
      secondPage.select(".govuk-pagination__item a").eachAttr("href") should contain theSameElementsInOrderAs
        Seq("/nova-vin-search/vehicle-found", "/nova-vin-search/vehicle-found?page=2", "/nova-vin-search/vehicle-found?page=3")
      secondPage.select(".govuk-pagination__item--current a").text           shouldBe "2"
      secondPage.select(".govuk-pagination__item a[aria-current=page]").text shouldBe "2"

    "link to the previous and next pages" in:
      val secondPage = render(vehicles(30), 2)
      secondPage.select(".govuk-pagination__prev a").attr("href") shouldBe "/nova-vin-search/vehicle-found"
      secondPage.select(".govuk-pagination__next a").attr("href") shouldBe "/nova-vin-search/vehicle-found?page=3"

    "have no previous link on the first page and no next link on the last" in:
      render(vehicles(30), 1).select(".govuk-pagination__prev") shouldBe empty
      render(vehicles(30), 3).select(".govuk-pagination__next") shouldBe empty

    "link to search for another vehicle" in:
      val link = document.select("main p.govuk-body > a.govuk-link")
      link.text         shouldBe "Search for another vehicle"
      link.attr("href") shouldBe "/nova-vin-search/search-vehicle"

    "have a back link" in:
      document.select("a.govuk-back-link").text shouldBe "Back"
