# CrimeQuestAddons 1.0.0 validation

Text restoration, 7 October 2026: the original export omitted FTB's separate translation save. Corrected migration restores legacy text by surviving ID and writes `delivery/config/ftbquests/quests/lang/en_us.snbt`, including all 21 chapter titles. All 24 isolated full-pack GameTests passed, including native translation save/load/save equality and the restored Luxury Living title (`test-text-restoration.log`). No release JAR change is required. The corrected full questbook archive is `build/libs/CrimeQuestAddons-questbook-1.0.0-text-fixed.zip`.

Verified 7 October 2026 with Java 21 and **NeoForge 21.1.256**. Official latest-version check: `https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge`, numeric stable `21.1.*` ordering. The final release SHA-256 is **BB3A7BAB91ED16421EA5DEE0ABF5593CC11F4DA0E201BD38D2EE172A415C8AEB**.

## Completed checks

| Run | Result | Evidence |
|---|---|---|
| Installed-pack isolated server | **24/24 required GameTests passed** on final production code | `test-final-pack.log`, completed 12:13:33 |
| Baseline without CalemiCrime | **22 substantive tests passed**, plus two conditional skips for pack questbook/Calemi personal-party routing; runner reports 24/24 | `test-final-baseline-build.log` |
| Baseline integrated client | Quest sync, secret-task panel, structure editor, cursor-anchor zoom and vanilla ghost models/fluids/BE rendering passed | `test-final-client.log`; screenshot reviewed |
| Pack integrated client, CustomNPCs excluded | Client assertions passed and fresh world shut down normally. Migrated Create mixer template, ordinary blocks, chest, water/lava preview rendered; final screenshot reviewed. No invalid-air stack error after template cleanup | `test-pack-client.log`, completed 12:16:39; `run-client/screenshots/crimequestaddons-smoke.png` |
| Native FTB questbook import/export | **746 quests / 905 tasks**, 21 chapters, eight groups, five tables loaded; 24 obsolete quests archived from 770 original quests | `delivery/counts.txt`, `delivery/loaded-counts.txt`, `delivery/retired-quests.tsv` |
| Both structure templates | Vanilla structure data fixing, registry validation, approved block/item conversion, removal of empty item entries; decode succeeds | `delivery/quests_structures`, `delivery/migration-notes.txt` |
| Release archive | 74 entries; no verification classes, migration fixture, decompiled classes or old ARR asset collection | Inspected ZIP entries; release contains only `main` outputs |

The baseline run predates the final preview-only model-data/message adjustments. The final pack server and pack client runs include those adjustments. Baseline functionality was also verified after crate pick/drop preservation was added.

Server tests include real successful CEconomy purchases and sales, wallet balance changes, rejected transactions, no duplicate counting with CalemiCrime 2.0.40's old listener present, prerequisites/sequences, long counts/clamping and non-inventory completion. Two players sharing an FTB party maintain distinct personal progress with CalemiCrime's existing routing enabled.

The remaining tests cover eleven task save/network round trips, timer persistence/reset, block and item-use success paths, entity/NBT/filter restrictions, actual entity deaths, day/player-NBT checks, arbitrary minimum-task completion, incompatible quest starts/progress, repeat reward payouts/reset, native choice packet delivery and replay rejection, four structure rotations/air validation, server lock/session/template checks, and loot-crate type/components/pick/drop/guaranteed-weighted reward semantics.

## Test boundaries and pack findings

- Tests use separate fresh worlds under this project. Installed pack JARs, original worlds, original quest definitions and playerdata were not changed. Playerdata migration was intentionally excluded, as requested.
- CustomNPCs is excluded only from these test runs. It assumes normal server types and fails GameTestServer initialization. With it present in a fresh integrated C2ME world, `MarkData.get` produced a concurrent modification error during chunk serialization. Evidence is retained in `test-pack-client-with-npcs.log` and its isolated world debug reports. This is outside the addon implementation; full NPC compatibility is not claimed.
- Some installed vendor JARs include development GameTests referencing absent optional integrations. The dev-only harness selects our tests / suppresses unrelated client GameTest discovery. Vendor JARs are byte-for-byte unchanged. This harness is absent from the release.
- The pack client reports an **initial `ftbquests:sync_team_data_message` error because `ClientQuestFile.INSTANCE` is null**. Later native quest synchronization, addon settings/UI/preview checks and clean shutdown succeed. This is not a clean-log or complete login-progress validation. It was explicitly handed to the CalemiCrime chat for investigation of personal-progression synchronization ordering. No claim is made that existing remote-server joins or this integration issue are fixed by CrimeQuestAddons.
- Existing vendor recipe/model warnings, the CPlots/CalemiCrime corpse-mixin overlap and update-check timeouts are separate pack findings. No vendor code was changed to hide these errors.
- Server structure completion deliberately checks block states and required air, not full BE inventory/NBT or template entities, matching the audited feature contract. BE data supports preview rendering. Custom resource-pack pictures, every third-party BE renderer, manual creative-tab interaction and real multiplayer latency have not each been exhaustively exercised.
- Build/test success does not install the addon. Deploy on both server and clients, using NeoForge 21.1.256 and the documented dependencies. The permanent addon must remain installed for its tasks, extended codecs, loot-crate and migrated filter items.

## CalemiCrime handoff

Sent to its source chat **“Check for bugs”**, thread `01a110b5-36e0-7792-90a7-7460a9a396cf`, after transaction tests passed. Scope: remove BuyTask/SellTask, their task registrations and exclusive transaction listener/registration. Preserve personal progression, FTB Teams and unrelated integrations. Preserve legacy quest IDs; CrimeQuestAddons supplies them. Verify coordinated client/server installation and saved progress continuity. The initial-sync finding above was also sent. This report records a handoff, not a claim that the other chat's removal is already complete.
