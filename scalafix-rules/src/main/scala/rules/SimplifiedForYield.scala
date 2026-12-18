package rules

import scala.meta._
import scalafix.v1._

class SimplifiedForYield extends SyntacticRule("SimplifiedForYield") {
  override def fix(implicit doc: SyntacticDocument): Patch =
    doc.tree.collect {
      case step @ Term.ForYield.After_4_9_9(clause, body) if simpleGenerator(clause.enums) =>
        if (identity(clause.enums, body)) DesignSignal.error(step, identityMessage)
        else DesignSignal.readability(step, "One-step comprehension. Use map for a pure transformation.")
    }.asPatch

  private val identityMessage =
    "Identity comprehension. Use the source directly if type and behavior stay the same. Possible smells: a shallow wrapper that only forwards; a step split from the comprehension it belongs to."

  private def identity(steps: List[Enumerator], body: Term): Boolean =
    (steps, body) match {
      case (List(Enumerator.Generator(Pat.Var(name), _)), result: Term.Name) => result.value == name.value
      case _ => false
    }

  private def simpleGenerator(steps: List[Enumerator]): Boolean =
    steps match {
      case List(generator: Enumerator.Generator) => generator.pat.is[Pat.Var]
      case _ => false
    }
}
