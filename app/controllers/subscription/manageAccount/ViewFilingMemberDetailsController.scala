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

import config.FrontendAppConfig
import controllers.Execution.trampoline
import controllers.actions.{IdentifierAction, SubscriptionDataRequiredAction, SubscriptionDataRetrievalAction}
import models.requests.SubscriptionDataRequest
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.*
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.FilingMembersDetailsView

import javax.inject.{Inject, Named}
import scala.concurrent.Future

class ViewFilingMemberDetailsController @Inject() (
  @Named("EnrolmentIdentifier") identify: IdentifierAction,
  getData:                                SubscriptionDataRetrievalAction,
  requireData:                            SubscriptionDataRequiredAction,
  val controllerComponents:               MessagesControllerComponents,
  view:                                   FilingMembersDetailsView,
  sessionRepository:                      SessionRepository
)(using appConfig: FrontendAppConfig)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(): Action[AnyContent] = (identify andThen getData andThen requireData).async { request =>
    logger.info(s"Inside onPageLoad for ViewFilingMemberDetailsController")

    given SubscriptionDataRequest[AnyContent] = request

    sessionRepository.get(request.userId).flatMap {
      case None    => Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
      case Some(_) =>
        val data = request.subscriptionLocalData
        Future.successful(
          Ok(
            view(
              data.filingMemberDetails,
              request.isAgent,
              data.organisationName,
              Some(data.plrReference)
            )
          )
        )
    }
  }
}
