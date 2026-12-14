# Review evidence

This file defines evidence requests, not engineering policy. Read the linked rule owner for each applicable boundary before assigning a verdict.

Use [the review procedure](../reviewer.md) for scope, statuses and closure, and [the record template](../templates/review.md) for output.

## Architecture

| Rule owner | Evidence to examine |
| --- | --- |
| [Eight foundations](../foundations.md) | Source and enforcement for each rule, including missing automation. |
| [Contract evolution](../principles.md#evolve-existing-responsibilities) | Trigger-to-consumer trace, full changed traits, implementations, callers and owning suites. Compare reuse, evolution and removal. |
| [Ownership](../principles.md#ownership) and [policy placement](../principles.md#where-rules-belong) | Decisions, validity checks, ordering, duplicate selection and projection owners across consumers. |
| [Contracts and effects](../principles.md#contracts-and-effects) | Every input's consumed facts, constructor/invocation lifetimes, effect categories, typed associations and state-dependent write boundary. |
| [Complexity](../principles.md#complexity) and [composition](../principles.md#abstractions-and-composition) | Necessary guarantees for added modules, methods and arguments. Removed workaround and kept invariants for repairs. |
| [Persistence](../principles.md#persistence-design) | Identity/cardinality, constraints, query plans, write/storage costs, compatibility and concurrent-write scenarios. |
| [Libraries and tooling](../principles.md#libraries-and-tooling) | Available capability, custom-mechanism reason, dependency versions and applicable strict gates. |
| [Failures](../principles.md#failures) | Full results for success, short-circuit, failure and compensation. |
| [Test boundaries](../principles.md#tests) | Production owner, public operation, scenarios, substitutes and actual external boundary. |

## Readability and suites

For Scala, use the [two convention passes](../reviewer.md#scala-convention-passes). Use the rows below to locate evidence, not as substitutes for individual codes.

| Rule owner | Evidence to examine |
| --- | --- |
| [Design signals](../principles.md#guardrails) | Baseline/current owner and suite size, wide APIs, bulky operands, sequencing, fixture dependencies, suspected defect and caller effect. |
| [Shared conventions](../conventions.md#shared) | Method behavior against the name at its call sites, value roles, scenario order and complete observable assertions after formatting. |
| [Scala syntax](../conventions.md#syntax) | Production and test gate results, plus manual evidence for uncovered declarations, expressions and calls. Examine argument roles and return-type contracts even when the gates pass. |
| [Modules and results](../conventions.md#modules-and-results) | Trait/factory/implementation/result declarations and operation outcome distinctions. Trace object helpers, including private helpers, from their callers to find who makes each business decision and which dependencies the caller can substitute. |
| [Sequencing](../conventions.md#sequencing) | Gate results and uncovered cases in changed comprehensions. Examine dependency order and abstraction levels. Record the reason and scoped approval for kept mixed bindings. |
| [Codecs and refinements](../conventions.md#codecs-and-refinements) | Declarations, callers, consumers, explicit/implicit construction sites, safety proof and suppressions. |
| [Suites and assertions](../conventions.md#suites-and-assertions) | Cases and assertions deleted or renamed against the base, first case, `buildX` parameters, substitute bodies and map misses, `Refs` fields and their assertions, setup tuples, resource controls, table rows, full expected results and suite owner. |
| Selected [direct-style](../profiles/direct-style.md) or [Typelevel](../profiles/typelevel.md) profile | Runtime/effect declarations, result composition, imports, logging/metrics and profile exceptions in changed source. |
| Applicable [local contract](local-contracts.md) | Application-specific result, operational, tooling, generated-artifact and UI constraints. |

## Frontend inventory

| Rule owner | Evidence to examine |
| --- | --- |
| [Frontend conventions](../conventions.md#solidjs--typescript) | Logic tables versus component proof, derived/control-flow state, input rejection, authoritative names, disabled explanations, real events and coverage sites. |
| [Presentation](../principles.md#presentation) | Persistent focus and accessible state through transitions, structural layout and narrow widths. |
| Selected profile and application contract | Import semantics, mandatory named bindings, existing styles/dialogs/toolbars and feedback precedent. |

## Spec and completion

| Rule owner | Evidence to examine |
| --- | --- |
| [Discovery](../discovery.md) | Discussion coverage, sources, explicit decisions, applicable prior approvals and unresolved questions, compared with every spec statement. |
| [Change template](../templates/change-spec.md) | One `proposal.md` with behavior, criteria, applicable design decisions and only new or changed APIs in design evolution. |
| [Design template](../templates/design-map.md) | Design decisions in chat when execution requires approval without a spec. |
| [Execution](../executor.md) | Cause/expected behavior, hypothesis evidence, approvals, amendment scope, permitted merge order, completed checks and delivery state. |
| [Strategic admission](../context.md#admission-test) | Affected living-doc owners from final source, including unchanged owners behind `None`, and each admission answer. |
| [Protocols](../context.md#contracts-are-protocols) | Actual producer/consumer exchange, authoritative definitions, generated artifacts and protocol accuracy across prose, tables and diagrams. |
| [Document ownership](../context.md#authoring-and-closure) | Reader decision, missing knowledge, operating constraints, facts changed by delivery and duplicate or misplaced content. |
| [Writing](../writing/SKILL.md) | Signal, clarity, terminology, grammar/dictionary review, prose boundaries and Markdown wrapping for each changed artifact. |

## Replay evidence

Use the [worked cases](examples.md#review-replays) for the applicable failure class, not as the scope limit.

For a reported miss, use [repair verification](../reviewer.md#reported-misses). Added text or a matching token alone does not demonstrate changed behavior.
