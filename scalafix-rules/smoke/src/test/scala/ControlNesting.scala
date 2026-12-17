package fixtures.metrics

object ControlNesting:
  def three(value: Int): Int =
    if value > 0 then
      value match
        case 1   => List(value).map(n => { val next = n + 1; next }).head
        case _   => value
    else 0

  def four(value: Int): Int =
    if value > 0 then
      value match
        case 1   => List(value).map(n => if n == 1 then 2 else n).head
        case _   => value
    else 0

  def flat(value: Int): Int =
    if value < 0 then -1
    else if value == 0 then 0
    else if value == 1 then 1
    else if value == 2 then 2
    else if value == 3 then 3
    else value

  def tryIsControl(value: Int): List[Int] =
    try
      for n <- List(value) yield
        if n > 0 then
          n match
            case 1 => 2
            case _ => n
        else 0
    finally ()

  def childHasOwnScope(value: Int): Int =
    List(value).map { n =>
      def child(input: Int): Int =
        if input > 0 then
          input match
            case 1 => List(input).map(i => i + 1).head
            case _ => input
        else 0
      child(n)
    }.head

  def forwardingIsFlat(value: Int): Int =
    if value > 0 then
      value match
        case 1 =>
          List(value).map { n =>
            val rows = List(n)
            rows.map(_.toString).map(row => row.length).head
          }.head
        case _ => value
    else 0

  def colonForwardingIsFlat(value: Option[Int]): Option[Int] =
    if value.isDefined then
      value match
        case Some(n) =>
          Option(n).flatMap: a =>
            Option(a).map: b =>
              val next = b + 1
              next
        case None => None
    else None

  def colonBlockCounts(value: Option[Int]): Option[Int] =
    if value.isDefined then
      value match
        case Some(n) =>
          Option(n).map: a =>
            val next = a + 1
            if next > 1 then next else 0
        case None => None
    else None

  def nestedOwnerIsSeparate(enabled: Boolean, value: Option[Int]): List[List[Runnable]] =
    if enabled then
      value match
        case Some(x) =>
          for n <- List(x) yield
            List(n).map(_ => new Runnable:
              def run(): Unit =
                if enabled then println(n)
            )
        case None => Nil
    else Nil
