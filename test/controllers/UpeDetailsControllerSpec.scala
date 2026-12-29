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

package controllers

import base.SpecBase
import models.*
import models.subscription.*
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, verify, when}
import pages.AgentClientPillar2ReferencePage
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.{ReferenceNumberService, SubscriptionService}
import uk.gov.hmrc.auth.core.Enrolment
import uk.gov.hmrc.http.HeaderCarrier

import java.time.LocalDate
import scala.concurrent.Future

class UpeDetailsControllerSpec extends SpecBase {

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

  private val subscriptionData =
    SubscriptionDataDisplay(
      formBundleNumber = "123456789012",
      upeDetails = upeDetails,
      upeCorrespAddressDetails = addressDetails,
      primaryContactDetails = contactDetails,
      secondaryContactDetails = None,
      filingMemberDetails = None,
      accountingPeriod = None,
      accountStatus = None
    )

  private val referenceNumber = testPillar2Id

  private def buildApplication(
    enrolments: Set[Enrolment] = pillar2OrganisationEnrolment.enrolments
  ) =
    applicationBuilder(enrolments = enrolments)
      .overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[SubscriptionService].toInstance(mockSubscriptionService),
        bind[ReferenceNumberService].toInstance(mockReferenceNumberService)
      )
      .build()

  private def setUpSession(): Unit =
    when(mockSessionRepository.get(any()))
      .thenReturn(Future.successful(Some(emptyUserAnswers)))

  private def setUpSubscription(): Unit =
    when(
      mockSubscriptionService.readSubscription(
        eqTo(referenceNumber)
      )(using any[HeaderCarrier])
    ).thenReturn(Future.successful(subscriptionData))

  private def setUpReferenceNumber(): Unit =
    when(mockReferenceNumberService.get(any(), any()))
      .thenReturn(Some(referenceNumber))

  "UpeDetailsController" should {

    "return OK and display the UPE details when a reference number is available from enrolments" in {
      setUpSession()
      setUpSubscription()

      when(mockReferenceNumberService.get(any(), any()))
        .thenReturn(Some(referenceNumber))

      val application = buildApplication()

      running(application) {
        val result = route(
          application,
          FakeRequest(GET, routes.UpeDetailsController.onPageLoad().url)
        ).value

        status(result) mustBe OK
        contentAsString(result) must include("Test Ultimate Parent Entity")
        contentAsString(result) must include("10 Test Street")
        contentAsString(result) must include("test@example.com")
        contentAsString(result) must include("01234567890")

        verify(mockSubscriptionService)
          .readSubscription(eqTo(referenceNumber))(using any[HeaderCarrier])
      }
    }

    "use the reference number stored in the session before checking the enrolments" in {
      val userAnswers =
        emptyUserAnswers
          .set(AgentClientPillar2ReferencePage, referenceNumber)
          .toOption
          .get

      when(mockSessionRepository.get(any()))
        .thenReturn(Future.successful(Some(userAnswers)))

      setUpSubscription()

      val application = buildApplication()

      running(application) {
        val result = route(
          application,
          FakeRequest(GET, routes.UpeDetailsController.onPageLoad().url)
        ).value

        status(result) mustBe OK

        verify(mockSubscriptionService).readSubscription(eqTo(referenceNumber))(using any[HeaderCarrier])
        verify(mockReferenceNumberService, never()).get(any(), any())
      }
    }

    "redirect to journey recovery when no reference number is available" in {
      when(mockSessionRepository.get(any()))
        .thenReturn(Future.successful(Some(emptyUserAnswers)))

      when(mockReferenceNumberService.get(any(), any()))
        .thenReturn(None)

      val application = buildApplication(enrolments = Set.empty)

      running(application) {
        val result = route(
          application,
          FakeRequest(GET, routes.UpeDetailsController.onPageLoad().url)
        ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result) mustBe Some(
          routes.JourneyRecoveryController.onPageLoad().url
        )

        verify(mockSubscriptionService, never()).readSubscription(any())(using any[HeaderCarrier])
      }
    }

    "redirect to journey recovery when the subscription is not found" in {
      setUpSession()
      when(mockReferenceNumberService.get(any(), any()))
        .thenReturn(Some(referenceNumber))
      when(mockSubscriptionService.readSubscription(eqTo(referenceNumber))(using any[HeaderCarrier]))
        .thenReturn(Future.failed(NoResultFound))

      val application = buildApplication()

      running(application) {
        val result = route(
          application,
          FakeRequest(GET, routes.UpeDetailsController.onPageLoad().url)
        ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result) mustBe Some(
          routes.JourneyRecoveryController.onPageLoad().url
        )
      }
    }

    "redirect to registration in progress when the subscription is unprocessable" in {
      setUpSession()
      setUpReferenceNumber()

      when(mockSubscriptionService.readSubscription(eqTo(referenceNumber))(using any[HeaderCarrier]))
        .thenReturn(Future.failed(UnprocessableEntityError))

      val application = buildApplication()

      running(application) {
        val result = route(
          application,
          FakeRequest(GET, routes.UpeDetailsController.onPageLoad().url)
        ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result) mustBe Some(
          routes.RegistrationInProgressController.onPageLoad(referenceNumber).url
        )
      }
    }
  }
}
