# Scalafix custom rules

Consumers resolve `com.cosminci:scalafix-custom-rules_2.13` through `scalafixDependencies`. Set `scalafixResolvers` to the Maven repository at `https://raw.githubusercontent.com/cosminci/agentic-workflows/<artifact-commit>/`. Pin the full artifact commit and version. Select rules in the project's Scalafix configuration.

## Rule guide

Each rule has its own file in the top-level [`rules` package](src/main/scala/rules). Consumers select rules by their existing short names.

In `0.9.0`, direct references to `agentic.*` rule classes must change to `rules.*`. Short rule names, configuration keys, and lint behavior are unchanged.

Version `0.10.0` adds the opt-in `ParameterCount`, `ControlNesting`, and `CognitiveComplexity` rules.
Version `0.10.1` corrects Scala 3 capability aliases, MUnit test-body handling, and control-flow scoring.

Semantic rules require SemanticDB. Select `ParameterCount` in `Compile` only; select `ControlNesting` and `CognitiveComplexity` in both `Compile` and `Test`. The complexity rules score MUnit test bodies as independent definitions. Scalafix diagnostics explain what to investigate when a rule fires. See the [Scala 3 fixtures](smoke/src/test/scala) for exact triggers and controls.

| Rule | Flags |
| --- | --- |
| `AdapterCodecVisibility` | Circe or Tapir codecs exposed outside their owner |
| `CognitiveComplexity` | Definitions with [SonarSource cognitive complexity](https://www.sonarsource.com/docs/CognitiveComplexity.pdf) above 15 |
| `ControlNesting` | Control structures and lambdas nested more than three levels in one definition; `else if` stays flat |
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
| `ParameterCount` | More than five parameters across a method or constructor's parameter lists |
| `PreferCatsSyntax` | Selected factories and sleep-then-effect sequences |
| `SimplifiedForYield` | One named generator with no guards or bindings |

### Boundaries worth keeping

- **Codecs:** Set `owners` or `adapterPackages`; use `sharedOwners` for genuine sharing. Codec subtypes and constructor fields count, not ordinary parameters.

- **Parameters:** Constructor fields count, including case-class and enum-case fields. Context bounds and `using` parameters count unless their resolved type provides a general tool, such as a clock, or type evidence, such as `Ordering[A]`. Register project-owned types in `ParameterCount.additionalCapabilities` by their full SemanticDB symbols. Do not register business ports, settings, or specific resources such as locks and database connections.

- **Nesting:** Count callbacks with blocks or decisions. A callback that only reads a field or calls a method does not add a nesting level.

- **Cognitive complexity:** A Scala `match` or partial function counts once. A `catch` block counts once regardless of its cases; a pattern or comprehension guard counts as a conditional. Add `-semanticdb-text` to the Scala 3 compiler options so the rule can distinguish calls from method references and detect recursion across files. The rule does not infer dispatch through overrides or function values.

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

Bump the minor version for new rules or features. Reserve patch releases for fixes.

Publish releases with sbt `publish` to a Maven-layout directory, then commit the generated version directory and module metadata to the `scalafix-maven` branch. Do not replace published versions.

To verify a candidate, publish it to a temporary Maven repository and use it in the `smoke` build. Run `Test / scalafix --check` and save its output to `assertions.log`. From `smoke`, run `python3 check_assertion_diagnostics.py assertions.log`. Set `Test / scalafixConfig` to `assertions.conf` and repeat with `--registered` to check the project-specific methods. Scalafix must exit with lint errors in both runs.

For other rule fixtures, set `Test / scalafixConfig` to the corresponding file. With `named-sentinel-arguments.conf`, expect twelve existing sentinel diagnostics and ten Boolean diagnostics. `BooleanOwnership.scala` must report the three project calls on lines 7–9 and leave the library constructor alone. Expect nine diagnostics with `codec.conf`, seven with `either-cond.conf`, three with `simplified-for-yield.conf` and nine with `no-predef-require.conf`. With `option-either-binding-names.conf`, expect fifteen diagnostics in `OptionEitherBindingNames.scala`. Expect two diagnostics with `Test / scalafix NoDefaultParameters --check`.

Set `Test / scalafixConfig` to `metrics.conf`. Run `Test / scalafix --check` and save its output to `metrics.log`. Run `python3 check_metric_diagnostics.py metrics.log` to check the exact findings and the nonzero lint result.
