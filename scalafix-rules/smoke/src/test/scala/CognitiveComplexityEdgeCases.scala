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

  def `backticked recursion`(n: Int): Int =
    if n == 0 then 0 else ()
    if n == 1 then 0 else ()
    if n == 2 then 0 else ()
    if n == 3 then 0 else ()
    if n == 4 then 0 else ()
    if n == 5 then 0 else ()
    if n == 6 then 0 else ()
    if n > 7 then `backticked recursion`(n - 1)
    n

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
