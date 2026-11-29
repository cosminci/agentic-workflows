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
      "Hidden exception: look for unowned invariants or narrowing before validation. Validate at the boundary or in the type; keep rejection explicit.")
}
