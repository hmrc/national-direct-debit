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
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatest.matchers.should.Matchers.{should, shouldBe}
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.Configuration
import play.api.http.Status.{BAD_REQUEST, OK, UNAUTHORIZED}
import play.api.libs.json.Json
import play.api.test.Helpers.*
import uk.gov.hmrc.nationaldirectdebit.actions.AuthAction
import uk.gov.hmrc.nationaldirectdebit.controllers.PrePopulateDataController
import uk.gov.hmrc.nationaldirectdebit.models.requests.chris.{DirectDebitSource, PaymentPlanType}
import uk.gov.hmrc.nationaldirectdebit.models.requests.{PrepopulatedJourneyData, PrepopulatedJourneyMongoData}
import uk.gov.hmrc.nationaldirectdebit.models.responses.CredId
import uk.gov.hmrc.nationaldirectdebit.repository.PrepopulatedJourneyRepo
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import java.time.{Clock, Instant, ZoneId}
import scala.concurrent.Future

class PrePopulateDataControllerSpec extends SpecBase {

  implicit val actorSystem: ActorSystem = ActorSystem("test-system")
  implicit val materializer: Materializer = Materializer(actorSystem)

  "PrePopulateDataController" - {

    "when handling requests to accept data must" - {

      "return OK when the endpoint is called" in new Setup() {
        when(prepopulatedJourneyRepo.upsert(any())).thenReturn(Future.successful(()))

        val result = controller.prepopulate()(fakeRequestWithJsonBody(prepopulatedJourneyDataJson))

        status(result) shouldBe OK
        verify(prepopulatedJourneyRepo).upsert(prepopulatedJourneyMongoData)
      }

      "return bad request when the endpoint is called and the amount in pence is a decimal" in new Setup() {
        val result = controller.prepopulate()(
          fakeRequestWithJsonBody(
            Json.parse(
              """{
              |  "paymentPlanType": "singlePaymentPlan",
              |  "directDebitSource": "sa",
              |  "paymentReference": "1234567890",
              |  "amountInPence": 1.23
              |}""".stripMargin
            )
          )
        )

        status(result) shouldBe BAD_REQUEST
      }

      "return UNAUTHORIZED when user is not logged in" in new Setup(new UnauthorisedAuthAction) {
        val result = controller.prepopulate()(fakeRequestWithJsonBody(prepopulatedJourneyDataJson))

        status(result) shouldBe UNAUTHORIZED
      }
    }

    "when handling requests to get data must" - {

      "return data if it can be found" in new Setup() {
        when(prepopulatedJourneyRepo.findById(CredId("cred-123")))
          .thenReturn(Future.successful(Some(prepopulatedJourneyMongoData)))

        val result = controller.get()(fakeRequest)
        status(result)        shouldBe OK
        contentAsJson(result) shouldBe prepopulatedJourneyDataJson
      }

      "return not found if data cannot be found" in new Setup() {
        when(prepopulatedJourneyRepo.findById(CredId("cred-123")))
          .thenReturn(Future.successful(None))

        val result = controller.get()(fakeRequest)
        status(result) shouldBe NOT_FOUND
      }

      "return unauthorized when user is not logged in" in new Setup(new UnauthorisedAuthAction) {
        val result = controller.get()(fakeRequest)
        status(result) shouldBe UNAUTHORIZED
      }

    }

    "when handling requests to delete data must" - {

      "return OK if the data is successfully deleted" in new Setup() {
        when(prepopulatedJourneyRepo.delete(any()))
          .thenReturn(Future.successful(()))

        val result = controller.delete()(fakeRequest)
        status(result) shouldBe OK

        verify(prepopulatedJourneyRepo).delete(CredId("cred-123"))
      }

      "return unauthorized when user is not logged in" in new Setup(new UnauthorisedAuthAction) {
        val result = controller.delete()(fakeRequest)
        status(result) shouldBe UNAUTHORIZED
      }

    }
  }

  class Setup(authAction: AuthAction = fakeAuthAction) {

    val prepopulatedJourneyRepo = mock[PrepopulatedJourneyRepo]
    val mockConfig: Configuration = mock[Configuration]
    val config = mock[ServicesConfig]
    val fixedInstant = Instant.parse("2024-01-01T00:00:00Z")
    val fixedClock = Clock.fixed(fixedInstant, ZoneId.of("Z"))

    val prepopulatedJourneyMongoData = PrepopulatedJourneyMongoData(
      PrepopulatedJourneyData(
        PaymentPlanType.SinglePayment,
        DirectDebitSource.SA,
        "1234567890",
        1000
      ),
      CredId("cred-123"),
      fixedInstant
    )

    val prepopulatedJourneyDataJson = Json.parse(
      """{
        |  "paymentPlanType": "singlePaymentPlan",
        |  "directDebitSource": "sa",
        |  "paymentReference": "1234567890",
        |  "amountInPence": 1000
        |}""".stripMargin
    )

    when(config.getString("urls.prepopulateDataUrl")).thenReturn("http://example.com/next-url")

    val controller = new PrePopulateDataController(authAction, prepopulatedJourneyRepo, config, cc, fixedClock)

  }

}
