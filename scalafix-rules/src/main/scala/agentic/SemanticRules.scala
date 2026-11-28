package agentic

import scala.meta._
import scalafix.v1._

final class NoPredefRequire extends SemanticRule("NoPredefRequire") {
  private val requireMethod = SymbolMatcher.normalized("scala/Predef.require.")

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case call: Term.Apply if requireMethod.matches(call.fun.symbol) =>
        report(call)
      case call: Term.ApplyInfix if requireMethod.matches(call.op.symbol) =>
        report(call)
    }.asPatch

  private def report(call: Term) =
    DesignSignal.error(call,
      "Hidden exception: look for unowned invariants or narrowing before validation. Validate at the boundary or in the type; keep rejection explicit.")
}

final class MultilineEitherCond extends SemanticRule("MultilineEitherCond") {
  private val cond = SymbolMatcher.exact("scala/util/Either.cond().")

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case call: Term.Apply if DesignSignal.multiline(call) && cond.matches(call.fun.symbol) =>
        DesignSignal.error(call,
          "Multiline Either.cond: check for repeated validation, combined decisions, or branch work. Preserve branch laziness.")
    }.asPatch
}

class OptionEitherBindingNames extends SemanticRule("OptionEitherBindingNames") {
  private val optionGuidance = "Use maybeX for optional facts. Check that absence is not hiding a failure."
  private val eitherGuidance = "Use a Result suffix for Either. Use named cases for distinct business outcomes."
  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case name: Pat.Var => check(name.name)
      case parameter: Term.Param => check(parameter.name)
    }.asPatch

  private def check(name: Name)(implicit doc: SemanticDocument): Patch =
    name.symbol.info.map(_.signature).map {
      case ValueSignature(tpe) => ValueSignature(bindingType(tpe))
      case other => other
    } match {
      case Some(ValueSignature(TypeRef(_, symbol, arguments))) =>
        symbol.value match {
          case "scala/Option#" if !name.value.matches("maybe[A-Z].*") && !genericExtensionReceiver(name, arguments) =>
            DesignSignal.error(name, optionGuidance)
          case "scala/util/Either#" if !name.value.endsWith("Result") && !genericExtensionReceiver(name, arguments) =>
            DesignSignal.error(name, eitherGuidance)
          case "scala/Some#" if !name.value.matches("maybe[A-Z].*") =>
            DesignSignal.error(name, optionGuidance)
          case "scala/util/Left#" | "scala/util/Right#" if !name.value.endsWith("Result") =>
            DesignSignal.error(name, eitherGuidance)
          case _ => Patch.empty
        }
      case Some(ValueSignature(SingleType(_, symbol))) if symbol.value == "scala/None." && !name.value.matches("maybe[A-Z].*") =>
        DesignSignal.error(name, optionGuidance)
      case _ => Patch.empty
    }

  private def bindingType(tpe: SemanticType, visited: Set[Symbol] = Set.empty,
      arguments: Map[Symbol, SemanticType] = Map.empty)(implicit doc: SemanticDocument): SemanticType =
    tpe match {
      case ByNameType(result) => bindingType(result, visited, arguments)
      case TypeRef(prefix, symbol, parameters) if !visited(symbol) =>
        val actual = parameters.map {
          case ref @ TypeRef(_, parameter, Nil) => arguments.getOrElse(parameter, ref)
          case other => other
        }
        arguments.get(symbol).orElse {
          symbol.info.filterNot(_.isOpaque).flatMap(_.signature match {
            case TypeSignature(formals, lower, upper) if lower == upper && formals.size == actual.size =>
              Some(bindingType(upper, visited + symbol, arguments ++ formals.map(_.symbol).zip(actual)))
            case _ => None
          })
        }.getOrElse(TypeRef(prefix, symbol, actual))
      case other => other
    }

  private def genericExtensionReceiver(name: Name, arguments: List[SemanticType])(implicit doc: SemanticDocument): Boolean =
    name.parent.flatMap(_.parent).exists {
      case clause: Term.ParamClause if clause.mod.isEmpty =>
        clause.parent.flatMap(_.parent).exists(_.is[Defn.ExtensionGroup]) && arguments.nonEmpty && arguments.forall {
          case TypeRef(_, symbol, Nil) => symbol.info.exists(_.isTypeParameter)
          case _ => false
        }
      case _ => false
    }
}
