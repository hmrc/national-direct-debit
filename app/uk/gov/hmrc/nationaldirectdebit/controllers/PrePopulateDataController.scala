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

package uk.gov.hmrc.nationaldirectdebit.controllers

import com.google.inject.{Inject, Singleton}
import play.api.Logging
import play.api.libs.json.{JsValue, Json}
import play.api.mvc.{Action, ControllerComponents}
import uk.gov.hmrc.nationaldirectdebit.actions.AuthAction
import uk.gov.hmrc.nationaldirectdebit.models.requests.{PrepopulatedJourneyData, PrepopulatedJourneyMongoData}
import uk.gov.hmrc.nationaldirectdebit.models.responses.CredId
import uk.gov.hmrc.nationaldirectdebit.repository.PrepopulatedJourneyRepo
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import scala.concurrent.ExecutionContext

@Singleton
class PrePopulateDataController @Inject() (authorise: AuthAction,
                                           repo: PrepopulatedJourneyRepo,
                                           config: ServicesConfig,
                                           val cc: ControllerComponents
                                          )(implicit ec: ExecutionContext)
    extends BackendController(cc)
    with Logging {

  private val response = Json.obj("nextUrl" -> config.getString("urls.prepopulateDataUrl"))

  val prepopulate: Action[JsValue] =
    authorise(parse.json).async { implicit request =>
      withJsonBody[PrepopulatedJourneyData] { p =>

        repo
          .upsert(PrepopulatedJourneyMongoData(p, CredId(request.credId)))
          .map { _ =>
            Ok(response)
          }

      }
    }
}
