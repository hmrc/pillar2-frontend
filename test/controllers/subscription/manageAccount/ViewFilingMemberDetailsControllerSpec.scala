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

package controllers.subscription.manageAccount

import base.SpecBase
import models.UserAnswers
import models.subscription.FilingMemberDetails
import org.mockito.ArgumentMatchers.any
import play.api.inject.bind
import play.api.test.FakeRequest
import uk.gov.hmrc.http.HttpVerbs.GET
import org.mockito.Mockito.when
import repositories.SessionRepository
import play.api.test.Helpers.*

import scala.concurrent.Future

class ViewFilingMemberDetailsControllerSpec extends SpecBase {

  private val filingMember = FilingMemberDetails(
    safeId = "XL6967739016188",
    customerIdentification1 = Some("1234Z678"),
    customerIdentification2 = Some("1234567Y"),
    organisationName = "Domestic Operations Ltd"
  )

  private val upeMessage  = "The Ultimate Parent Entity is the default filing member."
  private val nfmOnlyText = "is now the default filing member"

  private def pageFor(details: Option[FilingMemberDetails]): String = {
    when(mockSessionRepository.get(any())).thenReturn(Future.successful(Some(emptyUserAnswers)))

    val application = applicationBuilder(
      userAnswers = Some(emptyUserAnswers),
      subscriptionLocalData = Some(emptySubscriptionLocalData.copy(filingMemberDetails = details))
    ).overrides(bind[SessionRepository].toInstance(mockSessionRepository)).build()

    running(application) {
      val request = FakeRequest(GET, controllers.subscription.manageAccount.routes.ViewFilingMemberDetailsController.onPageLoad().url)
      val result  = route(application, request).value

      status(result) mustEqual OK
      contentAsString(result)
    }
  }

  "viewFilingMemberDetailsController" when {
    "OnPageLoad" must {

      "show the NFM name when there is a filing member" in {
        val page = pageFor(Some(filingMember))

        page must include("Domestic Operations Ltd")
        page must include(nfmOnlyText)
        page must not include upeMessage
      }

      "show the UPE dafault message when there is no filing member" in {
        val page = pageFor(None)

        page must not include "Domestic Operations Ltd"
        page must not include nfmOnlyText
        page must include(upeMessage)
      }

      "redirect to journey recovery when there are no user answers" in {
        when(mockSessionRepository.get(any())).thenReturn(Future.successful(None))

        val application = applicationBuilder(subscriptionLocalData = Some(emptySubscriptionLocalData))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(GET, controllers.subscription.manageAccount.routes.ViewFilingMemberDetailsController.onPageLoad().url)
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

        }
      }
    }
  }
}
