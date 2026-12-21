# Review procedure

Use execution's [review triggers](executor.md#implement-and-check) to select self-review or independent review.

This file owns review procedure and closure. [Quality gates](references/quality-gates.md) select evidence from rule owners, not substitute rules.

## Scope and preparation

1. Identify the baseline and final candidate, including every changed/untracked file and affected consumers outside the diff.
2. Read applicable owners through agentic-engineering routing and the boundary rows in quality gates. For code review, read conventions, the selected profile and applicable local contracts before source examination.
3. Use approved requirements and final source, not previous pass labels or implementation reasoning, for conclusions.
4. Record evidence in the [review template](templates/review.md).

For architecture or code review, examine changed traits, implementations, callers and owning suites in full.

After context loss, read the applicable rule owners again before further verdicts. Use recorded evidence for completed checks whose source remains unchanged.

For documentation review, examine affected owners without edits as well as candidate files. Use context's admission test for `None`.

Use maintainer examples as evidence of a failure class, not the review's scope limit.

Keep tests, formatter results and precedent separate from architecture and design evidence.

## Scala convention passes

1. **Check:** The implementing agent checks each applicable `CV` code against changed Scala production and test code. Include affected declarations, call sites and scenarios outside changed lines. Record the observed source with a `file:line` or `file:symbol` citation for each verdict. For an inapplicable code, record why.

2. **Double-check:** After the last edit and formatting, the reviewer reads the final source and reconstructs the verdicts from the code. Start with call sites and observed outcomes, then trace to declarations and setup. Record the second verdict and its evidence separately; the first pass is not proof. For self-review, make this a separate pass.

When execution makes independent review necessary, use one reviewer only for this pass. Give the remaining review to a different reviewer.

Use the [Scala convention evidence table](templates/review.md#scala-convention-evidence). Include profile and local convention obligations from their owners. Use the actual gate configuration and result as evidence only for forms that the gate checks; check uncovered forms in both passes.

Block closure for a missing verdict, missing evidence or a violation without an approved exception. Report violations by code and source location. After a later change, repeat both passes for affected evidence.

### CV-01 merge pilot

1. For a PR that changes Scala source, appoint a reviewer independent of the implementer for the [CV-01](conventions.md#cv-01-method-and-value-names) double-check. Review each affected name from its call sites and declaration. Record what the operation does at the caller; for a property, record the fact it exposes.

2. Resolve findings before approval. The reviewer must approve the final PR head from a GitHub account other than the PR author's. Put `CV-01: PASS` on its own line and cite the declarations and representative callers below it. If no affected name needs review, use `CV-01: N/A` and give the reason from the diff.

3. Before merging, read the evidence and run `python3 scripts/scala_review.py OWNER/REPO PR_NUMBER --reviewer LOGIN` from the trusted shared checkout with the target account's `GH_TOKEN`. Use the printed SHA with `gh pr merge --match-head-commit`. If the check fails, leave the PR open until it has current evidence.

The command checks the selected reviewer's approval and its commit, not the quality of the reasoning. It is a merge procedure, not a GitHub branch rule.

## Examination and closure

- Examine source against each applicable rule, including every convention in the applicable sections. Record the examined scope and the scope reason for any exclusion.
- Record the observed source condition before the compliance verdict and design analysis. Give violations their source locations, even when the design appears cohesive.
- Use [convention authority](conventions.md#authority) for rule conditions and approved exceptions. Keep a violation without approval failed while its design cause or repair remains open.
- Give each applicable rule a verdict. Group rules only when the evidence answers each rule in the group.
- Give each gate `pass`, `fail`, `blocked` or `not applicable`.
- Keep unread source, missing access/checks and unanswered design concerns open, not passed or inapplicable.
- Examine all eight foundations, even when no automation enforces a rule.
- Use [design-signal analysis](principles.md#guardrails) for suspected defects and evidence-backed kept signals. Complete the analysis even when no defect is found.
- Review changes that weaken or disable rules or checks, suppress findings, exclude coverage or lower thresholds.
- Also review test removals or merges, and code or test splits made only to meet limits.
- For cause-based repairs, record source evidence for the cause and how the change corrects it.
- For exceptions, record the rule owner's required evidence and approval.
- Fail review if a change clears the signal without a cause-based repair or a rule-owner-approved exception.
- Record every acceptance criterion and edge case with a named scenario and test evidence at its enforcing boundary.
- For each case or assertion that a test refactor deletes or renames against the base, name the case and assertion that still prove its guarantee and the bug they catch, or record approval to drop the guarantee.
- When a spec is warranted, examine `proposal.md` through the spec evidence rows, including design evolution and supporting decisions.
- Examine source, diagrams and tables together for contradictory facts or duplicated ownership.
- Examine writing through its own source and dictionary, not wrapping results alone.
- Correct findings before checks for the repair.
- After a repair or later edit, examine conclusions whose source or dependencies changed.
- Use execution's check-reuse rules. Do more verification only for a new question or changed evidence.
- Get execution's scoped approval for proposed scope/guarantee changes or exceptions.
- Close only after all candidate files are examined, findings are corrected and mandatory checks have no errors.

Any open finding fails the review, including architecture, convention and design findings without a runtime bug. A coverage result does not prove complete behavior or design.

## Independent review

- Keep one review phase per PR when independent review is mandatory.
- Start each review task with a new reviewer that can receive messages. Save the reviewer ID and report path for each task.
- Record the implementer and reviewer model IDs in the report.
- Give scope, baseline/candidate, maintainer intent, decisions, constraints, sources, open questions and report path.
- Give one concrete question about the most consequential changed risk. Keep disputed questions open without a predetermined verdict.
- Have the reviewer derive the expected behavior from the approved requirements and affected call sites before sharing the implementer's reasoning.
- Record what the review found or resolved beyond existing checks, or record that it added no new evidence.
- Require each reviewer to examine rules in scope independently, including precedent applicability and affected document owners.
- Record a review status for each candidate file.
- For each finding, give its rule, source location, effect and necessary correction.
- Examine a suggestion's rule, evidence and effect before acceptance.
- Correct findings or reject them with source evidence.
- Send repairs and later edits to the affected reviewers for focused verification.
- If a reviewer is unavailable, give the replacement the saved report and open questions.
- Repeat the full review only after a maintainer decision.
- Review grants neither edit nor merge permission.

Use execution's fallback when mandatory review is unavailable or prohibited.

## Reported misses

- Open the failed gate across the affected design and consumers, not only the reported example.
- Identify the cause: unclear ownership/rule, missing source examination, weak evidence or premature closure.
- For a changed review rule, independently replay the missed case and a valid control.
- Record candidate, rule, verdict and consumer effect using the [replay examples](references/examples.md) for the changed language.
- Verify the final repaired source. Added guidance or token detection alone is not enforcement proof.
- After more than one miss, examine the enforcement mechanism instead of expanding a symptom list. When a build check can detect the defect class, add one, such as an ArchUnit or Scalafix rule.
