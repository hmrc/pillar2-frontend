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

package views.paymenthistory

import base.ViewSpecBase
import controllers.routes
import org.jsoup.Jsoup
import org.jsoup.nodes.{Document, Element}
import org.jsoup.select.Elements
import uk.gov.hmrc.govukfrontend.views.Aliases.*
import uk.gov.hmrc.govukfrontend.views.viewmodels.table.Table
import views.behaviours.ViewScenario
import views.html.paymenthistory.TransactionHistoryView
import views.paymenthistory.TransactionHistoryViewSpec.{orgName, plrRef}

import scala.jdk.CollectionConverters.*

class TransactionHistoryViewSpec extends ViewSpecBase {

  lazy val table: Table = Table(
    List(
      List(TableRow(Text("1 July 2024")), TableRow(Text("Payment")), TableRow(Text("£-5000.00")), TableRow(Text("£0.00"))),
      List(TableRow(Text("11 July 2024")), TableRow(Text("Repayment")), TableRow(Text("£0.00")), TableRow(Text("£-3000.00"))),
      List(TableRow(Text("21 July 2024")), TableRow(Text("Repayment interest")), TableRow(Text("£0.00")), TableRow(Text("£-250.00")))
    ),
    head = Some(
      Seq(
        HeadCell(Text("Date")),
        HeadCell(Text("Description")),
        HeadCell(Text("You paid HMRC")),
        HeadCell(Text("HMRC paid you"))
      )
    ),
    caption = Some("Transactions"),
    captionClasses = "govuk-table__caption--m"
  )

