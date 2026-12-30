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
import play.api.mvc.{Action, AnyContent, ControllerComponents}
import uk.gov.hmrc.nationaldirectdebit.actions.AuthAction
import uk.gov.hmrc.nationaldirectdebit.models.requests.{PrepopulatedJourneyData, PrepopulatedJourneyMongoData}
import uk.gov.hmrc.nationaldirectdebit.models.responses.CredId
import uk.gov.hmrc.nationaldirectdebit.repository.PrepopulatedJourneyRepo
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import java.time.{Clock, Instant}
import scala.concurrent.ExecutionContext

@Singleton
class PrePopulateDataController @Inject() (authorise: AuthAction,
                                           repo: PrepopulatedJourneyRepo,
                                           config: ServicesConfig,
                                           val cc: ControllerComponents,
                                           clock: Clock
                                          )(implicit ec: ExecutionContext)
    extends BackendController(cc)
    with Logging {

  private val response = Json.obj("nextUrl" -> config.getString("urls.prepopulateDataUrl"))

  val prepopulate: Action[JsValue] =
    authorise(parse.json).async { implicit request =>
      withJsonBody[PrepopulatedJourneyData] { p =>

        repo
          .upsert(PrepopulatedJourneyMongoData(p, CredId(request.credId), Instant.now(clock)))
          .map { _ =>
            Ok(response)
          }

      }
    }

  val get: Action[AnyContent] =
    authorise.async { implicit request =>
      repo.findById(CredId(request.credId)).map {
        case Some(data) => Ok(Json.toJson(data.prepopulatedJourneyData))
        case None       => NotFound
      }
    }

  val delete: Action[AnyContent] =
    authorise.async { implicit request =>
      repo.delete(CredId(request.credId)).map { _ =>
        Ok
      }
    }
}
