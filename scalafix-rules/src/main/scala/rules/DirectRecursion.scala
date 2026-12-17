package rules

import scala.meta._
import scalafix.v1._

private object DirectRecursion {
  def isRecursive(definition: Defn.Def)(implicit doc: SemanticDocument): Boolean = {
    val method = definition.name.symbol
    val requiredClauses = definition.paramClauseGroups.map(_.paramClauses.size).sum
    !method.isNone && requiredClauses > 0 && !isExtension(definition) &&
      containsSelfCall(definition.body, method, requiredClauses)
  }

  private def isExtension(definition: Defn.Def) = definition.parent.exists {
    case _: Defn.ExtensionGroup => true
    case block: Term.Block => block.parent.exists(_.is[Defn.ExtensionGroup])
    case _ => false
  }

  private def containsSelfCall(tree: Tree, method: Symbol, requiredClauses: Int)(implicit doc: SemanticDocument): Boolean =
    tree match {
      case _: Defn.Def | _: Defn.GivenAlias | _: Ctor.Secondary | _: Template => false
      case anonymous: Term.NewAnonymous =>
        anonymous.templ.inits.exists(containsSelfCall(_, method, requiredClauses))
      case call: Term.Apply if appliesSelf(call, method, requiredClauses) => true
      case _ => tree.children.exists(containsSelfCall(_, method, requiredClauses))
    }

  @annotation.tailrec
  private def appliesSelf(term: Term, method: Symbol, remainingClauses: Int)(implicit doc: SemanticDocument): Boolean =
    term match {
      case call: Term.Apply => appliesSelf(call.fun, method, remainingClauses - 1)
      case typed: Term.ApplyType => appliesSelf(typed.fun, method, remainingClauses)
      case name: Term.Name => remainingClauses <= 0 && name.symbol == method
      case Term.Select(_: Term.This, name) => remainingClauses <= 0 && name.symbol == method
      case _ => false
    }
}
