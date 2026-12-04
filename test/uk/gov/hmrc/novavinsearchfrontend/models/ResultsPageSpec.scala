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

package uk.gov.hmrc.novavinsearchfrontend.models

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class ResultsPageSpec extends AnyWordSpec with Matchers:

  private val results = 1 to 25

  "ResultsPage" should:

    "hold the first 10 results on page 1" in:
      val page = ResultsPage(results, 1)
      page.items shouldBe (1 to 10)
      page.from  shouldBe 1
      page.to    shouldBe 10

    "hold the remaining results on the last page" in:
      val page = ResultsPage(results, 3)
      page.items shouldBe (21 to 25)
      page.from  shouldBe 21
      page.to    shouldBe 25

    "count the results and the pages" in:
      ResultsPage(results, 1).total   shouldBe 25
      ResultsPage(results, 1).pages   shouldBe 3
      ResultsPage(1 to 10, 1).pages   shouldBe 1
      ResultsPage(1 to 11, 1).pages   shouldBe 2
      ResultsPage(Seq.empty, 1).pages shouldBe 0