  lazy val pagination: Some[Pagination] = Some(
    Pagination(
      items = Some(
        Vector(
          PaginationItem(
            href = controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(1)).url,
            number = Some("1"),
            current = Some(true)
          ),
          PaginationItem(
            href = controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(2)).url,
            number = Some("2"),
            current = Some(false)
          ),
          PaginationItem(
            href = controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(3)).url,
            number = Some("3"),
            current = Some(false)
          ),
          PaginationItem(
            href = controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(4)).url,
            number = Some("4"),
            current = Some(false)
          )
        )
      ),
      previous = None,
      next = Some(
        PaginationLink(
          href = controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(2)).url,
          text = Some("Next")
        )
      )
    )
  )

  lazy val page:      TransactionHistoryView = inject[TransactionHistoryView]
  lazy val groupView: Document               =
    Jsoup.parse(page(orgName, plrRef, 500, table, pagination, isAgent = false)(request, appConfig, messages).toString())
  lazy val agentView: Document =
    Jsoup.parse(page(orgName, plrRef, 500, table, pagination, isAgent = true)(request, appConfig, messages).toString())
  lazy val pageTitle:           String   = "Transaction history"
  lazy val groupViewParagraphs: Elements = groupView.getElementsByClass("govuk-body")
  lazy val agentViewParagraphs: Elements = agentView.getElementsByClass("govuk-body")
  lazy val viewLinks:           Elements = groupView.getElementsByTag("a")

  "Transaction History View" should {

    "have a title" in {
      groupView.title() mustBe s"$pageTitle - Report Pillar 2 Top-up Taxes - GOV.UK"
    }

    "have a unique H1 heading" in {
      val h1Elements: Elements = groupView.getElementsByTag("h1")
      h1Elements.size() mustBe 1
      h1Elements.text() mustBe pageTitle
    }

    "have a banner with a link to the Homepage" in {
      val serviceNameGroup: Elements = groupView.select(".govuk-service-navigation__service-name > .govuk-service-navigation__link")

      serviceNameGroup.size() mustBe 1
      serviceNameGroup.text() mustBe "Report Pillar 2 Top-up Taxes"
      serviceNameGroup.attr("href") mustBe routes.HomepageController.onPageLoad().url

      val serviceNameAgent: Elements = agentView.select(".govuk-service-navigation__service-name > .govuk-service-navigation__link")

      serviceNameAgent.size() mustBe 1
      serviceNameAgent.text() mustBe "Report Pillar 2 Top-up Taxes"
      serviceNameAgent.attr("href") mustBe routes.HomepageController.onPageLoad().url
    }

    "have correct text for agents at the top of the page" in {
      val caption: Element = agentView.select("h2.hmrc-caption-m").first()
      caption.text mustBe s"Group: $orgName ID: $plrRef"
      caption.hasClass("govuk-caption-m") mustBe true
      caption.hasClass("hmrc-caption-m") mustBe true
    }

    "have correct paragraphs for a group" in {
      groupViewParagraphs.get(0).text() mustBe "Details of payments made to and by your group for the last 7 years to today's date." +
        " You'll also find the total of any amounts remaining unallocated."
      groupViewParagraphs.get(1).text() mustBe "It may take up to 5 working days for transactions to appear."
    }

    "have correct paragraphs for an agent" in {
      agentViewParagraphs.get(0).text() mustBe "Details of payments made to and by the group for the last 7 years to today's date." +
        " You'll also find the total of any amounts remaining unallocated."
      agentViewParagraphs.get(1).text() mustBe "It may take up to 5 working days for transactions to appear."
    }

    "have the correct unallocated payment amount shown" in {
      val h2Elements: Elements = groupView.getElementsByTag("h2")
      h2Elements.get(0).text() mustBe "Unallocated amount: £500"
      groupViewParagraphs
        .get(2)
        .text() mustBe "Unallocated amounts are payments received that have not been allocated to a charge yet." +
        " If you have made a payment for an existing charge this will usually update over night and you will see it appear in the transaction details."
    }

    "display a correct html details section" in {
      groupView
        .getElementsByClass("govuk-details")
        .first()
        .getElementsByClass("govuk-details__summary-text")
        .text() mustBe "Charge description abbreviations"

      val items =
        groupView
          .getElementsByClass("govuk-details__text")
          .first()
          .getElementsByClass("govuk-list")
          .first()
          .getElementsByTag("li")
          .eachText()
          .asScala
          .toList

      items mustBe List(
        "UKTR - UK Tax Return",
        "DTT - Domestic Top-up Tax",
        "MTT - Multinational Top-up Tax",
        "IIR - Income Inclusion Rule",
        "UTPR - Undertaxed Profit Rule",
        "ORN/GIR - Overseas Return Notification or GloBE Information Return",
        "GAAR - General Anti Abuse Rule penalty"
      )
    }

    "have a table" in {
      val tableElements: Elements = groupView.select("table.govuk-table")
      tableElements.size() mustBe 1

      val caption: Element = tableElements.first().getElementsByClass("govuk-table__caption--m").first()
      caption.text() mustBe "Transactions"

      val tableHead: Elements = tableElements.first().getElementsByClass("govuk-table__head")
      val tableHeadColumns = tableHead.first().getElementsByClass("govuk-table__header")

      tableHead.size() mustBe 1
      tableHeadColumns.get(0).text mustBe "Date"
      tableHeadColumns.get(1).text mustBe "Description"
      tableHeadColumns.get(2).text mustBe "You paid HMRC"
      tableHeadColumns.get(3).text mustBe "HMRC paid you"

      val tableBodyRows: Elements = tableElements.first().getElementsByClass("govuk-table__body").first().getElementsByClass("govuk-table__row")
      tableBodyRows.size() mustBe 3

      val firstRowCells:  Elements = tableBodyRows.get(0).getElementsByClass("govuk-table__cell")
      val secondRowCells: Elements = tableBodyRows.get(1).getElementsByClass("govuk-table__cell")
      val thirdRowCells:  Elements = tableBodyRows.get(2).getElementsByClass("govuk-table__cell")

      firstRowCells.get(0).text() mustBe "1 July 2024"
      firstRowCells.get(1).text() mustBe "Payment"
      firstRowCells.get(2).text() mustBe "£-5000.00"
      firstRowCells.get(3).text() mustBe "£0.00"

      secondRowCells.get(0).text() mustBe "11 July 2024"
      secondRowCells.get(1).text() mustBe "Repayment"
      secondRowCells.get(2).text() mustBe "£0.00"
      secondRowCells.get(3).text() mustBe "£-3000.00"

      thirdRowCells.get(0).text() mustBe "21 July 2024"
      thirdRowCells.get(1).text() mustBe "Repayment interest"
      thirdRowCells.get(2).text() mustBe "£0.00"
      thirdRowCells.get(3).text() mustBe "£-250.00"
    }

    "wrap the table with a labelled scrollable region" in {
      val wrapper = groupView.selectFirst(".table-scroll-wrapper")

      wrapper.attr("role") mustBe "region"
      wrapper.attr("tabindex") mustBe "0"
      wrapper.attr("aria-label") mustBe "Transactions table"
    }

    "have pagination" in {
      val paginationLinks: Elements = groupView.getElementsByClass("govuk-link govuk-pagination__link")

      paginationLinks.get(0).text mustBe "1"
      paginationLinks.get(0).attr("href") mustBe
        controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(1)).url
      paginationLinks.get(1).text mustBe "2"
      paginationLinks.get(1).attr("href") mustBe
        controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(2)).url
      paginationLinks.get(2).text mustBe "3"
      paginationLinks.get(2).attr("href") mustBe
        controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(3)).url
      paginationLinks.get(3).text mustBe "4"
      paginationLinks.get(3).attr("href") mustBe
        controllers.routes.TransactionHistoryController.onPageLoadTransactionHistory(page = Some(4)).url
    }

    "have an 'Outstanding payments' heading" in {
      val h2Elements: Elements = groupView.getElementsByTag("h2")
      h2Elements.get(1).text() mustBe "Outstanding payments"
    }

    "show the correct transaction history description" in {
      groupViewParagraphs.get(3).text mustBe "Find full details of any payments due, including penalties and interest."
    }

    "show the correct outstanding payments link" in {
      val outstandingPaymentsLink = viewLinks.select(":matchesOwn(View outstanding payments)").first()
      outstandingPaymentsLink.attr("href") mustBe controllers.payments.routes.OutstandingPaymentsController.onPageLoad.url
    }

    val viewScenarios: Seq[ViewScenario] =
      Seq(
        ViewScenario("groupView", groupView),
        ViewScenario("agentView", agentView)
      )

    behaveLikeAccessiblePage(viewScenarios)
  }
}

object TransactionHistoryViewSpec {
  val orgName: String = "Company Inc"

  val plrRef: String = "somePillar2Ref"
}
