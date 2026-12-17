package rules

import scala.meta._
import scalafix.v1._

final class ControlNesting extends SemanticRule("ControlNesting") {
  private val limit = 3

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
    case function: Term.Function if containsDecision(function.body) =>
      enter(function, depth, List(function.body))
    case function: Term.ContextFunction if containsDecision(function.body) =>
      enter(function, depth, List(function.body))
    case function: Term.AnonymousFunction if containsDecision(function.body) =>
      enter(function, depth, List(function.body))
    case function: Term.PartialFunction if function.cases.size > 1 || function.cases.exists(c =>
        c.cond.nonEmpty || containsDecision(c.body)) =>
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
    case block: Term.Block if block.stats.size == 1 => containsDecision(block.stats.head)
    case _: Term.Block | _: Term.If | _: Term.Match | _: Term.SelectMatch | _: Term.Try | _: Term.TryWithHandler |
        _: Term.For | _: Term.ForYield | _: Term.While | _: Term.Do => true
    case _: Term.Function | _: Term.ContextFunction | _: Term.AnonymousFunction | _: Term.PartialFunction => false
    case _ => tree.children.exists(containsDecision)
  }

  private def enter(tree: Tree, depth: Int, children: List[Tree])(implicit doc: SemanticDocument): Patch =
    report(tree, depth + 1) + children.map(child => check(child, depth + 1)).asPatch

  private def report(tree: Tree, depth: Int): Patch =
    if (depth == limit + 1)
      DesignSignal.error(tree, s"Control nesting reaches $depth levels (maximum $limit). Separate the decisions at their owners.")
    else Patch.empty
}
