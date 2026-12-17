package rules

import java.net.URI
import java.nio.file.Path
import scala.collection.mutable
import scala.meta._
import scala.meta.internal.semanticdb.{ApplyTree, IdTree, MethodSignature, OriginalTree, Range, SymbolInformation, SymbolOccurrence, TextDocument}
import scalafix.v1.Symbol

private final class RecursiveMethods private (
    edges: Map[RecursiveMethods.Method, Set[RecursiveMethods.Method]],
    sources: Set[RecursiveMethods.SourceKey],
    definitions: Map[RecursiveMethods.DefinitionLocation, RecursiveMethods.Method]
) {
  import RecursiveMethods.{DefinitionLocation, Method}

  def contains(name: Name, source: Input): Boolean =
    sources.find(key =>
      (source.syntax == key.path || source.syntax.endsWith(s"/${key.path}")) && source.text == key.text
    ).exists { key =>
      RecursiveMethods.ranges(name).iterator
        .flatMap(range => definitions.get(DefinitionLocation(key, range)))
        .exists(reachesSelf)
    }

  private def reachesSelf(start: Method): Boolean = {
    val pending = mutable.ArrayDeque.from(edges.getOrElse(start, Set.empty))
    val seen = mutable.HashSet.empty[Method]
    while (pending.nonEmpty) {
      val next = pending.removeLast()
      if (next == start) return true
      if (seen.add(next)) pending ++= edges.getOrElse(next, Set.empty)
    }
    false
  }
}

private object RecursiveMethods {
  private final case class SourceKey(path: String, text: String)
  private final case class DefinitionLocation(source: SourceKey, range: Range)
  private final case class ExtensionKey(source: SourceKey, range: Range)
  private final case class Method(symbol: Symbol, localSource: Option[SourceKey])
  private sealed trait Receiver
  private object Receiver {
    case object Bare extends Receiver
    case object Operand extends Receiver
    case object Enclosing extends Receiver
    final case class Qualified(qualifier: Option[Method]) extends Receiver
  }
  private final case class Use(method: Method, appliedClauses: Int, receiver: Receiver)
  private final case class Body(
      source: SourceKey,
      method: Method,
      nameRanges: List[Range],
      uses: List[Use],
      explicitClauses: Int,
      receiverClauses: Int,
      extension: Option[ExtensionKey],
      scope: Option[ExtensionKey]
  )

  val empty: RecursiveMethods = new RecursiveMethods(Map.empty, Set.empty, Map.empty)

  def read(classpath: List[Path], dialect: Dialect): Either[String, RecursiveMethods] = {
    val documents = Map.newBuilder[SourceKey, TextDocument]
    ProjectSemanticDocuments.foreach(classpath) { doc =>
      documents += (SourceKey(sourcePath(doc.uri), doc.text) -> doc)
    }
    val sources = documents.result()
    val modules = sources.iterator.flatMap { case (source, doc) =>
      doc.symbols.iterator.collect {
        case info if info.kind == SymbolInformation.Kind.OBJECT || info.kind == SymbolInformation.Kind.PACKAGE_OBJECT =>
          method(Symbol(info.symbol), source)
      }
    }.toSet
    sources.iterator.foldLeft[Either[String, List[Body]]](Right(Nil)) { case (indexed, (source, doc)) =>
      indexed.flatMap(entries => readSource(source, doc, dialect).map(_ ::: entries))
    }.map { bodies =>
      val byMethod = bodies.iterator.map(body => body.method -> body).toMap
      val edges = bodies.iterator.map { body =>
        body.method -> body.uses.iterator.filter { use =>
          byMethod.get(use.method).exists(target => invokes(use, body.scope, target, modules))
        }.map(_.method).toSet
      }.toMap
      val definitions = bodies.iterator.flatMap { body =>
        body.nameRanges.iterator.map(range => DefinitionLocation(body.source, range) -> body.method)
      }.toMap
      new RecursiveMethods(edges, sources.keySet, definitions)
    }
  }

