package rules

import scala.meta._
import scalafix.v1._

class MultilineComprehensionStep extends SyntacticRule("MultilineComprehensionStep") {
  override def fix(implicit doc: SyntacticDocument): Patch =
    doc.tree.collect {
      case step: Enumerator if DesignSignal.multiline(step) =>
        DesignSignal.error(step, "Multiline comprehension step. Possible smells: inline parsing or validation; pure decisions mixed with effectful work; mixed abstraction levels.")
    }.asPatch
}
