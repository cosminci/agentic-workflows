package rules

import scala.meta._
import scalafix.lint.LintSeverity
import scalafix.v1._

private[rules] object DesignSignal {
  def error(tree: Tree, message: String): Patch =
    Patch.lint(Diagnostic("", s"$message Fix the cause or justify a rule-specific inline exclusion.", tree.pos, severity = LintSeverity.Error))

  def multiline(tree: Tree): Boolean =
    tree.pos != Position.None && tree.pos.startLine != tree.pos.endLine
}
