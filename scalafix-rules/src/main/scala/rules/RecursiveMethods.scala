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
  private final case class Method(symbol: Symbol, localSource: Option[SourceKey])
  private final case class Body(
      source: SourceKey,
      method: Method,
      nameRanges: List[Range],
      calls: Set[Method],
      references: Set[Method],
      acceptsBareCall: Boolean
  )

  val empty: RecursiveMethods = new RecursiveMethods(Map.empty, Set.empty, Map.empty)

  def read(classpath: List[Path], dialect: Dialect): Either[String, RecursiveMethods] = {
    val documents = Map.newBuilder[SourceKey, TextDocument]
    ProjectSemanticDocuments.foreach(classpath) { doc =>
      documents += (SourceKey(sourcePath(doc.uri), doc.text) -> doc)
    }
    val sources = documents.result()
    sources.iterator.foldLeft[Either[String, List[Body]]](Right(Nil)) { case (indexed, (source, doc)) =>
      indexed.flatMap(entries => readSource(source, doc, dialect).map(_ ::: entries))
    }.map { bodies =>
      val methods = bodies.iterator.map(_.method).toSet
      val bareCalls = bodies.iterator.filter(_.acceptsBareCall).map(_.method).toSet
      val edges = bodies.iterator.map { body =>
        body.method -> (body.calls.intersect(methods) ++ body.references.intersect(bareCalls))
      }.toMap
      val definitions = bodies.iterator.flatMap { body =>
        body.nameRanges.iterator.map(range => DefinitionLocation(body.source, range) -> body.method)
      }.toMap
      new RecursiveMethods(edges, sources.keySet, definitions)
    }
  }

  private def readSource(source: SourceKey, doc: TextDocument, dialect: Dialect): Either[String, List[Body]] =
    if (doc.text.isEmpty && doc.occurrences.nonEmpty)
      Left(s"CognitiveComplexity requires -semanticdb-text for ${doc.uri}. Recompile with that scalac option.")
    else dialect(Input.VirtualFile(doc.uri, doc.text)).parse[Source] match {
      case Parsed.Success(tree) =>
        val definitions = occurrences(doc, SymbolOccurrence.Role.DEFINITION)
        val references = occurrences(doc, SymbolOccurrence.Role.REFERENCE)
        val deferred = deferredReferences(doc, definitions.valuesIterator.map(_.value).toSet)
        def find(name: Name, index: Map[Range, Symbol]): Option[Method] = {
          ranges(name).iterator.flatMap(index.get).take(1).toList.headOption
            .map(symbol => Method(symbol, Option.when(symbol.isLocal)(source)))
        }
        Right(tree.collect {
          case definition: Defn.Def =>
            find(definition.name, definitions).map { method =>
              val calls = Set.newBuilder[Method]
              val names = Set.newBuilder[Method]
              def record(name: Term.Name): Unit = find(name, references).foreach(calls += _)
              def visit(node: Tree): Unit = node match {
                case _: Defn.Def | _: Template =>
                case call: Term.Apply =>
                  target(call.fun).foreach(record)
                  call.children.foreach(visit)
                case call: Term.ApplyInfix =>
                  record(call.op)
                  call.children.foreach(visit)
                case call: Term.ApplyUnary =>
                  record(call.op)
                  call.children.foreach(visit)
                case name: Term.Name if !ranges(bareTarget(name)).exists(deferred) =>
                  find(name, references).foreach(names += _)
                case _ => node.children.foreach(visit)
              }
              visit(definition.body)
              val acceptsBareCall = definition.paramClauseGroups.flatMap(_.paramClauses).forall { clause =>
                clause.mod.exists(mod => mod.is[Mod.Using] || mod.is[Mod.Implicit])
              }
              Body(source, method, ranges(definition.name), calls.result(), names.result(), acceptsBareCall)
            }
        }.flatten)
      case error: Parsed.Error => Left(s"CognitiveComplexity could not parse ${doc.uri}: ${error.message}")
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
    case _ => term
  }

  private def target(term: Term): Option[Term.Name] = term match {
    case name: Term.Name => Some(name)
    case select: Term.Select => Some(select.name)
    case apply: Term.ApplyType => target(apply.fun)
    case _ => None
  }
}
