package rules

import scala.meta._
import scalafix.v1._

class MultilineComprehensionStep extends SyntacticRule("MultilineComprehensionStep") {
  override def fix(implicit doc: SyntacticDocument): Patch =
    doc.tree.collect {
      case step: Enumerator if DesignSignal.multiline(step) =>
        DesignSignal.error(step, "Multiline step: look for inline parsing, validation, or repeated sequencing. Name the operation, not just the expression.")
    }.asPatch
}
