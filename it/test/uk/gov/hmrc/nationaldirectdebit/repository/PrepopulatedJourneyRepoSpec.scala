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

package uk.gov.hmrc.nationaldirectdebit.repository

import itutil.ApplicationWithWiremock
import org.mongodb.scala.SingleObservableFuture
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import uk.gov.hmrc.nationaldirectdebit.models.requests.{PrepopulatedJourneyData, PrepopulatedJourneyMongoData}
import uk.gov.hmrc.nationaldirectdebit.models.requests.chris.{DirectDebitSource, PaymentPlanType}
import uk.gov.hmrc.nationaldirectdebit.models.responses.CredId

import java.time.Instant

class PrepopulatedJourneyRepoSpec
  extends AnyWordSpec, Matchers, ScalaFutures, IntegrationPatience, ApplicationWithWiremock {

  override lazy val extraConfig: Map[String, Any] = super.extraConfig ++ Map(
    "mongodb.uri" -> "mongodb://localhost:27017/national-direct-debit-it"
  )

  lazy val repo = app.injector.instanceOf[PrepopulatedJourneyRepo]

  private def dropCollection(): Unit =
    repo.collection.drop().toFuture().futureValue mustBe ()

  "PrepopulatedJourneyRepo" should {

    "be able to store, retrieve and delete a prepopulated journey" in {
      dropCollection()

      val prepopulatedJourneyData = PrepopulatedJourneyData(
        PaymentPlanType.SinglePayment,
        DirectDebitSource.SA,
        "ref",
        123456L
      )

      val credId = CredId("123")
      val instant = Instant.parse("2026-01-01T00:00:00Z")

      val prepopulatedJourneyMongoData =
        PrepopulatedJourneyMongoData(prepopulatedJourneyData, credId, instant)

      // check None is returned if nothing is found first
      repo.findById(credId).futureValue mustBe None

      // store something
      repo.upsert(prepopulatedJourneyMongoData).futureValue mustBe ()

      // check it can be retrieved
      repo.findById(credId).futureValue mustBe Some(prepopulatedJourneyMongoData)

      // delete it
      repo.delete(credId).futureValue mustBe ()

      // check it is gone
      repo.findById(credId).futureValue mustBe None

      dropCollection()
    }

  }


}
