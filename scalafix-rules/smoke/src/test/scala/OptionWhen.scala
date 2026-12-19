package fixture

object OptionWhenFixture:
  def foldOnNextLine(current: Boolean, value: Int): Int =
    Option.when(current)(value)
      .fold(0)(_ + 1)

  val multilineCall = Option.when(
    true
  )(1)

  val blockArgument = Option.when(true) {
    val value = 1
    value + 1
  }

  val colonCallback = Option.when(true)(1).map: value =>
    value + 1

  val laterStep = Option.when(true)(1).map(_ + 1)
    .getOrElse(0)

  val typed = Option.when[Int](true)(1)
    .getOrElse(0)

  val infix = Option.when(true)(1) orElse
    Some(2)

  val unless = Option.unless(true)(1)
    .getOrElse(0)

  val rightAssociative = 0 +:
    Option.when(true)(1).toList

  val infixConstructor = (Option when true)(1)
    .fold(0)(_ + 1)

  import scala.language.postfixOps
  val postfix = (Option.when(true)(1)
    toList)

  extension (value: Option[Int]) def unary_! : Option[Int] = value
  val unary = (!Option.when(true)(1))
    .getOrElse(0)

  object DirectImport:
    import scala.Option.when

    val direct = when(true)(1)
      .getOrElse(0)

  object RenamedImport:
    import scala.Option.when as whenever

    val renamed = whenever(true)(1)
      .getOrElse(0)

  val singleLine = Option.when(true)(1)
  val singleLineFold = Option.when(true)(1).fold(0)(_ + 1)

  val rightAssociativeArgument = Option.when(true)(1) +:
    List.empty[Option[Int]]

  val rightAssociativeTuple = 0 *:
    (Option.when(true)(1), 2)

  val multilineArgumentList = List(
    Option.when(true)(1).getOrElse(0),
    2
  )

  val wrapped = Option(
    Option.when(true)(1)
  )

  val asArgument = Some(1).orElse(
    Option.when(true)(2)
  )

  object Shadowed:
    object Option:
      def when[A](cond: Boolean)(a: => A): scala.Option[A] =
        if cond then Some(a) else None

    val custom = Option.when(true)(1)
      .getOrElse(0)
