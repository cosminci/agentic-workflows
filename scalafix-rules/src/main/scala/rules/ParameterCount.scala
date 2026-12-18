package rules

import metaconfig.{Configured, Conf}
import scala.meta._
import scala.meta.internal.{semanticdb => s}
import scalafix.internal.v1.SymtabFromProtobuf
import scalafix.v1._

final class ParameterCount private (limit: Int, additionalCapabilities: Set[String], projectAliases: Map[String, s.Signature])
    extends SemanticRule("ParameterCount") {
  def this() = this(5, Set.empty, Map.empty)

  private val capabilities = additionalCapabilities ++ Set(
    "scala/math/Ordering#", "scala/math/Equiv#", "scala/math/Numeric#", "scala/math/Fractional#", "scala/math/Integral#",
    "scala/package.Ordering#", "scala/package.Equiv#", "scala/package.Numeric#",
    "scala/package.Fractional#", "scala/package.Integral#",
    "scala/reflect/ClassTag#", "scala/deriving/Mirror#", "scala/deriving/Mirror.Product#", "scala/deriving/Mirror.Sum#",
    "scala/deriving/Mirror.ProductOf#", "scala/deriving/Mirror.SumOf#",
    "scala/CanEqual#", "scala/ValueOf#", "scala/reflect/TypeTest#", "scala/reflect/Typeable#", "scala/util/NotGiven#",
    "scala/`<:<`#", "scala/`=:=`#",
    "cats/kernel/Eq#", "cats/kernel/Order#", "cats/kernel/Semigroup#", "cats/kernel/Monoid#",
    "cats/Functor#", "cats/Applicative#", "cats/Monad#", "cats/MonadError#",
    "cats/effect/kernel/Sync#", "cats/effect/kernel/Async#", "cats/effect/kernel/GenConcurrent#",
    "cats/effect/kernel/GenTemporal#", "cats/effect/kernel/MonadCancel#", "cats/effect/kernel/Clock#",
    "cats/package.MonadThrow#",
    "cats/effect/package.Async#", "cats/effect/package.Sync#", "cats/effect/package.Concurrent#",
    "cats/effect/package.Temporal#", "cats/effect/package.MonadCancelThrow#",
    "cats/effect/kernel/package.MonadCancelThrow#",
    "cats/effect/kernel/package.Concurrent#", "cats/effect/kernel/package.Temporal#",
    "cats/effect/kernel/package.Spawn#", "cats/effect/package.Spawn#",
    "cats/effect/package.Clock#", "cats/effect/package.MonadCancel#",
    "cats/package.ApplicativeThrow#",
    "cats/ApplicativeError#", "cats/Parallel#", "cats/Show#", "cats/kernel/Hash#",
    "cats/effect/kernel/GenSpawn#", "cats/effect/std/Console#", "cats/effect/std/Random#", "cats/effect/std/UUIDGen#",
    "fs2/io/file/Files#", "fs2/io/net/Network#", "fs2/io/process/Processes#", "fs2/compression/Compression#",
    "org/typelevel/log4cats/Logger#", "org/typelevel/log4cats/StructuredLogger#"
  )

  override def withConfiguration(config: Configuration): Configured[Rule] =
    config.conf.getOrElse("ParameterCount")(Conf.Obj(Nil): Conf) match {
      case Configured.Ok(settings) =>
        DesignSignal.limit(settings, limit).product(settings.getOrElse("additionalCapabilities")(List.empty[String])).map {
          case (max, symbols) =>
            new ParameterCount(max, symbols.toSet, ParameterCount.projectAliases(config.scalacClasspath.map(_.toNIO)))
        }
      case error: Configured.NotOk => error
    }

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case definition: Defn.Def => checkGroups(definition.name, extensionGroups(definition) ++ definition.paramClauseGroups)
      case declaration: Decl.Def => checkGroups(declaration.name, extensionGroups(declaration) ++ declaration.paramClauseGroups)
      case given: Defn.Given => checkGroups(given.name, given.paramClauseGroups)
      case given: Defn.GivenAlias => checkGroups(given.name, given.paramClauseGroups)
      case given: Decl.Given => checkGroups(given.name, given.paramClauseGroups)
      case ctor: Ctor.Secondary => check(ctor.name, ctor.paramClauses)
      case cls: Defn.Class => check(cls.name, cls.ctor.paramClauses, cls.tparamClause.values)
      case enumCase: Defn.EnumCase => check(enumCase.name, enumCase.ctor.paramClauses, enumCase.tparamClause.values)
      case trt: Defn.Trait => check(trt.name, trt.ctor.paramClauses, trt.tparamClause.values)
      case enum: Defn.Enum => check(enum.name, enum.ctor.paramClauses, enum.tparamClause.values)
    }.asPatch

  private def extensionGroups(method: Tree): List[Member.ParamClauseGroup] =
    method.parent.toList.flatMap {
      case group: Defn.ExtensionGroup => group.paramClauseGroup.toList
      case block: Term.Block => block.parent.collect { case group: Defn.ExtensionGroup => group.paramClauseGroup }.flatten.toList
      case _ => Nil
    }

  private def checkGroups(name: Name, groups: List[Member.ParamClauseGroup])(implicit doc: SemanticDocument): Patch =
    check(name, groups.flatMap(_.paramClauses), groups.flatMap(_.tparamClause.values))

  private def isContextual(clause: Term.ParamClause): Boolean =
    clause.mod.exists(mod => mod.is[Mod.Using] || mod.is[Mod.Implicit])

  private def check(name: Name, clauses: Seq[Term.ParamClause], types: List[Type.Param] = Nil)(implicit doc: SemanticDocument): Patch = {
    val count = clauses.map { clause =>
      if (isContextual(clause))
        clause.values.count(p => !providesCapability(p))
      else clause.values.size
    }.sum + types.flatMap(_.bounds.context).count(tpe => !recognizedSyntax(tpe))
    if (count > limit)
      DesignSignal.error(name, s"$count parameters (maximum $limit). Possible smells: the types allow invalid states; a wire DTO instead of a codec for the domain type; a flat product type without logical groups; an API that asks for more than it needs.")
    else Patch.empty
  }

  private def providesCapability(parameter: Term.Param)(implicit doc: SemanticDocument): Boolean = {
    parameter.name.symbol.info.map(_.signature) match {
      case Some(ValueSignature(tpe)) if recognizedType(tpe) => true
      case _ => parameter.decltpe.exists(recognizedSyntax)
    }
  }

  private def recognizedSyntax(tpe: Type)(implicit doc: SemanticDocument): Boolean = tpe match {
    case app: Type.Apply =>
      recognizedSymbol(app.tpe.symbol, app.argClause.values.map(arg => () => recognizedSyntax(arg)), Set.empty, Map.empty)
    case byName: Type.ByName => recognizedSyntax(byName.tpe)
    case intersection: Type.With => recognizedSyntax(intersection.lhs) && recognizedSyntax(intersection.rhs)
    case intersection: Type.ApplyInfix if intersection.op.value == "&" =>
      recognizedSyntax(intersection.lhs) && recognizedSyntax(intersection.rhs)
    case annotated: Type.Annotate => recognizedSyntax(annotated.tpe)
    case capturing: Type.Capturing => recognizedSyntax(capturing.tpe)
    case refinement: Type.Refine => refinement.tpe.exists(recognizedSyntax)
    case alias: Type.BoundsAlias => recognizedSyntax(alias.bounds)
    case lambda: Type.Lambda => recognizedSyntax(lambda.tpe)
    case ref if ref.productPrefix == "And" =>
      val members = ref.children.collect { case member: Type => member }
      members.nonEmpty && members.forall(recognizedSyntax)
    case ref => recognizedSymbol(ref.symbol, Nil, Set.empty, Map.empty)
  }

  // Alias parameters resolve lazily to their arguments' recognition in the caller's scope.
  private type Bindings = Map[Symbol, () => Boolean]

  private def recognizedType(tpe: SemanticType, seen: Set[Symbol] = Set.empty, bindings: Bindings = Map.empty)
      (implicit doc: SemanticDocument): Boolean =
    tpe match {
      case TypeRef(_, symbol, args) =>
        recognizedSymbol(symbol, args.map(arg => () => recognizedType(arg, seen, bindings)), seen, bindings)
      case ByNameType(underlying) => recognizedType(underlying, seen, bindings)
      case IntersectionType(types) => types.forall(recognizedType(_, seen, bindings))
      case WithType(types) => types.forall(recognizedType(_, seen, bindings))
      case AnnotatedType(_, underlying) => recognizedType(underlying, seen, bindings)
      case StructuralType(underlying, _) => recognizedType(underlying, seen, bindings)
      case _ => false
    }

  private def recognizedSymbol(symbol: Symbol, arguments: List[() => Boolean], seen: Set[Symbol], bindings: Bindings)
      (implicit doc: SemanticDocument): Boolean =
    bindings.get(symbol) match {
      case Some(recognize) => recognize()
      case None =>
        capabilities(symbol.value) || (!symbol.isNone && !seen(symbol) && signature(symbol).exists {
          case TypeSignature(parameters, lower, upper) if lower == upper =>
            recognizedType(upper, seen + symbol, bindings ++ parameters.map(_.symbol).zip(arguments))
          case _ => false
        })
    }

  // The classpath symbol table cannot read Scala 3 aliases from other files, so project SemanticDB supplies them.
  private def signature(symbol: Symbol)(implicit doc: SemanticDocument): Option[Signature] =
    symbol.info match {
      case Some(info) => Option.unless(info.isOpaque)(info.signature)
      case None => projectAliases.get(symbol.value).map(SymtabFromProtobuf(doc).ssignature)
    }
}

private object ParameterCount {
  def projectAliases(classpath: List[java.nio.file.Path]): Map[String, s.Signature] = {
    val aliases = Map.newBuilder[String, s.Signature]
    ProjectSemanticDocuments.foreach(classpath) { document =>
      document.symbols.foreach { info =>
        info.signature match {
          case signature: s.TypeSignature if !Symbol(info.symbol).isLocal &&
              (info.properties & s.SymbolInformation.Property.OPAQUE.value) == 0 &&
              signature.lowerBound == signature.upperBound =>
            aliases += info.symbol -> signature
          case _ =>
        }
      }
    }
    aliases.result()
  }
}
