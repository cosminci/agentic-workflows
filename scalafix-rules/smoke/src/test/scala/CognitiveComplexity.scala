package fixtures.metrics

object CognitiveComplexity:
  def fifteen(n: Int): Int =
    if n < 0 then -1
    else if n == 0 then 0
    else
      try
        val values = for i <- List(n) yield i
        values.map { i =>
          i match
            case 4 => i
            case _ => if i > 1 then i else 1
        }.head
      catch
        case _: NoSuchElementException =>
          val reference: Int => Int = fifteen
          2

  def sixteen(n: Int): Int =
    if n < 0 then -1
    else if n == 0 then 0
    else
      try
        val values = for i <- List(n) yield i
        values.map { i =>
          i match
            case 4 => i
            case _ => if i > 1 then i else 1
        }.head
      catch
        case _: NoSuchElementException => sixteen(n - 1)

  def sequences(a: Boolean, b: Boolean, c: Boolean): Boolean =
    if a && b && c then true
    else if a || b && c || !a then true
    else if a && !(b && c) then true
    else if a then true
    else if b then true
    else if c then true
    else if !a then false
    else if !b then false
    else false

  var mutableInitializer: Int =
    val a = if true then 1 else 0
    val b = if true then 1 else 0
    val c = if true then 1 else 0
    val d = if true then 1 else 0
    val e = if true then 1 else 0
    val f = if true then 1 else 0
    val g = if true then 1 else 0
    val h = if true then 1 else 0
    a + b + c + d + e + f + g + h

  def cycle(n: Int): Unit =
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n > 7 then ComplexityPartner.cycle(n - 1)

  def local(using Int): Unit =
    def nudge(using Int): Unit = localCycle
    def localCycle(using n: Int): Unit =
      if n == 0 then () else ()
      if n == 1 then () else ()
      if n == 2 then () else ()
      if n == 3 then () else ()
      if n == 4 then () else ()
      if n == 5 then () else ()
      if n == 6 then () else ()
      if n > 7 then nudge
    localCycle

  def deferred(using n: Int): Unit =
    val reference: Int ?=> Unit = deferred
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n > 7 then ()
