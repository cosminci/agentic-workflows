package rules

import metaconfig.{Conf, Configured}
import scala.meta._
import scalafix.v1._

final class MultilineAssertion(additionalAssertions: Set[String], additionalExceptionAssertions: Set[String])
    extends SemanticRule("MultilineAssertion") {
  def this() = this(Set.empty, Set.empty)

  override def withConfiguration(config: Configuration): Configured[Rule] =
    config.conf.getOrElse("MultilineAssertion")(Conf.Obj(Nil): Conf) match {
      case Configured.Ok(settings) =>
        (settings.getOrElse("additionalAssertions")(List.empty[String]),
          settings.getOrElse("additionalExceptionAssertions")(List.empty[String])) match {
          case (Configured.Ok(assertions), Configured.Ok(exceptions)) =>
            Configured.ok(new MultilineAssertion(assertions.toSet, exceptions.toSet))
          case (error: Configured.NotOk, _) => error
          case (_, error: Configured.NotOk) => error
        }
      case error: Configured.NotOk => error
    }

  private val exceptionApis = Map(
    "org/scalatest/Assertions#" -> Set("intercept", "assertThrows")
  )

  private val assertionApis = Map(
    "org/scalatest/Assertions#" -> Set("assert", "assertResult", "assertDoesNotCompile", "assertCompiles", "assertTypeError"),
    "org/scalatest/matchers/should/Matchers#" -> Set("shouldBe", "shouldEqual"),
    "org/scalatest/matchers/must/Matchers#" -> Set("mustBe", "mustEqual"),
    "org/scalatest/matchers/dsl/ResultOfNotWordForAny#" -> Set("apply", "be", "equal")
  )

  private val matcherEntrypoints = Map(
    "org/scalatest/matchers/should/Matchers#" -> Set("should", "shouldNot"),
    "org/scalatest/matchers/must/Matchers#" -> Set("must", "mustNot")
  )

  private val matcherOperands = Map(
    "org/scalatest/matchers/dsl/MatcherWords#" -> Set("equal"),
    "org/scalatest/matchers/dsl/BeWord#" -> Set("apply"),
    "org/scalatest/matchers/dsl/NotWord#" -> Set("equal")
  )

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case call: Term.Apply if DesignSignal.multiline(call) && !appliedAgain(call) =>
        report(call, targetSymbol(call.fun), firstArguments(call))
      case call: Term.ApplyInfix if DesignSignal.multiline(call) && !appliedAgain(call) =>
        report(call, call.op.symbol.value, call.argClause.values)
    }.asPatch

  private def report(call: Term, symbol: String, arguments: List[Term])(implicit doc: SemanticDocument): Patch =
    if (additionalExceptionAssertions(symbol) || matches(exceptionApis, symbol) ||
        munit(symbol, Set("intercept", "interceptMessage")))
      DesignSignal.error(call, "Multiline exception assertion. Possible smells: setup that can throw inside the check; several operations under test.")
    else if (additionalAssertions(symbol) || matches(assertionApis, symbol) ||
        (matches(matcherEntrypoints, symbol) && arguments.exists(supportedMatcher)) ||
        munit(symbol, Set("assert", "assertEquals", "assertNotEquals", "assertNoDiff")))
      DesignSignal.error(call, "Multiline assertion. Possible smells: setup or actions inside the check; an expected value built inside the check; several outcomes in one check.")
    else Patch.empty

  private def supportedMatcher(operand: Term)(implicit doc: SemanticDocument): Boolean =
    matches(matcherOperands, targetSymbol(operand)) || (operand match {
      case application: Term.Apply => application.fun.symbol.value == "org/scalatest/matchers/dsl/MatcherWords#be."
      case _ => false
    })

  @annotation.tailrec
  private def firstArguments(call: Term.Apply): List[Term] =
    call.fun match {
      case inner: Term.Apply => firstArguments(inner)
      case _ => call.argClause.values
    }

  private def matches(apis: Map[String, Set[String]], symbol: String): Boolean =
    apis.exists { case (owner, names) => names.exists(name => symbol.startsWith(s"$owner$name(")) }

  private def munit(symbol: String, names: Set[String]): Boolean =
    symbol.startsWith("munit/") && names.exists(name => symbol.contains(s"#$name("))

  @annotation.tailrec
  private def appliedAgain(term: Term): Boolean =
    term.parent match {
      case Some(parent: Term.ApplyType) if parent.fun eq term => appliedAgain(parent)
      case Some(parent: Term.Apply) => parent.fun eq term
      case _ => false
    }

  @annotation.tailrec
  private def targetSymbol(term: Term)(implicit doc: SemanticDocument): String =
    term match {
      case call: Term.Apply => targetSymbol(call.fun)
      case call: Term.ApplyType => targetSymbol(call.fun)
      case call: Term.ApplyInfix => call.op.symbol.value
      case target => target.symbol.value
    }
}
