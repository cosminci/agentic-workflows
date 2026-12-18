package rules

import scala.meta._
import scalafix.v1._

final class NoPredefRequire extends SemanticRule("NoPredefRequire") {
  private val requireMethod = SymbolMatcher.normalized("scala/Predef.require.")

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case call: Term.Apply if requireMethod.matches(call.fun.symbol) =>
        report(call)
      case call: Term.ApplyInfix if requireMethod.matches(call.op.symbol) =>
        report(call)
    }.asPatch

  private def report(call: Term) =
    DesignSignal.error(call,
      "require throws an exception the type does not show. Possible smells: validation instead of parsing at the boundary; the types allow invalid states; an invariant without an owner. Do not replace it with another throw or assert.")
}
