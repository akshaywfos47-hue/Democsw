import sbt._

object Dependencies {

  val Sampleassembly = Seq(
    CSW.`csw-framework`,
    CSW.`csw-testkit` % Test,
    "org.apache.poi" % "poi-ooxml" % "5.2.5",
    Libs.`scalatest` % Test,
    Libs.`junit4-interface` % Test,
    Libs.`testng-6-7` % Test,
  )

  val Samplehcd = Seq(
    CSW.`csw-framework`,
    CSW.`csw-testkit` % Test,
    "org.apache.poi" % "poi-ooxml" % "5.2.5",
    Libs.`scalatest` % Test,
    Libs.`junit4-interface` % Test,
    Libs.`testng-6-7` % Test,
  )

  val SampleDeploy = Seq(
    CSW.`csw-framework`,
    CSW.`csw-testkit` % Test
  )
}
