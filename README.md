# Agentic workflows

Open [context routing](.agents/skills/agentic-engineering/SKILL.md#context-routing) to find the rule owner for your task. This repository provides shared guidance for home-automation, photography and plant-journal.

| Task | Start here |
| --- | --- |
| Choose direct work, a spec or Doc Sync | [Execution](.agents/skills/agentic-engineering/executor.md#start) |
| Set up guidance in a consuming repository | [Resolver setup](#resolve-guidance) |
| Use or release custom Scala lint rules | [Scalafix](scalafix-rules/README.md) |
| Check an edit locally | From the Git root, run the [workflow checks](.github/workflows/check.yml). |

## Resolve guidance

1. Set `agentic.workflowsPath` in machine-local Git configuration to select this checkout.
2. If Git tracks the global configuration, put the setting in untracked `~/.gitconfig.local`.
3. If you use `~/.gitconfig.local`, include that portable filename in the global configuration.

Keep machine-local paths and revision pins out of consumer source.

### Task revisions

- The resolver reads local Git objects into an ignored task snapshot. It does not change the checkout or use the network.
- Update this checkout between tasks. Keep the recorded revision for each task.
- A new task rejects a reference checkout with uncommitted changes. A task with a recorded revision can continue during subsequent edits.
- Use pinned revisions for evaluation cases. Keep evaluation pins apart from policy adoption for new tasks.

## Evaluate agent behavior

Automated checks examine packaging, not design, strategic signal or STE compliance. For behavior evaluation, examine the decisions and outputs.

1. Select the cases: an addition with precedent, a new responsibility, a design signal, a lifecycle spec and an interrupted task.
2. Compare revisions with the same source, harness and model.
3. Record active time, approval delays, exploration, duplicate checks and maintainer assessment.

Reject faster work that gives incorrect results.
