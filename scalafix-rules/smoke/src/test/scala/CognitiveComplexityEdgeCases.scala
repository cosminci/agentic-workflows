package fixtures.metrics

import scala.util.boundary

object CognitiveComplexityEdgeCases:
  def catchCasesAtFifteen(a: Boolean): Unit =
    try
      if a then () else ()
      if a then () else ()
      if a then () else ()
      if a then () else ()
      if a then () else ()
      if a then () else ()
      if a then () else ()
    catch
      case _: IllegalArgumentException => ()
      case _: IllegalStateException    => ()

  def selectMatch(value: Int): Int =
    value.match
      case 1 => 1
      case _ => 0

  def boundaryBreak(using label: boundary.Label[Int]): Int =
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then ()
    boundary.break(1)(using label)

  def partialFunction(value: Int): Int =
    List(value).collect {
      case 1 => 1
      case 2 => 2
    }.headOption.getOrElse(0)

  def tupledLambdaAtComplexityLimit(value: Int): Unit =
    if value == 0 then ()
    if value == 1 then ()
    if value == 2 then ()
    if value == 3 then ()
    if value == 4 then ()
    if value == 5 then ()
    if value == 6 then ()
    if value == 7 then ()
    if value == 8 then ()
    if value == 9 then ()
    if value == 10 then ()
    if value == 11 then ()
    if value == 12 then ()
    if value == 13 then ()
    if value == 14 then ()
    List((value, value)).foreach { case (_, _) => () }

  class Box(val value: Int)

  def anonymousClassArgument(n: Int): Int =
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n == 7 then ()
    new Box(anonymousClassArgument(n - 1)) {}.value

  def curried(n: Int)(y: Int): Int =
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n == 7 then ()
    val partial: Int => Int = curried(n)
    partial(y)

  def callThroughThis[A](n: Int)(value: A)(using order: Ordering[A]): A =
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n == 7 then ()
    this.callThroughThis[A](n - 1)(value)(using order)

  def callOverload(n: Int): Int =
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n == 7 then ()
    callOverload(n.toString)

  private def callOverload(text: String): Int = text.length

  def curriedContext(n: Int)(using Int): Int =
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n == 7 then ()
    val deferred: Int ?=> Int = curriedContext(n)
    n

  def runNow(body: Int ?=> Unit)(using n: Int): Unit = body

  def storeContextFunction(using n: Int): Unit =
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n == 7 then ()
    runNow {
      val saved: Int ?=> Unit = storeContextFunction
      ()
    }

  def anonymousArgumentComplexity(n: Int): Int =
    new Box({
      if n == 0 then () else ()
      if n == 1 then () else ()
      if n == 2 then () else ()
      if n == 3 then () else ()
      if n == 4 then () else ()
      if n == 5 then () else ()
      if n == 6 then () else ()
      if n == 7 then ()
      if n == 8 then ()
      n
    }) {}.value

  def typedBoundaryBreak(using label: boundary.Label[Int]): Int =
    if label.hashCode == 0 then () else ()
    if label.hashCode == 1 then () else ()
    if label.hashCode == 2 then () else ()
    if label.hashCode == 3 then () else ()
    if label.hashCode == 4 then () else ()
    if label.hashCode == 5 then () else ()
    if label.hashCode == 6 then () else ()
    if label.hashCode == 7 then ()
    boundary.break[Int](1)(using label)

  extension (n: Int)
    def callExtension(m: Int): Unit =
      if n == 0 then () else ()
      if n == 1 then () else ()
      if n == 2 then () else ()
      if n == 3 then () else ()
      if n == 4 then () else ()
      if n == 5 then () else ()
      if n == 6 then () else ()
      if m > 7 then callExtension(m - 1)
