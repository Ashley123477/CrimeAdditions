# Migration, party progression and honest skip reporting

Verified 17 October 2026 with Temurin 21.0.12+8, Minecraft 1.21.1, NeoForge 21.1.262 and the repository's pinned quest/economy dependencies.

## Completed verification

The full original-pack run executed **26 tests: 26 passed, 0 failed, 0 skipped**. The converter read the original 770-quest book and templates, the explicit BlockMigrator mapping directory and successor JAR 1.0.56, and the current content registries. It produced **750 retained quests, 20 retired quests and 937 loaded tasks**. Every retained quest/task ID matched the original source, no unknown-task placeholders remained, and native export/reload retained the full quest/task sets and translation table, including the expected chapter text.

Four checklists formerly retired by the older delivery are now valid because the current approved successor maps `thermal:tin_ingot` to `mekanism:ingot_tin`. Their IDs are explicitly accounted for in the verification baseline. No arbitrary additional retirement is allowed. The existing `quest-delivery` bundle was not overwritten.

Converted output: `build/ci-gametest/migration/migration-verification/original-11471601921660371273`. It includes native definitions/language data, converted structure templates, retirement archives, counts, notes and replacements. SHA-256 comparisons confirm that all **30 original definition/template files remain unchanged**. This is definition/template and retained-ID verification, not deployment or an automatic legacy player/world-data upgrade.

The actual CalemiCrime 2.0.58/CPlots 1.0.12 party integration verified two real server-player fixtures in the same FTB party: successful purchases and sales count once for the acting player; rejected sales grant nothing; completion, reward dispensing, claim state and access remain personal; native persistence retains both players' progress; membership changes do not copy/merge progress; historical party state is preserved; and disabling individual progression restores shared routing without overwriting personal state. The configuration is restored after the test.

Portable migration regressions exercise component conversion, stable IDs, wallet value, nested filters, crates, unavailable content, dependency rewiring, template inventory slots/counts, native definition/translation reload, retained-ID progress persistence and unchanged input files. Unknown task types fail instead of being silently retired. A real converter defect was fixed: container `Slot` metadata must be removed before strict item-stack conversion and restored afterward.

## Results

| Configuration | Passed | Failed | Skipped | Reason for skips |
| --- | ---: | ---: | ---: | --- |
| Original migration + actual party integration | 26 | 0 | 0 | None |
| Pinned party CI mode | 25 | 0 | 1 | Original external-pack migration not selected |
| Same party mode in a fresh repository-only copy | 25 | 0 | 1 | Original external-pack migration not selected |
| Portable quest/migration CI mode | 24 | 0 | 2 | Original pack not selected; CalemiCrime absent |
| Baseline content CI mode | 61 | 0 | 1 | Native IE press integration unavailable |
| AE2 content CI mode | 61 | 0 | 1 | Native IE press integration unavailable |
| Cave-mine CI mode | 3 | 0 | 1 | Installed-pack ore inventory requires Create/IE |

The fresh copy contained only repository inputs, including the pinned vendor fixtures. It had no `libs/dev`, sibling projects or installed pack. Project classes were compiled from scratch with build-cache reuse disabled; the shared Gradle dependency/transformation cache was available.

Evidence logs: `build/quest-original-migration.log`, `build/quest-party-verification.log`, `build/quest-party-clean-checkout.log`, `build/verification-{baseline,ae2,quests,cavemine}.log`. Each mode writes `test-results/gametest.xml` under its `build/ci-gametest/<mode>` world. A machine-readable evidence summary is `validation/quest-verification-summary-2026-10-17.json`.

Final `build compileQuestVerificationJava` and release packaging checks passed (`build/quest-final-build.log`). Verification classes, reporting code, migration fixtures and third-party JARs are excluded from the release. Production JAR bytes remain unchanged: SHA-256 `5fcde303a3cac86d70e89ca84958949748f2dd5bbd91e0da286f168eff423e82`.

## Reporting and CI changes

Unmet integration prerequisites are filtered before registration, logged as `SKIPPED` with reasons, and included as JUnit `<skipped>` cases. They are no longer counted as successful executions. Assertion failures remain failures. A fresh report is mandatory after each GameTest launch, closing a loader-startup case that could return exit code zero; stale reports are removed first.

CI now has a dedicated pinned party job. Its report validation requires the actual party test to execute. Portable quest and party jobs require the migration fixture to execute. The validator rejects missing reports/cases, required skips, failures, empty/all-skipped runs and inconsistent totals. All five validator regression tests passed. The workflow parsed successfully with five gameplay variants and uploads XML/logs on failure. GitHub-hosted execution remains for the next push/manual run; the equivalent configurations passed locally.

Full-registry verification encountered unrelated third-party warnings, including Railways loot references to absent optional integrations and overlapping corpse mixins. They did not fail the verified tests. The standalone old quest addon and unrelated operational/BlockMigrator/NPC runtimes were excluded; the latter NPC runtime cannot boot in this GameTest environment and is not referenced by the source questbook. No installed pack, original world or shared published release was changed.

Reproduction and coverage details: `docs/QUEST-VERIFICATION.md`.
