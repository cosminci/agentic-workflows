scalaVersion := "3.10.0"
semanticdbEnabled := true
semanticdbVersion := scalafixSemanticdb.revision
scalacOptions += "-semanticdb-text"
lazy val compileSemanticdbJar = taskKey[File]("Package production SemanticDB for Test Scalafix")
compileSemanticdbJar := Def.uncached {
  (Compile / compile).value
  val root = (Compile / semanticdbTargetRoot).value
  val jar = target.value / "scalafix-compile-semanticdb.jar"
  val entries = (root ** "*.semanticdb").get().map(file => file -> root.toPath.relativize(file.toPath).toString)
  IO.zip(entries, jar, Some(0L))
  jar
}
Test / dependencyClasspath +=
  Attributed.blank[xsbti.HashedVirtualFileRef](fileConverter.value.toVirtualFile(compileSemanticdbJar.value.toPath))
libraryDependencies += "org.scalameta" %% "munit" % "1.1.1" % Test
libraryDependencies += "io.circe" %% "circe-core" % "0.14.13" % Test
libraryDependencies += "org.typelevel" %% "cats-effect" % "3.7.1" % Test
libraryDependencies ++= Seq(
  "org.scalatest" %% "scalatest-shouldmatchers" % "3.2.19",
  "org.scalatest" %% "scalatest-mustmatchers" % "3.2.19"
).map(_ % Test)
