# Scalafix custom rules

## Use the rules

1. Set `scalafixResolvers` to `https://raw.githubusercontent.com/cosminci/agentic-workflows/<artifact-commit>/` with the full artifact commit.
2. Add `com.cosminci:scalafix-custom-rules_2.13` with a pinned version to `scalafixDependencies`.
3. Select rules by their short names in the project's Scalafix configuration.

## Rule guide

Each rule has its own file in the top-level [`rules` package](src/main/scala/rules).

In `0.9.0`, direct references to `agentic.*` rule classes must change to `rules.*`. Short rule names, configuration keys, and lint behavior are unchanged.

Semantic rules require SemanticDB. Scalafix diagnostics explain what to investigate when a rule fires. See the [Scala 3 fixtures](smoke/src/test/scala) for exact triggers and controls.

| Rule | Flags |
| --- | --- |
| `AdapterCodecVisibility` | Circe or Tapir codecs exposed outside their owner |
| `MultilineAssertion` | Multiline calls to selected MUnit and ScalaTest assertions |
| `MultilineComprehensionStep` | Multiline generators, bindings, or guards |
| `MultilineEitherCond` | Multiline `Either.cond` calls |
| `NamedSentinelArguments` | Positional Boolean literals, zero, `""`, `None`, `Nil`, `Option.empty`, or `()` in multi-argument project calls; positional `()` in `Either.cond` |
| `NoDefaultParameters` | Defaults on methods and constructors |
| `NoMixedForComprehensionBindings` | `=` in a `for` that also uses `<-` |
| `NoMultilineExpressionsInParentheses` | Multiline expressions or steps inside `()` |
| `NoPartialCaseClassDestructuring` | Ignored fields in project-owned Scala 3 case-class patterns |
| `NoPositionalTupleSelectors` | Numeric tuple selectors in inline callbacks, including callbacks returned from blocks |
| `NoPredefRequire` | Both `Predef.require` overloads, including infix and aliases |
| `OptionEitherBindingNames` | `Option` without `maybeX`; `Either` without a `Result` suffix |
| `PreferCatsSyntax` | Selected factories and sleep-then-effect sequences |
| `SimplifiedForYield` | One named generator with no guards or bindings |

### Boundaries worth keeping

- **Codecs:** Set `owners` or `adapterPackages`; use `sharedOwners` for genuine sharing. Codec subtypes and constructor fields count, not ordinary parameters.

- **Boolean arguments:** `NamedSentinelArguments` checks project methods, factories and constructors by SemanticDB definition, regardless of package. Test needs Compile metadata for calls into production code; see [the smoke build](smoke/build.sbt) for sbt 2 wiring. Named arguments, Boolean variables, tuple literals and single-argument clauses are outside its scope.

- **Assertions:** The rule uses resolved method symbols, including renamed imports. It handles direct calls, curried assertions and selected ScalaTest matchers, such as `should equal`, `should be`, `should not equal`, `shouldBe` and `mustEqual`. It does not follow function values or wrappers to their underlying assertion. Other frameworks and matcher forms such as `should have length` are not built in.

Register project-specific methods with full SemanticDB symbols, including the overload descriptor:

```hocon
MultilineAssertion.additionalAssertions = ["fixtures/ProjectAssertions.check()."]
MultilineAssertion.additionalExceptionAssertions = ["fixtures/ProjectAssertions.expectFailure()."]
```

Register each overload separately. Use the second list when the method checks whether the operation throws.

- **Multiline parentheses:** Wrapped single-line items, nested `Json.obj`, and brace or colon `.handle` entries in `serverEndpoints` stay inline. Expressions inside those entries are still checked. String line breaks count only for `sql` and `fr` interpolations.

- **Binding names and patterns:** By-name, aliased, and inferred `Option`/`Either` variants count; fully generic extension receivers do not. Case-class pattern tests and references count as uses; `val`/`var` patterns flag only explicit discards. Standard-library patterns and unrelated custom extractors are out of scope.

- **Cats:** Use `Option[A]` and `.some` for optional values, `A` for required ones, and `none[A]` for known absence. Keep null checks (`Option(value)`), effect suspension (`IO.delay`, `Sync[F].delay`), standalone sleeps, and `IO.blocking`. Type inline callbacks as needed; use `.eitherT` and `.lift` on effects. Preserve right-hand construction timing for `>>` if it is observable.

## Release and verification

### Verify a candidate

1. Publish the candidate to a temporary Maven repository.
2. Use that repository in the `smoke` build.
3. Run `Test / scalafix --check` and save its output to `assertions.log`. Scalafix must exit with lint errors.
4. From `smoke`, run `python3 check_assertion_diagnostics.py assertions.log`.
5. Set `Test / scalafixConfig` to `assertions.conf`. Repeat steps 3 and 4 with `--registered` on the Python command to check project-specific methods.

For other rule fixtures, set `Test / scalafixConfig` to the corresponding file.

| Configuration or command | Expected diagnostics |
| --- | --- |
| `named-sentinel-arguments.conf` | Twelve existing sentinel diagnostics and ten Boolean diagnostics. `BooleanOwnership.scala` reports the three project calls on lines 7–9, not the library constructor. |
| `codec.conf` | Nine diagnostics. |
| `either-cond.conf` | Seven diagnostics. |
| `simplified-for-yield.conf` | Three diagnostics. |
| `no-predef-require.conf` | Nine diagnostics. |
| `option-either-binding-names.conf` | Fifteen diagnostics in `OptionEitherBindingNames.scala`. |
| `Test / scalafix NoDefaultParameters --check` | Two diagnostics. |

### Release

Keep published versions unchanged.

1. For new rules or features, increase the minor version. Use patch releases only for fixes.
2. Publish with sbt `publish` to a Maven-layout directory.
3. Commit the generated version directory and module metadata to the `scalafix-maven` branch.
