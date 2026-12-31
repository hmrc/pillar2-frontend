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

package views

import base.ViewSpecBase
import models.subscription.{ContactDetailsType, UpeCorrespAddressDetails, UpeDetails}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import views.html.UpeDetailsView

import java.time.LocalDate

class UpeDetailsViewSpec extends ViewSpecBase {

  lazy val page: UpeDetailsView = inject[UpeDetailsView]

  private val upeDetails =
    UpeDetails(
      safeId = None,
      customerIdentification1 = None,
      customerIdentification2 = None,
      organisationName = "Test Ultimate Parent Entity",
      registrationDate = LocalDate.of(2025, 4, 1),
      domesticOnly = false,
      filingMember = true
    )

  private val addressDetails =
    UpeCorrespAddressDetails(
      addressLine1 = "10 Test Street",
      addressLine2 = Some("Test Area"),
      addressLine3 = Some("Test Town"),
      addressLine4 = None,
      postCode = Some("AB1 2CD"),
      countryCode = "GB"
    )

  private val contactDetails =
    ContactDetailsType(
      name = "Test Contact",
      phone = Some("01234567890"),
      emailAddress = "test@example.com"
    )

  private def renderedPage(
    contact:          ContactDetailsType = contactDetails,
    isAgent:          Boolean = false,
    organisationName: Option[String] = None,
    plrReference:     String = "XMPLR0123456789"
  ): Document =
    Jsoup.parse(
      page(
        upeDetails,
        addressDetails,
        contact,
        isAgent,
        organisationName,
        plrReference
      )(request, appConfig, messages).toString()
    )

  "UpeDetailsView" should {

    "display the correct page title and heading" in {
      val document = renderedPage()

      document.title() must include(messages("upeDetails.title"))
      document.select("h1").text() mustBe messages("upeDetails.title")
    }

    "display the UPE organisation name" in {
      renderedPage().text() must include("Test Ultimate Parent Entity")
    }

    "display the group name and Pillar 2 ID together when the user is an agent" in {
      val document = renderedPage(
        isAgent = true,
        organisationName = Some("International Organisation Inc."),
        plrReference = "XEPLR9999999995"
      )

      val groupHeader = document.select("h2.hmrc-caption-m")

      groupHeader.size() mustBe 1
      groupHeader.text() mustBe
        s"${messages("homepage.group")}: International Organisation Inc. ${messages("homepage.id")}: XEPLR9999999995"
    }

    "not display the group name and Pillar 2 ID when the user is not an agent" in {
      val document = renderedPage()

      document.select("h2.hmrc-caption-m").size() mustBe 0
    }

    "display the UPE address details" in {
      val document = renderedPage()

      document.text() must include("10 Test Street")
      document.text() must include("Test Area")
      document.text() must include("Test Town")
      document.text() must include("AB1 2CD")
      document.text() must include("United Kingdom")
      document.text() must not include "GB"
    }

    "display the UPE email address" in {
      renderedPage().text() must include("test@example.com")
    }

    "display the UPE telephone number" in {
      renderedPage().text() must include("01234567890")
    }

    "display not provided when the telephone number is missing" in {
      val contactWithoutPhone =
        contactDetails.copy(phone = None)

      renderedPage(contactWithoutPhone).text() must include(
        messages("upeDetails.notProvided")
      )
    }

    "display the incorrect details guidance with the mailbox email as a link" in {
      val document = renderedPage()

      val mailboxLink =
        document.select(s"a[href='mailto:${appConfig.pillar2mailbox}']")

      mailboxLink.size() mustBe 1
      mailboxLink.text() mustBe appConfig.pillar2mailbox

      document.text() must include(
        s"If any of the details shown are incorrect, email the Pillar 2 team at ${appConfig.pillar2mailbox}."
      )
    }

    "display the back link" in {
      renderedPage().select(".govuk-back-link").size() mustBe 1
    }
  }
}
