package fixtures.metrics

object ComplexityPartner:
  def cycle(n: Int): Unit =
    if n == 0 then () else ()
    if n == 1 then () else ()
    if n == 2 then () else ()
    if n == 3 then () else ()
    if n == 4 then () else ()
    if n == 5 then () else ()
    if n == 6 then () else ()
    if n > 7 then CognitiveComplexity.cycle(n - 1)
