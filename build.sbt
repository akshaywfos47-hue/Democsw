
lazy val aggregatedProjects: Seq[ProjectReference] = Seq(
  `csw-sampleassembly`,
  `csw-samplehcd`,
  `csw-sampledeploy`
)
libraryDependencies += "com.github.tmtsoftware.csw" %% "csw-command" % "6.0.0"

libraryDependencies += "com.github.tmtsoftware.csw" %% "csw-alarm-client" % "6.0.0"
libraryDependencies ++= Seq(
  "org.apache.poi" % "poi-ooxml" % "5.2.5"
)




lazy val `sample-root` = project
  .in(file("."))
  .aggregate(aggregatedProjects: _*)

// assembly module
lazy val `csw-sampleassembly` = project
  .settings(
    libraryDependencies ++= Dependencies.Sampleassembly,
    libraryDependencies ++= Seq(
      "com.github.tmtsoftware.csw" %% "csw-aas-installed" % CSW.Version
    )
  )

// hcd module
lazy val `csw-samplehcd` = project
  .settings(
    libraryDependencies ++= Dependencies.Samplehcd
  )

// deploy module
lazy val `csw-sampledeploy` = project
  .dependsOn(
    `csw-sampleassembly`,
    `csw-samplehcd`
  )
  .enablePlugins(CswBuildInfo)
  .settings(
    libraryDependencies ++= Dependencies.SampleDeploy
  )
