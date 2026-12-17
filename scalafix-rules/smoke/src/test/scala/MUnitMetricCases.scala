package fixtures.metrics

final class MUnitMetricCases extends munit.FunSuite:
  private val fixture = FunFixture[Int](setup = _ => 1, teardown = _ => ())
  private val pairFixture = FunFixture[(Int, Int)](setup = _ => (1, 2), teardown = _ => ())

  test("MUnit body at complexity fifteen") {
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then ()
  }

  test("MUnit body over complexity limit") {
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
    if true then () else ()
  }

  fixture.test("fixture callback starts at nesting zero") { value =>
    if value > 0 then
      if value > 1 then
        if value > 2 then value else 0
      else 0
    else 0
  }

  pairFixture.test("tuple fixture callback starts at nesting zero") {
    case (value, _) =>
      if value > 0 then
        if value > 1 then
          if value > 2 then ()
  }

  pairFixture.test("tuple fixture callback exceeds nesting limit") {
    case (value, _) =>
      if value > 0 then
        if value > 1 then
          if value > 2 then
            if value > 3 then ()
  }

  pairFixture.test("tuple fixture callback exceeds complexity limit") {
    case (value, _) =>
      if value > 0 then () else ()
      if value > 1 then () else ()
      if value > 2 then () else ()
      if value > 3 then () else ()
      if value > 4 then () else ()
      if value > 5 then () else ()
      if value > 6 then () else ()
      if value > 7 then () else ()
  }

  private val optionFixture = FunFixture[Option[Int]](setup = _ => Some(1), teardown = _ => ())

  optionFixture.test("refutable fixture callback pattern counts as a level") {
    case Some(value) =>
      if value > 0 then
        if value > 1 then
          if value > 2 then ()
  }

  optionFixture.test("refutable fixture callback pattern counts toward complexity") {
    case Some(n) =>
      if n == 0 then ()
      if n == 1 then ()
      if n == 2 then ()
      if n == 3 then ()
      if n == 4 then ()
      if n == 5 then ()
      if n == 6 then ()
      if n == 7 then ()
  }
