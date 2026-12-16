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

import actions.UnauthorisedAuthAction
import base.SpecBase
import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.stream.Materializer
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatest.matchers.should.Matchers.{should, shouldBe}
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.Configuration
import play.api.http.Status.{BAD_REQUEST, OK, UNAUTHORIZED}
import play.api.libs.json.Json
import play.api.test.Helpers.status
import uk.gov.hmrc.nationaldirectdebit.actions.AuthAction
import uk.gov.hmrc.nationaldirectdebit.controllers.PrePopulateDataController
import uk.gov.hmrc.nationaldirectdebit.models.requests.chris.{DirectDebitSource, PaymentPlanType}
import uk.gov.hmrc.nationaldirectdebit.models.requests.{PrepopulatedJourneyData, PrepopulatedJourneyMongoData}
import uk.gov.hmrc.nationaldirectdebit.repository.PrepopulatedJourneyRepo
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import scala.concurrent.Future

class PrePopulateDataControllerSpec extends SpecBase {

  implicit val actorSystem: ActorSystem = ActorSystem("test-system")
  implicit val materializer: Materializer = Materializer(actorSystem)

  "PrePopulateDataController" - {

    "return OK when the endpoint is called" in new Setup {
      when(config.getString("urls.prepopulateDataUrl")).thenReturn("http://example.com/next-url")
      when(prepopulatedJourneyRepo.upsert(any())).thenReturn(Future.successful(()))
      val result = controller.prepopulate()(
        fakeRequestWithJsonBody(
          Json.parse("""
          {
            "paymentPlanType": "singlePaymentPlan",
            "directDebitSource": "sa",
            "paymentReference": "1234567890",
            "amountInPence": 1000,
            "credId": "credId123"
          }
        """)
        )
      )

      val captor: ArgumentCaptor[PrepopulatedJourneyMongoData] =
        ArgumentCaptor.forClass(classOf[PrepopulatedJourneyMongoData])

      verify(prepopulatedJourneyRepo).upsert(captor.capture())

      status(result) shouldBe OK

    }
    "return bad request when the endpoint is called and the amount in pence is a decimel" in new Setup {

      val result = controller.prepopulate()(
        fakeRequestWithJsonBody(
          Json.parse("""
          {
            "paymentPlanType": "singlePaymentPlan",
            "directDebitSource": "sa",
            "paymentReference": "1234567890",
            "amountInPence": 1000.5,
            "credId": "credId123"
          }
        """)
        )
      )

      status(result) shouldBe BAD_REQUEST

    }

    "return UNAUTHORIZED when user is not logged in" in {
      val prepopulatedJourneyRepo = mock[PrepopulatedJourneyRepo]
      val config = mock[ServicesConfig]
      when(config.getString("urls.prepopulateDataUrl")).thenReturn("http://example.com/next-url")

      val unauthorisedAuthAction: AuthAction = new UnauthorisedAuthAction
      val controller = new PrePopulateDataController(unauthorisedAuthAction, prepopulatedJourneyRepo, config, cc)

      val result = controller.prepopulate()(
        fakeRequestWithJsonBody(
          Json.parse(
            """{
           "paymentPlanType":"singlePaymentPlan",
           "directDebitSource":"sa",
           "paymentReference":"1234567890",
           "amountInPence":1000 }"""
          )
        )
      )

      status(result) shouldBe UNAUTHORIZED
    }

  }

  class Setup {
    val prepopulatedJourneyRepo = mock[PrepopulatedJourneyRepo]
    val mockConfig: Configuration = mock[Configuration]
    val config = mock[ServicesConfig]
    val controller = new PrePopulateDataController(fakeAuthAction, prepopulatedJourneyRepo, config, cc)

    val prepopulateNddsRequest = PrepopulatedJourneyData(
      paymentPlanType   = PaymentPlanType.SinglePayment,
      directDebitSource = DirectDebitSource.SA,
      paymentReference  = "1234567890",
      amountInPence     = 1000
    )

  }

}
