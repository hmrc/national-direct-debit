import sbt.*

object AppDependencies {

  private val bootstrapVersion = "10.10.0"
  private val hmrcMongoVersion = "2.15.0"


  val compile: Seq[ModuleID] = Seq(
    "uk.gov.hmrc.mongo"  %% "hmrc-mongo-play-30"        % hmrcMongoVersion,
    "uk.gov.hmrc"        %% "bootstrap-backend-play-30" % bootstrapVersion
  )

  val test: Seq[ModuleID] = Seq(
    "uk.gov.hmrc"        %% "bootstrap-test-play-30"    % bootstrapVersion % Test,
    "uk.gov.hmrc.mongo"  %% "hmrc-mongo-test-play-30"   % hmrcMongoVersion % Test,
    "org.mockito"        %% "mockito-scala-scalatest"   % "2.2.4" % Test
  )

  val it: Seq[Nothing] = Seq.empty
}
