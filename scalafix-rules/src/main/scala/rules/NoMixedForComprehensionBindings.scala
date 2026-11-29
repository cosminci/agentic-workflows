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
          DesignSignal.error(binding, "Look for hidden writes, inline validation, eager error text, or decoding outside the failure path. In tests, keep scenario setup distinct from actions. Preserve effect and failure order; do not mask with .pure.")
      }.asPatch
    else Patch.empty
}
