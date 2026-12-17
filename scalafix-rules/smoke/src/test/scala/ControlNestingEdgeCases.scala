package fixtures.metrics

object ControlNestingEdgeCases:
  def selectMatch(value: Int): Int =
    value.match
      case 1 => 1
      case _ => 0

  def elseIfAtDepthFour(a: Boolean, b: Boolean, c: Boolean, d: Boolean): Int =
    if a then
      if b then
        if c then
          if d then 1
          else if a then 2
          else if b then 3
          else 4
        else 5
      else 6
    else 7

  def blockCallbackIsFlat(flag: Boolean, values: List[Int]): List[Int] =
    if flag then
      for value <- values yield value match
        case 0 => 0
        case n =>
          List(n).map { x =>
            val next = x + 1
            next
          }.head
    else Nil