  // A use invokes its target only when it supplies every explicit clause; fewer clauses eta-expand the method.
  private def invokes(use: Use, callerScope: Option[ExtensionKey], target: Body, modules: Set[Method]): Boolean = {
    val receiverSupplied = use.receiver match {
      case Receiver.Operand => true
      case Receiver.Enclosing => false
      case Receiver.Qualified(qualifier) => !qualifier.exists(owner => modules(owner) || owner.symbol.value.endsWith("/"))
      case Receiver.Bare => callerScope.nonEmpty && callerScope == target.extension
    }
    use.appliedClauses >= target.explicitClauses + (if (receiverSupplied) 0 else target.receiverClauses)
  }

  private def readSource(source: SourceKey, doc: TextDocument, dialect: Dialect): Either[String, List[Body]] =
    if (doc.text.isEmpty && doc.occurrences.nonEmpty)
      Left(s"CognitiveComplexity requires -semanticdb-text for ${doc.uri}. Recompile with that scalac option.")
    else dialect(Input.VirtualFile(doc.uri, doc.text)).parse[Source] match {
      case Parsed.Success(tree) =>
        val definitions = occurrences(doc, SymbolOccurrence.Role.DEFINITION)
        val references = occurrences(doc, SymbolOccurrence.Role.REFERENCE)
        val deferred = deferredReferences(doc, definitions.valuesIterator.map(_.value).toSet)
        def find(name: Name, index: Map[Range, Symbol]): Option[Method] =
          ranges(name).iterator.flatMap(index.get).take(1).toList.headOption.map(method(_, source))
        // `this` and `super` name the enclosing template, never the receiver of an extension method.
        def receiver(term: Term): Receiver = term match {
          case _: Term.This | _: Term.Super => Receiver.Enclosing
          case name: Term.Name => Receiver.Qualified(find(name, references))
          case select: Term.Select => Receiver.Qualified(find(select.name, references))
          case _ => Receiver.Qualified(None)
        }
        def use(name: Term.Name, method: Method): Use = name.parent match {
          case Some(infix: Term.ApplyInfix) if infix.op eq name => Use(method, 1, Receiver.Operand)
          case Some(unary: Term.ApplyUnary) if unary.op eq name => Use(method, 0, Receiver.Operand)
          case Some(select: Term.Select) if select.name eq name =>
            Use(method, appliedClauses(select), receiver(select.qual))
          case _ => Use(method, appliedClauses(name), Receiver.Bare)
        }
        def key(group: Defn.ExtensionGroup): ExtensionKey = ExtensionKey(source, ranges(group).head)
        Right(tree.collect {
          case definition: Defn.Def =>
            find(definition.name, definitions).map { method =>
              val uses = List.newBuilder[Use]
              // A context function passed as an argument usually runs at once, like `supervised { loop }`.
              def visit(node: Tree, inArgument: Boolean): Unit = node match {
                case _: Defn.Def =>
                case anonymous: Term.NewAnonymous => anonymous.templ.inits.foreach(visit(_, inArgument))
                case _: Template =>
                case name: Term.Name =>
                  if (inArgument || !ranges(bareTarget(name)).exists(deferred))
                    find(name, references).foreach(target => uses += use(name, target))
                case arguments: Term.ArgClause => arguments.children.foreach(visit(_, inArgument = true))
                case _: Defn.Val | _: Defn.Var => node.children.foreach(visit(_, inArgument = false))
                case _ => node.children.foreach(visit(_, inArgument))
              }
              visit(definition.body, inArgument = false)
              val extension = ownExtension(definition)
              Body(
                source,
                method,
                ranges(definition.name),
                uses.result(),
                explicitClauses(definition.paramClauseGroups.flatMap(_.paramClauses)),
                extension.map(group => explicitClauses(group.paramClauseGroup.toList.flatMap(_.paramClauses))).getOrElse(0),
                extension.map(key),
                extensionScope(definition).map(key)
              )
            }
        }.flatten)
      case error: Parsed.Error => Left(s"CognitiveComplexity could not parse ${doc.uri}: ${error.message}")
    }

