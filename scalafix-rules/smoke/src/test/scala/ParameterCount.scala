package fixtures.metrics

import scala.math.{Ordering as Order}

object ParameterCount:
  type Evidence[A] = Order[A]
  final case class Settings(enabled: Boolean)
  trait Resource[F[_]]

  def five(a: Int, b: Int)(c: Int, d: Int, e: Int): Int = a + b + c + d + e
  def six(a: Int, b: Int, c: Int)(d: Int, e: Int, f: Int): Int = a + b + c + d + e + f
  def capability[A](a: A, b: A, c: A, d: A, e: A)(using order: Evidence[A]): A = order.max(a, e)
  def unnamed[A](a: A, b: A, c: A, d: A, e: A)(using Evidence[A]): A = summon[Evidence[A]].max(a, e)
  def settings[A](a: A, b: A, c: A, d: A, e: A)(using Order[A], Settings): A = a
  def resource[F[_]](a: Int, b: Int, c: Int, d: Int, e: Int)(using Resource[F]): Int = a
  def explicit[A](a: A, b: A, c: A, d: A, e: A)(order: Order[A]): A = order.max(a, e)

  final class Five(a: Int, b: Int, c: Int, d: Int, e: Int)
  final case class Record(a: Int, b: Int, c: Int, d: Int, e: Int, f: Int)
  enum Event:
    case Recorded(a: Int, b: Int, c: Int, d: Int, e: Int, f: Int)
  final class Six(a: Int, b: Int, c: Int)(d: Int, e: Int, f: Int)
  final class Secondary():
    def this(a: Int, b: Int, c: Int, d: Int, e: Int, f: Int) = this()

  trait Context[A]
  trait Clock

  def boundCapability[A: Order](a: A, b: A, c: A, d: A, e: A): A = a
  def boundDependency[A: Context](a: A, b: A, c: A, d: A, e: A): A = a
  given narrow[A](using a: Settings, b: Settings, c: Settings, d: Settings, e: Settings, clock: Clock): Context[A] =
    new Context[A] {}
  given wide[A](using a: Settings, b: Settings, c: Settings, d: Settings, e: Settings, f: Settings): Resource[List] =
    new Resource[List] {}

  extension (a: Int)
    def extensionMethod(b: Int, c: Int, d: Int, e: Int, f: Int): Int = a + b + c + d + e + f

  def derived[A](a: A, b: A, c: A, d: A, e: A)(using scala.deriving.Mirror.ProductOf[A]): A = a
  def namedBound[A: Order as order](a: A, b: A, c: A, d: A, e: A): A = order.max(a, e)

  def equality[A](a: A, b: A, c: A, d: A, e: A)(using CanEqual[A, A]): A = a
  def singleton[A](a: A, b: A, c: A, d: A, e: A)(using ValueOf[A]): A = a

  final case class ContextualRecord()(using
      a: Settings, b: Settings, c: Settings, d: Settings, e: Settings, f: Settings
  )

  def async[F[_]: cats.effect.Async](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def sync[F[_]: cats.effect.Sync](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def cancel[F[_]: cats.effect.MonadCancelThrow](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def kernelCancel[F[_]: cats.effect.kernel.MonadCancelThrow](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def throwing[F[_]: cats.MonadThrow](a: Int, b: Int, c: Int, d: Int, e: Int): Int = a
  def seven(a: Int, b: Int, c: Int, d: Int, e: Int, f: Int, g: Int): Int = a
