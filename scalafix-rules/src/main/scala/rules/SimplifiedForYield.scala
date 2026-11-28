package rules

import scala.meta._
import scalafix.v1._

class SimplifiedForYield extends SyntacticRule("SimplifiedForYield") {
  override def fix(implicit doc: SyntacticDocument): Patch =
    doc.tree.collect {
      case step @ Term.ForYield.After_4_9_9(clause, _) if simpleGenerator(clause.enums) =>
        DesignSignal.error(step, "One-step comprehension: use map for a pure transformation. For an identity yield, use the source only if type and behavior stay the same.")
    }.asPatch

  private def simpleGenerator(steps: List[Enumerator]): Boolean =
    steps match {
      case List(generator: Enumerator.Generator) => generator.pat.is[Pat.Var]
      case _ => false
    }
}
