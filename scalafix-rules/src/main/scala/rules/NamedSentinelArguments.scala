package rules

import metaconfig.Configured
import scala.meta._
import scalafix.v1._

final class NamedSentinelArguments private (projectSymbols: Set[Symbol]) extends SemanticRule("NamedSentinelArguments") {
  def this() = this(Set.empty)

  override def withConfiguration(config: Configuration): Configured[Rule] = {
    val symbols = Set.newBuilder[Symbol]
    ProjectSemanticDocuments.foreach(config.scalacClasspath.map(_.toNIO)) { document =>
      document.symbols.iterator.map(info => Symbol(info.symbol)).filterNot(_.isLocal).foreach(symbols += _)
    }
    Configured.ok(new NamedSentinelArguments(symbols.result()))
  }

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case call: Term.Apply =>
        val symbol = call.fun.symbol
        val projectCall = inRootPackage(call, symbol)
        val arguments = call.argClause.values
        if (symbol.value.startsWith("scala/util/Either.cond("))
          check(arguments, boolean = false, sentinel = _.is[Lit.Unit])
        else check(arguments, boolean = projectOwned(callTarget(call.fun)), sentinel = argument => projectCall && opaque(argument))
      case Term.New(init) if projectOwned(init.tpe.symbol) =>
        init.argClauses.map(clause => check(clause.values, boolean = true, sentinel = _ => false)).asPatch
    }.asPatch

  private def projectOwned(symbol: Symbol): Boolean =
    symbol.isLocal || projectSymbols(symbol)

  @annotation.tailrec
  private def callTarget(term: Term)(implicit doc: SemanticDocument): Symbol =
    term match {
      case call: Term.Apply => callTarget(call.fun)
      case call: Term.ApplyType => callTarget(call.fun)
      case target => target.symbol
    }

  private def check(arguments: List[Term], boolean: Boolean, sentinel: Term => Boolean): Patch =
    if (arguments.size < 2) Patch.empty
    else arguments.collect {
      case argument if boolean && booleanLiteral(argument) =>
        DesignSignal.error(argument, "Positional Boolean literal hides its parameter role. Possible smells: a flag that selects behavior; a primitive instead of a domain type.")
      case argument if sentinel(argument) =>
        DesignSignal.error(argument,
          "Positional empty, zero or Unit value hides its parameter role. Possible smells: an API that asks for more than it needs; an empty value that stands for a separate case; a primitive instead of a domain type.")
    }.asPatch

  private def inRootPackage(tree: Tree, symbol: Symbol): Boolean =
    rootPackage(tree).exists(prefix => symbol.value.startsWith(s"$prefix/"))

  private def rootPackage(tree: Tree): Option[String] =
    tree.parent.flatMap { parent =>
      rootPackage(parent).orElse(parent match {
        case pkg: Pkg => Some(pkg.ref.syntax.takeWhile(_ != '.'))
        case _ => None
      })
  }

  @annotation.tailrec
  private def booleanLiteral(argument: Term): Boolean =
    argument match {
      case _: Lit.Boolean => true
      case ascribed: Term.Ascribe => booleanLiteral(ascribed.expr)
      case _ => false
    }

  private def opaque(argument: Term)(implicit doc: SemanticDocument): Boolean =
    argument match {
      case Lit.Int(0) | Lit.Long(0L) | Lit.String("") | _: Lit.Unit => true
      case Lit.Float(value) => value.toFloat == 0.0f
      case Lit.Double(value) => value.toDouble == 0.0d
      case typed: Term.ApplyType => opaque(typed.fun)
      case _ =>
        val symbol = argument.symbol.value
        symbol == "scala/None." || symbol == "scala/package.Nil." ||
          symbol.startsWith("scala/Option.empty(")
    }
}
