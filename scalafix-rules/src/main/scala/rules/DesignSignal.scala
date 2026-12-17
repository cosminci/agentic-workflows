package rules

import metaconfig.{Conf, Configured}
import scala.meta._
import scalafix.lint.LintSeverity
import scalafix.v1._

private[rules] object DesignSignal {
  def error(tree: Tree, message: String): Patch =
    lint(tree, s"$message Fix the cause or justify a rule-specific inline exclusion.")

  def readability(tree: Tree, message: String): Patch =
    lint(tree, s"$message Justify any rule-specific inline exclusion.")

  private def lint(tree: Tree, message: String): Patch =
    Patch.lint(Diagnostic("", message, tree.pos, severity = LintSeverity.Error))

  def limit(settings: Conf, default: Int): Configured[Int] =
    settings.getOrElse("max")(default).andThen { max =>
      if (max >= 0) Configured.ok(max) else Configured.error(s"max must be zero or more, not $max.")
    }

  def multiline(tree: Tree): Boolean =
    tree.pos != Position.None && tree.pos.startLine != tree.pos.endLine
}
