package rules

import scala.meta._
import scalafix.v1._

class NoMixedForComprehensionBindings extends SyntacticRule("NoMixedForComprehensionBindings") {
  override def fix(implicit doc: SyntacticDocument): Patch =
    doc.tree.collect {
      case Term.For.After_4_9_9(clause, _) => check(clause.enums)
      case Term.ForYield.After_4_9_9(clause, _) => check(clause.enums)
    }.asPatch

  private def check(steps: List[Enumerator]): Patch =
    if (steps.exists(step => step.is[Enumerator.Generator] || step.is[Enumerator.CaseGenerator]))
      steps.collect {
        case binding: Enumerator.Val =>
          DesignSignal.error(binding, "Value binding (=) in a comprehension with generators (<-). Possible smells: a side effect hidden in a value binding; pure decisions mixed with effectful work; inline parsing or validation; test setup mixed with actions. Keep effect and failure order; do not hide the binding with .pure.")
      }.asPatch
    else Patch.empty
}
