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

package actions

import play.api.mvc.Result
import play.api.test.Helpers.stubBodyParser
import uk.gov.hmrc.nationaldirectdebit.actions.AuthAction

import scala.concurrent.{ExecutionContext, Future}

class UnauthorisedAuthAction extends AuthAction {
  override def parser = stubBodyParser()

  override protected def executionContext: ExecutionContext = scala.concurrent.ExecutionContext.Implicits.global

  override def invokeBlock[A](
    request: play.api.mvc.Request[A],
    block: uk.gov.hmrc.nationaldirectdebit.models.requests.AuthenticatedRequest[A] => Future[Result]
  ): Future[Result] =
    Future.successful(play.api.mvc.Results.Unauthorized)
}
