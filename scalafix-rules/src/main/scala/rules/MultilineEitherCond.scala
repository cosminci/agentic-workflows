package rules

import scala.meta._
import scalafix.v1._

final class MultilineEitherCond extends SemanticRule("MultilineEitherCond") {
  private val eitherCond = SymbolMatcher.exact("scala/util/Either.cond().")
  private val eitherTCond = SymbolMatcher.exact("cats/data/EitherT.cond().", "cats/data/EitherT.CondPartiallyApplied#apply().")

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case call: Term.Apply if DesignSignal.multiline(call) && name(call.fun).nonEmpty =>
        DesignSignal.error(call,
          s"Multiline ${name(call.fun).get}. Possible smells: validation instead of parsing at the boundary; several decisions in one condition; work inside a branch. Keep the branches lazy.")
    }.asPatch

  private def name(fun: Term)(implicit doc: SemanticDocument): Option[String] =
    if (eitherCond.matches(fun.symbol)) Some("Either.cond")
    else if (eitherTCond.matches(fun.symbol)) Some("EitherT.cond")
    else fun match {
      case typed: Term.ApplyType => name(typed.fun)
      case _ => None
    }
}
