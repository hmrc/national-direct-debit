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

import org.mongodb.scala.model.{IndexModel, IndexOptions, Indexes}
import uk.gov.hmrc.mongo.MongoComponent
import uk.gov.hmrc.mongo.play.json.Codecs
import uk.gov.hmrc.nationaldirectdebit.config.AppConfig
import uk.gov.hmrc.nationaldirectdebit.models.requests.PrepopulatedJourneyMongoData
import uk.gov.hmrc.nationaldirectdebit.models.responses.CredId
import uk.gov.hmrc.nationaldirectdebit.repository.Repo.{Id, IdExtractor}

import java.util.concurrent.TimeUnit
import javax.inject.{Inject, Singleton}
import uk.gov.hmrc.nationaldirectdebit.repository.PrepopulatedJourneyRepo.{id, idExtractor}

import scala.concurrent.ExecutionContext

@Singleton
final class PrepopulatedJourneyRepo @Inject() (
  mongoComponent: MongoComponent,
  config: AppConfig
)(using ec: ExecutionContext)
    extends Repo[CredId, PrepopulatedJourneyMongoData](
      collectionName = "PrepopulateNdds",
      mongoComponent = mongoComponent,
      indexes        = PrepopulatedJourneyRepo.indexes(config.prepopulateTtl.toSeconds),
      extraCodecs    = Codecs.playFormatCodecsBuilder(PrepopulatedJourneyMongoData.given_OFormat_PrepopulatedJourneyMongoData).build,
      replaceIndexes = true
    ) {}

object PrepopulatedJourneyRepo {

  given id: Id[CredId] = new Id[CredId] {
    override def value(i: CredId): String = i.value
  }

  given idExtractor: IdExtractor[PrepopulatedJourneyMongoData, CredId] = new IdExtractor[PrepopulatedJourneyMongoData, CredId] {
    override def id(j: PrepopulatedJourneyMongoData): CredId = j.credId
  }

  def indexes(cacheTtlInSeconds: Long): Seq[IndexModel] = Seq(
    IndexModel(
      keys         = Indexes.ascending("lastUpdated"),
      indexOptions = IndexOptions().expireAfter(cacheTtlInSeconds, TimeUnit.SECONDS).name("lastUpdatedIdx")
    ),
    IndexModel(
      keys         = Indexes.ascending("credId"),
      indexOptions = IndexOptions().unique(true).name("credIdIdx")
    )
  )
}
