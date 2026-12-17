package rules

import scala.meta._
import scalafix.v1._

private object MUnitTestRegistration {
  def body(call: Term.Apply)(implicit doc: SemanticDocument): Option[Tree] =
    if (!isRegistration(call)) None
    else call.argClause.values.lastOption.map {
      case block: Term.Block if isFixtureRegistration(call) =>
        block.stats match {
          case List(function: Term.Function) => function.body
          case List(partial: Term.PartialFunction) if partial.cases.size == 1 && partial.cases.head.cond.isEmpty =>
            partial.cases.head.body
          case _ => block
        }
      case partial: Term.PartialFunction
          if isFixtureRegistration(call) && partial.cases.size == 1 && partial.cases.head.cond.isEmpty =>
        partial.cases.head.body
      case function: Term.Function => function.body
      case function: Term.ContextFunction => function.body
      case body => body
    }

  def name(call: Term.Apply)(implicit doc: SemanticDocument): Tree =
    calledName(call.fun).getOrElse(call)

  private def isRegistration(call: Term.Apply)(implicit doc: SemanticDocument): Boolean = {
    val symbol = calledSymbol(call.fun)
    call.fun.is[Term.Apply] &&
    symbol.value.startsWith("munit/") &&
    symbol.displayName == "test"
  }

  private def isFixtureRegistration(call: Term.Apply)(implicit doc: SemanticDocument): Boolean =
    calledSymbol(call.fun).value.startsWith("munit/FunFixtures#")

  private def calledName(term: Term)(implicit doc: SemanticDocument): Option[Name] = term match {
    case select: Term.Select => Some(select.name)
    case name: Term.Name => Some(name)
    case apply: Term.Apply => calledName(apply.fun)
    case apply: Term.ApplyType => calledName(apply.fun)
    case _ => None
  }

  private def calledSymbol(term: Term)(implicit doc: SemanticDocument): Symbol = term match {
    case apply: Term.Apply => calledSymbol(apply.fun)
    case apply: Term.ApplyType => calledSymbol(apply.fun)
    case select: Term.Select => select.name.symbol
    case name: Term.Name => name.symbol
    case _ => Symbol.None
  }
}
