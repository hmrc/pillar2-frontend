/*
 * Copyright 2024 HM Revenue & Customs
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

package views

import base.ViewSpecBase
import models.subscription.FilingMemberDetails
import views.html.FilingMembersDetailsView
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

class FilingMemberDetailsViewSpec extends ViewSpecBase {

  lazy val page:      FilingMembersDetailsView = inject[FilingMembersDetailsView]
  lazy val pageTitle: String                   = "View filing member details"

  private val filingMember = FilingMemberDetails(
    safeId = "XL6967739016188",
    customerIdentification1 = Some("1234Z678"),
    customerIdentification2 = Some("1234567Y"),
    organisationName = "Domestic Operations Ltd"
  )
  private val upeMessage = "The Ultimate Parent Entity is the default filing member."
  private val replaceUrl = "https://www.gov.uk/guidance/replace-the-filing-member-for-a-pillar-2-top-up-taxes-account"

  private def viewFor(details: Option[FilingMemberDetails], isAgent: Boolean = false): Document =
    Jsoup.parse(page(details, isAgent, Some("Test Group"), Some("XMPLR0012345678"))(request, appConfig, messages).toString)

  "View Filing Member Details View" when {
    "there is a filing member" must {
      lazy val view = viewFor(Some(filingMember))
      "have a title" in {
        view.title() mustBe s"$pageTitle - Report Pillar 2 Top-up Taxes - GOV.UK"
      }
      "have a unique H1 heading" in {
        view.getElementsByTag("h1").size() mustBe 1
        view.getElementsByTag("h1").text() mustBe pageTitle
      }
      "show the filing member name" in {
        view.text() must include("Domestic Operations Ltd")
        view.text() must not include upeMessage
      }
      "have the replace and email links" in {
        view.select(s"a[href=$replaceUrl]").size() mustBe 1
        view.select(s"a[href=mailto:${appConfig.pillar2mailbox}]").size() mustBe 1
      }
      "not show the agent caption" in {
        view.select(".govuk-caption-m").size() mustBe 0
      }
    }
    "there is no filing member" must {
      "show the UPE default message" in {
        val view = viewFor(None)
        view.text() must include(upeMessage)
        view.text() must not include "Domestic Operations Ltd"
      }
    }
    "the user is an agent" must {
      "show the client name and reference" in {
        val caption = viewFor(Some(filingMember), isAgent = true).select(".govuk-caption-m").text()
        caption must include("Test Group")
        caption must include("XMPLR0012345678")
      }
    }
  }
}
