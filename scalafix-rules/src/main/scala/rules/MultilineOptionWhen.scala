package rules

import scala.meta._
import scalafix.v1._

final class MultilineOptionWhen extends SemanticRule("MultilineOptionWhen") {
  private val conditional = SymbolMatcher.exact("scala/Option.when().", "scala/Option.unless().")

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case call: Term.Apply if name(call.fun).nonEmpty => report(call, name(call.fun).get)
      case infix: Term.ApplyInfix if name(infix.op).nonEmpty => report(infix, name(infix.op).get)
    }.asPatch

  private def report(start: Term, name: String): Patch =
    if (DesignSignal.multiline(chain(start)))
      DesignSignal.error(chain(start),
        s"Multiline $name expression. Possible smells: a choice between two results written as an Option; several decisions in one condition; work inside a branch. Use if/else for a choice between two results.")
    else Patch.empty

  private def name(fun: Term)(implicit doc: SemanticDocument): Option[String] = fun match {
    case typed: Term.ApplyType => name(typed.fun)
    case ref: Term.Ref if conditional.matches(ref.symbol) => Some(s"Option.${ref.symbol.displayName}")
    case _ => None
  }

  private def chain(term: Term): Term = term.parent match {
    case Some(select: Term.Select) if select.qual eq term => chain(select)
    case Some(postfix: Term.SelectPostfix) if postfix.qual eq term => chain(postfix)
    case Some(unary: Term.ApplyUnary) if unary.arg eq term => chain(unary)
    case Some(call: Term.Apply) if call.fun eq term => chain(call)
    case Some(typed: Term.ApplyType) if typed.fun eq term => chain(typed)
    case Some(infix: Term.ApplyInfix) if (infix.lhs eq term) && !rightAssociative(infix) => chain(infix)
    case Some(clause: Term.ArgClause) => clause.parent match {
      case Some(infix: Term.ApplyInfix) if rightAssociative(infix) && clause.values.size == 1 && (clause.values.head eq term) => chain(infix)
      case _ => term
    }
    case _ => term
  }

  private def rightAssociative(infix: Term.ApplyInfix): Boolean = infix.op.value.endsWith(":")
}
