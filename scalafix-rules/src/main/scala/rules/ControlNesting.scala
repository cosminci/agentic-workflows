package rules

import metaconfig.{Configured, Conf}
import scala.meta._
import scalafix.v1._

final class ControlNesting private (limit: Int) extends SemanticRule("ControlNesting") {
  def this() = this(3)

  override def withConfiguration(config: Configuration): Configured[Rule] =
    config.conf.getOrElse("ControlNesting")(Conf.Obj(Nil): Conf)
      .andThen(DesignSignal.limit(_, limit))
      .map(new ControlNesting(_))

  override def fix(implicit doc: SemanticDocument): Patch =
    check(doc.tree, depth = 0)

  private def check(tree: Tree, depth: Int)(implicit doc: SemanticDocument): Patch = tree match {
    case _: Defn.Def | _: Defn.Given | _: Defn.GivenAlias | _: Ctor.Secondary | _: Template =>
      tree.children.map(child => check(child, depth = 0)).asPatch
    case call: Term.Apply if MUnitTestRegistration.body(call).nonEmpty =>
      val body = MUnitTestRegistration.body(call).get
      check(body, depth = 0) +
        (call.fun :: call.argClause.values.dropRight(1).toList).map(child => check(child, depth)).asPatch
    case branch: Term.If => checkIf(branch, depth, isElseIf = false)
    case matchTree: Term.Match => enter(matchTree, depth, matchTree.children)
    case matchTree: Term.SelectMatch => enter(matchTree, depth, matchTree.children)
    case function @ (_: Term.Function | _: Term.ContextFunction | _: Term.AnonymousFunction |
        _: Term.PartialFunction) if addsLevel(function) =>
      enter(function, depth, function.children)
    case _: Term.Try | _: Term.TryWithHandler | _: Term.For | _: Term.ForYield | _: Term.While | _: Term.Do =>
      enter(tree, depth, tree.children)
    case _ => tree.children.map(child => check(child, depth)).asPatch
  }

  private def checkIf(branch: Term.If, depth: Int, isElseIf: Boolean)(implicit doc: SemanticDocument): Patch =
    (if (isElseIf) Patch.empty else report(branch, depth + 1)) +
      check(branch.cond, depth + 1) +
      check(branch.thenp, depth + 1) +
      (branch.elsep match {
        case next: Term.If => checkIf(next, depth, isElseIf = true)
        case otherwise => check(otherwise, depth + 1)
      })

  private def containsDecision(tree: Tree): Boolean = tree match {
    case _: Defn.Def | _: Defn.Given | _: Defn.GivenAlias | _: Ctor.Secondary | _: Template => false
    case _: Term.If | _: Term.Match | _: Term.SelectMatch | _: Term.Try | _: Term.TryWithHandler |
        _: Term.For | _: Term.ForYield | _: Term.While | _: Term.Do => true
    case _: Term.Function | _: Term.ContextFunction | _: Term.AnonymousFunction | _: Term.PartialFunction =>
      addsLevel(tree)
    case _ => tree.children.exists(containsDecision)
  }

  // A callback adds a level when it decides something itself or wraps a structure that does.
  private def addsLevel(function: Tree): Boolean = function match {
    case function: Term.Function => containsDecision(function.body)
    case function: Term.ContextFunction => containsDecision(function.body)
    case function: Term.AnonymousFunction => containsDecision(function.body)
    case partial: Term.PartialFunction =>
      partial.cases.size > 1 ||
        partial.cases.exists(c => c.cond.nonEmpty || Patterns.isRefutable(c.pat) || containsDecision(c.body))
    case _ => false
  }

  private def enter(tree: Tree, depth: Int, children: List[Tree])(implicit doc: SemanticDocument): Patch =
    report(tree, depth + 1) + children.map(child => check(child, depth + 1)).asPatch

  private def report(tree: Tree, depth: Int): Patch =
    if (depth == limit + 1)
      DesignSignal.error(tree, s"Control nesting reaches $depth levels (maximum $limit). Possible smells: mixed abstraction levels; failures handled inline instead of propagated; the types allow invalid states; several test scenarios in one test.")
    else Patch.empty
}
