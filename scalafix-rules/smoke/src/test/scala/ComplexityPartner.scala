package fixtures.metrics

object ComplexityPartner:
  def cycle(n: Int): Unit = CognitiveComplexity.cycle(n - 1)
