package rules

import scala.meta._
import scalafix.v1._

final class ControlNesting extends SyntacticRule("ControlNesting") {
  private val limit = 3

  override def fix(implicit doc: SyntacticDocument): Patch =
    check(doc.tree, depth = 0)

  private def check(tree: Tree, depth: Int): Patch = tree match {
    case _: Defn.Def | _: Ctor.Secondary | _: Template =>
      tree.children.map(child => check(child, depth = 0)).asPatch
    case branch: Term.If =>
      enter(branch, depth, branch.cond :: branch.thenp :: Nil) +
        (branch.elsep match {
          case next: Term.If => check(next, depth)
          case otherwise => check(otherwise, depth + 1)
        })
    case function: Term.Function if containsDecision(function.body) =>
      enter(function, depth, List(function.body))
    case function: Term.ContextFunction if containsDecision(function.body) =>
      enter(function, depth, List(function.body))
    case function: Term.AnonymousFunction if containsDecision(function.body) =>
      enter(function, depth, List(function.body))
    case function: Term.PartialFunction if function.cases.size > 1 || function.cases.exists(c =>
        c.cond.nonEmpty || containsDecision(c.body)) =>
      enter(function, depth, function.children)
    case _: Term.Match | _: Term.Try | _: Term.TryWithHandler | _: Term.For | _: Term.ForYield | _: Term.While | _: Term.Do =>
      enter(tree, depth, tree.children)
    case _ => tree.children.map(child => check(child, depth)).asPatch
  }

  private def containsDecision(tree: Tree): Boolean = tree match {
    case _: Defn.Def | _: Ctor.Secondary | _: Template => false
    case block: Term.Block if block.stats.size == 1 => containsDecision(block.stats.head)
    case _: Term.Block | _: Term.If | _: Term.Match | _: Term.Try | _: Term.TryWithHandler |
        _: Term.For | _: Term.ForYield | _: Term.While | _: Term.Do => true
    case _: Term.Function | _: Term.ContextFunction | _: Term.AnonymousFunction | _: Term.PartialFunction => false
    case _ => tree.children.exists(containsDecision)
  }

  private def enter(tree: Tree, depth: Int, children: List[Tree]): Patch =
    report(tree, depth + 1) + children.map(child => check(child, depth + 1)).asPatch

  private def report(tree: Tree, depth: Int): Patch =
    if (depth == limit + 1)
      DesignSignal.error(tree, s"Control nesting reaches $depth levels (maximum $limit). Separate the decisions at their owners.")
    else Patch.empty
}
