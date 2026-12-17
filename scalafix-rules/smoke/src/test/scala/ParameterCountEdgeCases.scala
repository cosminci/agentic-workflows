package fixtures.metrics

object ParameterCountEdgeCases:
  def equalityEvidence[A, B](a: A, b: A, c: A, d: A, e: A)(using A =:= B): B = b
  def subtypingEvidence[A, B](a: A, b: A, c: A, d: A, e: A)(using evidence: A <:< B): B = evidence(a)
  def scalaOrdering[A](a: A, b: A, c: A, d: A, e: A)(using Ordering[A]): A = a
  def scalaOrderingBound[A: Ordering](a: A, b: A, c: A, d: A, e: A): A = a
  def scalaEquiv[A](a: A, b: A, c: A, d: A, e: A)(using Equiv[A]): A = a
  def scalaNumeric[A](a: A, b: A, c: A, d: A, e: A)(using Numeric[A]): A = a
  def scalaFractional[A](a: A, b: A, c: A, d: A, e: A)(using Fractional[A]): A = a
  def scalaIntegral[A](a: A, b: A, c: A, d: A, e: A)(using Integral[A]): A = a

  def catsKernelConcurrent[F[_]: cats.effect.kernel.Concurrent](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def catsKernelTemporal[F[_]: cats.effect.kernel.Temporal](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def catsKernelSpawn[F[_]: cats.effect.kernel.Spawn](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def catsSpawn[F[_]: cats.effect.Spawn](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def catsClock[F[_]: cats.effect.Clock](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def catsMonadCancel[F[_]: cats.effect.MonadCancelThrow](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def catsApplicativeThrow[F[_]: cats.ApplicativeThrow](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a

  def executionContext(a: Int, b: Int, c: Int, d: Int, e: Int)(using scala.concurrent.ExecutionContext): Int = a
  def capabilityIntersection[A](a: A, b: A, c: A, d: A, e: A)(using capabilities: Ordering[A] & cats.Show[A]): A = a
  def mixedIntersection[A](a: A, b: A, c: A, d: A, e: A)(using Ordering[A] & Settings): A = a
  final case class Settings(enabled: Boolean)

  type Id[A] = A
  type Same[A] = Id[A]
  def byNameCapability(a: Int, b: Int, c: Int, d: Int, e: Int)(using order: => Ordering[Int]): Int = a
  def byNameDependency(a: Int, b: Int, c: Int, d: Int, e: Int)(using settings: => Settings): Int = a
  def aliasedArgument(a: Int, b: Int, c: Int, d: Int, e: Int)(using Id[Ordering[Int]]): Int = a
  def nestedAliasArgument(a: Int, b: Int, c: Int, d: Int, e: Int)(using Same[Ordering[Int]]): Int = a
  def aliasedDependency(a: Int, b: Int, c: Int, d: Int, e: Int)(using Id[Settings]): Int = a
  def crossFileCapabilityAlias(a: Int, b: Int, c: Int, d: Int, e: Int)(using SharedOrdering[Int]): Int = a
  def crossFileDependencyAlias(a: Int, b: Int, c: Int, d: Int, e: Int)(using SharedSettings): Int = a
  def typeLambdaCapability[F[_]: [G[_]] =>> cats.MonadError[G, Settings]](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def typeLambdaDependency[F[_]: [G[_]] =>> Port[G]](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  trait Port[F[_]]
  type Ordered[A] = Id[Ordering[A]]
  def aliasedContextBound[A: Ordered](a: A, b: A, c: A, d: A, e: A): A = a
