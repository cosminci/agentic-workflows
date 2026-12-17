package rules

import metaconfig.Configured
import scala.meta._
import scalafix.v1._

final class CognitiveComplexity private (recursion: RecursiveMethods) extends SemanticRule("CognitiveComplexity") {
  def this() = this(RecursiveMethods.empty)

  private val limit = 15

  override def withConfiguration(config: Configuration): Configured[Rule] =
    config.conf.getOrElse("dialectOverride")(Map.empty[String, Boolean]).andThen { overrides =>
      val dialect = dialects.Scala3Future.withAllowCaptureChecking(overrides.getOrElse("allowCaptureChecking", false))
      RecursiveMethods.read(config.scalacClasspath.map(_.toNIO), dialect) match {
        case Right(methods) => Configured.ok(new CognitiveComplexity(methods))
        case Left(message) => Configured.error(message)
      }
    }

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case test: Term.Apply if MUnitTestRegistration.body(test).nonEmpty =>
        val total = score(MUnitTestRegistration.body(test).get, 0)
        if (total > limit) report(MUnitTestRegistration.name(test), total) else Patch.empty
      case definition: Defn.Def =>
        val base = score(definition.body, 0)
        if (base < limit) Patch.empty
        else report(definition.name, base + (if (recursion.contains(definition.name, doc.input)) 1 else 0))
      case ctor: Ctor.Secondary => report(ctor.name, scoreChildren(ctor, 0))
      case value: Defn.Val if !hasBodyOwner(value) => report(value.pats.head, score(value.rhs, 0))
      case variable: Defn.Var if !hasBodyOwner(variable) =>
        report(variable.pats.head, score(variable.body, 0))
      case given: Defn.GivenAlias =>
        val anchor = if (given.name.is[Name.Anonymous]) given.decltpe else given.name
        report(anchor, score(given.body, 0))
    }.asPatch

  private def hasBodyOwner(tree: Tree)(implicit doc: SemanticDocument): Boolean = tree.parent.exists {
    case call: Term.Apply if MUnitTestRegistration.body(call).nonEmpty => true
    case _: Template | _: Source | _: Pkg => false
    case _: Defn.Def | _: Defn.Val | _: Defn.Var | _: Defn.GivenAlias | _: Ctor.Secondary => true
    case parent => hasBodyOwner(parent)
  }

  private def report(anchor: Tree, total: Int): Patch =
    if (total > limit)
      DesignSignal.error(anchor, s"Cognitive complexity is $total (maximum $limit). Separate independently changing decisions.")
    else Patch.empty

  private def score(tree: Tree, depth: Int)(implicit doc: SemanticDocument): Int = tree match {
    case branch: Term.If => scoreIf(branch, depth, isElseIf = false)
    case attempt: Term.Try =>
      score(attempt.expr, depth) +
        (if (attempt.cases.nonEmpty) 1 + depth + attempt.cases.map(score(_, depth + 1)).sum else 0) +
        attempt.finallyp.map(score(_, depth)).getOrElse(0)
    case attempt: Term.TryWithHandler =>
      score(attempt.expr, depth) + 1 + depth + score(attempt.catchp, depth + 1) +
        attempt.finallyp.map(score(_, depth)).getOrElse(0)
    case partial: Term.PartialFunction if isBranching(partial) =>
      1 + depth + scoreChildren(partial, depth + 1)
    case _: Term.Match | _: Term.SelectMatch | _: Term.For | _: Term.ForYield | _: Term.While | _: Term.Do |
        _: Enumerator.Guard =>
      1 + depth + scoreChildren(tree, depth + 1)
    case branch: Case =>
      branch.cond.map(test => 1 + depth + score(test, depth + 1)).getOrElse(0) + score(branch.body, depth)
    case _: Defn.Def | _: Defn.GivenAlias => 0
    case _: Term.Function | _: Term.ContextFunction | _: Term.PartialFunction | _: Term.AnonymousFunction =>
      scoreChildren(tree, depth + 1)
    case call: Term.Apply if MUnitTestRegistration.body(call).nonEmpty => 0
    case call: Term if binaryLogical(call).nonEmpty => scoreLogical(call, depth)
    case call: Term.Apply if !call.fun.is[Term.Apply] &&
        call.fun.symbol.owner.value == "scala/util/boundary." && call.fun.symbol.displayName == "break" =>
      1 + scoreChildren(call, depth)
    case _: Template => 0
    case _ => scoreChildren(tree, depth)
  }

  private def scoreIf(branch: Term.If, depth: Int, isElseIf: Boolean)(implicit doc: SemanticDocument): Int = {
    val increment = if (isElseIf) 1 else 1 + depth
    val otherwise = branch.elsep match {
      case next: Term.If => scoreIf(next, depth, isElseIf = true)
      case absent if absent.pos == Position.None || absent.pos.start == absent.pos.end => 0
      case alternative => 1 + score(alternative, depth + 1)
    }
    increment + score(branch.cond, depth + 1) + score(branch.thenp, depth + 1) + otherwise
  }

  private def scoreChildren(tree: Tree, depth: Int)(implicit doc: SemanticDocument): Int =
    tree.children.map(score(_, depth)).sum

  private def isBranching(partial: Term.PartialFunction): Boolean =
    partial.cases.size > 1 || partial.cases.exists(c => c.cond.nonEmpty || isRefutable(c.pat))

  private def isRefutable(pattern: Pat): Boolean = pattern match {
    case _: Pat.Var | _: Pat.Wildcard => false
    case tuple: Pat.Tuple => tuple.args.exists(isRefutable)
    case Pat.Bind(_, nested) => isRefutable(nested)
    case _ => true
  }

  private def scoreLogical(root: Term, depth: Int)(implicit doc: SemanticDocument): Int = {
    def flatten(term: Term): List[Either[Term, String]] = binaryLogical(term) match {
      case Some((left, operator, right)) => flatten(left) ::: Right(operator) :: flatten(right)
      case None => List(Left(term))
    }
    val parts = flatten(root)
    val operators = parts.collect { case Right(operator) => operator }
    val runs = operators.zip(None :: operators.map(Some(_))).count { case (current, previous) => !previous.contains(current) }
    runs + parts.collect { case Left(term) => score(term, depth) }.sum
  }

  private def binaryLogical(term: Term)(implicit doc: SemanticDocument): Option[(Term, String, Term)] = term match {
    case call: Term.ApplyInfix if isBooleanOperator(call.op) =>
      call.argClause.values.headOption.map(right => (call.lhs, call.op.value, right))
    case call: Term.Apply => call.fun match {
      case select: Term.Select if isBooleanOperator(select.name) =>
        call.argClause.values.headOption.map(right => (select.qual, select.name.value, right))
      case _ => None
    }
    case _ => None
  }

  private def isBooleanOperator(name: Term.Name)(implicit doc: SemanticDocument): Boolean =
    (name.value == "&&" || name.value == "||") && name.symbol.owner.value == "scala/Boolean#"
}
