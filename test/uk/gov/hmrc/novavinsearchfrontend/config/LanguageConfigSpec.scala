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

package uk.gov.hmrc.novavinsearchfrontend.config

import org.scalatest.OptionValues
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.test.FakeRequest
import play.api.test.Helpers.*

class LanguageConfigSpec extends AnyWordSpec with Matchers with OptionValues with GuiceOneAppPerSuite:

  "the language toggle" should:
    "switch the user to Welsh and return them to the page they were on" in:
      val request = FakeRequest(GET, "/nova-vin-search/hmrc-frontend/language/cy")
        .withHeaders(REFERER -> "http://localhost:10304/nova-vin-search/search-vehicle")
      val result = route(app, request).value

      status(result)                               shouldBe SEE_OTHER
      redirectLocation(result)                     shouldBe Some("/nova-vin-search/search-vehicle")
      cookies(result).get("PLAY_LANG").value.value shouldBe "cy"
