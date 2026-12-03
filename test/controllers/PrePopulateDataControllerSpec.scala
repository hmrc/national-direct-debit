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
import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.stream.Materializer
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatest.matchers.should.Matchers.{should, shouldBe}
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.Configuration
import play.api.http.Status.OK
import play.api.libs.json.Json
import play.api.test.Helpers.status
import uk.gov.hmrc.nationaldirectdebit.controllers.PrePopulateDataController
import uk.gov.hmrc.nationaldirectdebit.models.requests.PrepopulateNddsRequest
import uk.gov.hmrc.nationaldirectdebit.models.requests.chris.{DirectDebitSource, PaymentPlanType}
import uk.gov.hmrc.nationaldirectdebit.models.responses.CredId
import uk.gov.hmrc.nationaldirectdebit.repository.PrepopulatedJourneyRepo
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import scala.concurrent.Future

class PrePopulateDataControllerSpec extends SpecBase {

  implicit val actorSystem: ActorSystem = ActorSystem("test-system")
  implicit val materializer: Materializer = Materializer(actorSystem)

  "PrePopulateDataController" - {

    "return OK and when the endpoint is called" in new Setup {
      when(config.getString("urls.prepopulateDataUrl")).thenReturn("http://example.com/next-url")
      when(prepopulatedJourneyRepo.upsert(any())).thenReturn(Future.successful(()))

      val result = controller.prepopulate()(fakeRequestWithJsonBody(Json.toJson(prepopulateNddsRequest)))

      status(result) shouldBe OK

    }
  }

  class Setup {
    val prepopulatedJourneyRepo = mock[PrepopulatedJourneyRepo]
    val mockConfig: Configuration = mock[Configuration]
    val config = mock[ServicesConfig]
    val controller = new PrePopulateDataController(fakeAuthAction, prepopulatedJourneyRepo, config, cc)

    val prepopulateNddsRequest = PrepopulateNddsRequest(
      paymentPlanType   = PaymentPlanType.SinglePayment,
      directDebitSource = DirectDebitSource.SA,
      paymentReference  = "1234567890",
      amountInPence     = 1000,
      credId            = CredId("credId123")
    )

  }

}