  private def method(symbol: Symbol, source: SourceKey): Method = Method(symbol, Option.when(symbol.isLocal)(source))

  private def explicitClauses(clauses: List[Term.ParamClause]): Int =
    clauses.count(clause => !clause.mod.exists(mod => mod.is[Mod.Using] || mod.is[Mod.Implicit]))

  @annotation.tailrec
  private def appliedClauses(term: Term, applied: Int = 0): Int = term.parent match {
    case Some(apply: Term.ApplyType) if apply.fun eq term => appliedClauses(apply, applied)
    case Some(apply: Term.Apply) if apply.fun eq term =>
      appliedClauses(apply, applied + (if (apply.argClause.mod.exists(_.is[Mod.Using])) 0 else 1))
    case _ => applied
  }

  private def ownExtension(definition: Defn.Def): Option[Defn.ExtensionGroup] = definition.parent match {
    case Some(group: Defn.ExtensionGroup) => Some(group)
    case Some(block: Term.Block) => block.parent.collect { case group: Defn.ExtensionGroup => group }
    case _ => None
  }

  // Scala 3 supplies the receiver to bare calls between methods of the same collective extension.
  @annotation.tailrec
  private def extensionScope(tree: Tree): Option[Defn.ExtensionGroup] = tree.parent match {
    case Some(group: Defn.ExtensionGroup) => Some(group)
    case Some(_: Template) | Some(_: Source) | None => None
    case Some(parent) => extensionScope(parent)
  }

  private def occurrences(doc: TextDocument, role: SymbolOccurrence.Role): Map[Range, Symbol] =
    doc.occurrences.iterator.filter(_.role == role)
      .flatMap(occurrence => occurrence.range.iterator.map(_ -> Symbol(occurrence.symbol))).toMap

  private def deferredReferences(doc: TextDocument, defined: Set[String]): Set[Range] = {
    val methodParameters = doc.symbols.iterator.flatMap { info =>
      info.signature match {
        case signature: MethodSignature =>
          signature.parameterLists.iterator.flatMap(scope => scope.symlinks.iterator ++ scope.hardlinks.iterator.map(_.symbol))
        case _ => Iterator.empty
      }
    }.toSet
    // A compiler-generated context lambda supplies its own parameter, not one from the enclosing method.
    val contextLambdaParameters = doc.symbols.iterator.collect {
      case info if info.kind == SymbolInformation.Kind.PARAMETER &&
          (info.properties & SymbolInformation.Property.IMPLICIT.value) != 0 &&
          !defined(info.symbol) && !methodParameters(info.symbol) => info.symbol
    }.toSet
    doc.synthetics.iterator.flatMap { synthetic =>
      synthetic.tree match {
        case ApplyTree(original: OriginalTree, args, _) if args.exists {
          case id: IdTree => contextLambdaParameters(id.symbol)
          case _ => false
        } => original.range
        case _ => None
      }
    }.toSet
  }

  private def ranges(tree: Tree): List[Range] = {
    val pos = tree.pos
    if (pos == Position.None) Nil
    else {
      val backticked = pos.text.length >= 2 && pos.text.head == '`' && pos.text.last == '`'
      val exact = Range(pos.startLine, pos.startColumn, pos.endLine, pos.endColumn)
      if (backticked)
        List(exact, Range(pos.startLine, pos.startColumn + 1, pos.endLine, pos.endColumn - 1))
      else List(exact)
    }
  }

  private def sourcePath(value: String): String =
    try URI.create(value).getPath
    catch {
      case _: IllegalArgumentException => value
    }

  @annotation.tailrec
  private def bareTarget(term: Term): Term = term.parent match {
    case Some(select: Term.Select) if select.name eq term => bareTarget(select)
    case Some(apply: Term.ApplyType) if apply.fun eq term => bareTarget(apply)
    case Some(apply: Term.Apply) if apply.fun eq term => bareTarget(apply)
    case _ => term
  }
}
