# Migration and party-progression verification

All verification code is in development source sets and is excluded from the release JAR. These commands write test worlds, reports and converted copies inside this checkout. They never replace live definitions or upgrade original worlds.

## Portable migration regression

```powershell
./gradlew.bat runGameTestServer -PquestChecks -PciChecks -PwithoutMekanism -PwithoutJei
python tools/check_gametest_report.py build/ci-gametest/quests/test-results/gametest.xml --require portablelegacymigrationandnativereload --require unknownlegacytaskisaconverterfailure
```

The checked-in legacy fixture exercises stable quest/task IDs, block/item successors, wallet currency conversion, nested OR filters, loot-crate components, unavailable quest/reward retirement, dependency rewiring, template block/inventory conversion, preserved container slots/counts, native questbook export/reload, translation persistence, and saved progress under retained task IDs. Source fixture bytes are checked after conversion. Unknown task types must fail as converter gaps instead of silently retiring quests.

This regression caught and fixed a container conversion gap: `Slot` is container metadata and must be removed before invoking the strict item-stack converter, then restored on the converted inventory entry.

The 1.0.39 suite also checks structure validation with disabled/stale filters, enabled matching and missing filters, empty-hand validation, normal building items, and server packet rejection after changing the held item. Hosted CI requires these checks by name. The actual client handler is exercised by `./gradlew.bat runClient -PquestClientSmoke -PwithoutMekanism -PwithoutJei --no-configuration-cache`; its fresh success marker also covers native quest UI/sync and block/fluid/block-entity ghost rendering. Hosted client CI uses Xvfb/software OpenGL.

## Actual party integration

```powershell
./gradlew.bat runGameTestServer -PquestPartyChecks -PciChecks -PwithoutMekanism -PwithoutJei
python tools/check_gametest_report.py build/ci-gametest/party/test-results/gametest.xml --require partymembersdonotsharetradeprogress --require portablelegacymigrationandnativereload
```

This mode loads the actual pinned CalemiCrime 2.0.58 and CPlots 1.0.12 binaries plus their explicitly pinned public runtime dependencies. Their integration binaries are versioned and SHA-256 verified in `libs/vendor`; nothing is loaded from a sibling project's changing output. The required supporting releases are Create 6.0.10, Curios 9.5.1, Storage Drawers 13.11.4, Cosmetic Armor Reworked 1.21.1-v1, Sophisticated Backpacks 3.26.12.2208, Sophisticated Core 1.5.13.2404 and Corpse 1.21.1-1.1.21. Create supplies its own pinned nested Flywheel/Ponder dependencies.

The test uses two distinct server players in the same native FTB party. Real CEconomy purchases/sales must update only the acting player's quests, and a rejected sale must grant no progress. It checks independent completion, actual reward dispensing and claim history, native save/reload, owner-only access, preservation of historical party progress, and joining/leaving/rejoining. It also simulates a restart-applied `individualQuestProgression=false` setting and verifies native shared-party routing without rewriting saved personal state. The setting is restored in `finally`.

CI has a dedicated `party` job. Its report validator requires the party check to actually run: a skipped or missing party check makes that job fail.

## Full original-pack definition migration

The complete original questbook needs the original definitions/templates, the approved mapping resources, the exact successor JAR and the target content registries. Supply those paths explicitly:

```powershell
./gradlew.bat runGameTestServer -PquestMigrationChecks -PciChecks `
  '-PquestLegacyRoot=C:/path/to/Server Files 1.18.2' `
  '-PquestMappingsRoot=C:/path/to/BlockMigrator 1.21.1' `
  '-PquestSuccessorJar=C:/path/to/blockmigrator-1.0.56.jar' `
  '-PquestMigrationModsDir=C:/path/to/current/server/mods'
python tools/check_gametest_report.py build/ci-gametest/migration/test-results/gametest.xml --require migrateandloadquestbook --require partymembersdonotsharetradeprogress
```

The source root must contain `config/ftbquests` and `quests_structures`. The mappings root supplies its migration JSON and approved inventory-successor resource. The converter reads the explicitly selected BlockMigrator JAR's approved item-successor table without running BlockMigrator as a mod. It no longer searches for whichever JAR happens to be newest.

Target pack JARs are an explicit local integration input, outside the portable CI pins. Pinned quest/economy/party dependencies replace duplicate pack versions. The retired standalone CrimeQuestAddons, operational server plugin, BlockMigrator runtime and CustomNPCs are excluded. CustomNPCs cannot boot in this GameTest server and is not referenced by the original quest definitions. No original pack configuration/scripts or world files are launched.

Expected definitions with the verified mapping set: **770 source quests, 750 retained, 20 retired, 937 loaded tasks**. Every retained quest and task ID must match the original source, and native loading/export/reload must preserve the complete retained set and translations. The earlier delivery's 24 retirements are narrowed by four explicitly identified tin-ingot checklists: `0B0C795E69E064DD`, `2C4BE32331BECF1B`, `18B38618CABBB530`, `18A172AEE0866CEE`. The current approved successor is `thermal:tin_ingot` → `mekanism:ingot_tin`. No additional retirement is silently accepted.

Converted copies, retirement archives, notes, replacements and native exports are under `build/ci-gametest/migration/migration-verification/original-*`. Existing `quest-delivery` and original definitions/worlds are not overwritten. This verifies definition/template migration and retained native progress IDs; it does not claim an automatic conversion or deployment of legacy 1.18.2 player/world data.

## Honest skips and failure handling

Minecraft's reporter exposes success/failure callbacks. The development harness filters unmet integration prerequisites before registering their tests, logs `SKIPPED <name>: <reason>`, and emits standard JUnit `<skipped>` cases. Executed assertion failures remain failures. The original-pack test is skipped in portable CI because external original-pack inputs were not selected; the party test is skipped only in modes that do not load CalemiCrime. Missing IE/native-mold and installed-pack cave checks are reported the same way.

Each run writes `test-results/gametest.xml` inside its isolated game directory and logs a `VERIFICATION: N passed, N failed, N skipped` summary. `runGameTestServer` removes the previous report before launching and requires fresh results, catching loader failures that incorrectly return exit code zero. CI additionally checks report totals and rejects missing/skipped required cases. Report-validator regression tests run in the build job. Hosted CI uploads XML/logs even on failure.
