package agentic

import java.nio.file.{Files, Path}
import java.util.jar.JarFile
import scala.jdk.CollectionConverters._
import scala.meta.internal.semanticdb.{TextDocument, TextDocuments}

private object ProjectSemanticDocuments {
  def foreach(classpath: List[Path])(read: TextDocument => Unit): Unit =
    classpath.foreach { entry =>
      val root = entry.resolve("META-INF/semanticdb")
      if (Files.isDirectory(root)) {
        val paths = Files.walk(root)
        try paths.iterator().asScala.filter(_.toString.endsWith(".semanticdb")).foreach { path =>
          val input = Files.newInputStream(path)
          val documents = try TextDocuments.parseFrom(input).documents finally input.close()
          documents.foreach(read)
        }
        finally paths.close()
      } else if (entry.getFileName.toString == "scalafix-compile-semanticdb.jar" && Files.isRegularFile(entry)) {
        val jar = new JarFile(entry.toFile)
        try jar.entries().asScala.filter { member =>
          member.getName.startsWith("META-INF/semanticdb/") && member.getName.endsWith(".semanticdb")
        }.foreach { member =>
          val input = jar.getInputStream(member)
          val documents = try TextDocuments.parseFrom(input).documents finally input.close()
          documents.foreach(read)
        }
        finally jar.close()
      }
    }
}
