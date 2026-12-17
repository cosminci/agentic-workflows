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

  def nestedCallbacks(flag: Boolean, xs: List[Int], ys: List[Int]): List[List[Int]] =
    if flag then
      xs.map { x =>
        ys.map { y =>
          if x > y then x else y
        }
      }
    else Nil

  def nestedFlatCallbacks(a: Boolean, b: Boolean, xs: List[Int], ys: List[Int]): List[List[Int]] =
    if a then
      if b then
        xs.map { x =>
          ys.map { y => x + y }
        }
      else Nil
    else Nil

  def refutableCollect(a: Boolean, b: Boolean, c: Boolean, xs: List[Option[Int]]): List[Int] =
    if a then
      if b then
        if c then xs.collect { case Some(v) => v }
        else Nil
      else Nil
    else Nil

  def branchingCallbackAtDepthThree(value: Int): List[Int] =
    if value > 0 then
      for n <- List(value) yield
        n match
          case 1 => List(n).map { x =>
            val next = if x > 0 then x + 1 else 0
            next
          }.head
          case _ => n
    else Nil
