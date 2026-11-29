package rules

import scala.meta._
import scalafix.v1._

final class MultilineEitherCond extends SemanticRule("MultilineEitherCond") {
  private val cond = SymbolMatcher.exact("scala/util/Either.cond().")

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case call: Term.Apply if DesignSignal.multiline(call) && cond.matches(call.fun.symbol) =>
        DesignSignal.error(call,
          "Multiline Either.cond: check for repeated validation, combined decisions, or branch work. Preserve branch laziness.")
    }.asPatch
}
