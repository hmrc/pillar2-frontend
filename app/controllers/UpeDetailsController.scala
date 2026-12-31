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

import cats.data.OptionT
import config.FrontendAppConfig
import controllers.actions.{DataRetrievalAction, IdentifierAction}
import models.*
import models.requests.OptionalDataRequest
import pages.*
import play.api.i18n.I18nSupport
import play.api.mvc.*
import repositories.SessionRepository
import services.*
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.UpeDetailsView

import javax.inject.{Inject, Named}
import scala.concurrent.{ExecutionContext, Future}

class UpeDetailsController @Inject() (
  @Named("EnrolmentIdentifier") identify: IdentifierAction,
  getData:                                DataRetrievalAction,
  subscriptionService:                    SubscriptionService,
  val controllerComponents:               MessagesControllerComponents,
  upeDetailsView:                         UpeDetailsView,
  referenceNumberService:                 ReferenceNumberService,
  sessionRepository:                      SessionRepository
)(using ec: ExecutionContext, appConfig: FrontendAppConfig)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(): Action[AnyContent] =
    (identify andThen getData).async { (request: OptionalDataRequest[AnyContent]) =>
      given OptionalDataRequest[AnyContent] = request

      (for {
        maybeUserAnswers <- OptionT.liftF(sessionRepository.get(request.userId))
        userAnswers = maybeUserAnswers.getOrElse(UserAnswers(request.userId))

        referenceNumber <-
          OptionT
            .fromOption[Future](userAnswers.get(AgentClientPillar2ReferencePage))
            .orElse(
              OptionT.fromOption[Future](
                referenceNumberService.get(Some(userAnswers), request.enrolments)
              )
            )

        result <- OptionT.liftF {
                    subscriptionService
                      .readSubscription(referenceNumber)
                      .map { subscriptionData =>
                        Ok(
                          upeDetailsView(
                            subscriptionData.upeDetails,
                            subscriptionData.upeCorrespAddressDetails,
                            subscriptionData.primaryContactDetails,
                            request.isAgent,
                            Some(subscriptionData.upeDetails.organisationName),
                            referenceNumber
                          )
                        )
                      }
                      .recover {
                        case NoResultFound =>
                          Redirect(routes.JourneyRecoveryController.onPageLoad())

                        case UnprocessableEntityError =>
                          Redirect(
                            routes.RegistrationInProgressController.onPageLoad(referenceNumber)
                          )
                      }
                  }
      } yield result).getOrElse(
        Redirect(routes.JourneyRecoveryController.onPageLoad())
      )
    }
}
