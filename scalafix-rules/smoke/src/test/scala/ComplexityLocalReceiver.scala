package fixtures.metrics

object ComplexityLocalReceiver:
  extension (n: Int)
    def walk: Int =
      val m = n - 1
      if m == 0 then () else ()
      if m == 1 then () else ()
      if m == 2 then () else ()
      if m == 3 then () else ()
      if m == 4 then () else ()
      if m == 5 then () else ()
      if m == 6 then () else ()
      if m == 7 then ()
      m.walk
