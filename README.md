# CrimeAdditions

Current version: **1.0.50**, with [movement quest distances in blocks and cumulative CEconomy item and money trading statistics](docs/QUEST-STATISTICS.md), [cosmetic armour hidden in PvP zones](docs/PVP-COSMETICS.md), [further zoom-out in the FTB Quests book](docs/QUEST-ZOOM.md), missing Mekanism chemical names restored and [FTB Quests menus that fit long titles on-screen](docs/QUEST-MENU-LAYOUT.md). It retains the garage-door crash fix, trash-bin hitboxes that never load chunks during shape or lighting queries, bounded trash-container repair, shared grower recipe caching and scheduling, and safer offline tests. It includes integrated quests, [multi-product Nifty vending machines](docs/VENDING-MACHINES.md), [trash barrel/dumpster interaction](docs/trash-barrel-dumpster-1.0.38.txt), NPC facing locks and [legacy keycard successors](docs/LEGACY-KEYCARDS.md). See [portable builds and gameplay CI](docs/BUILDING.md) for dependency pins and verification commands.

[1.0.41 chunk-loading fix](docs/MAINTENANCE-1.0.41.md) covers the trash-bin lighting-worker stall and saved helper upgrades. [1.0.40 maintenance notes](docs/MAINTENANCE-1.0.40.md) describe dedicated-server performance fixes and runner safeguards. [1.0.39 notes](docs/MAINTENANCE-1.0.39.md) cover earlier structure-guide and cave-save fixes. Progression recipes and economy redemption are unchanged.

CrimeAdditions (`crimeadditions`) is the C&K city/server content layer for dedicated multiplayer servers on Minecraft 1.21.1 and NeoForge 21.1.262, using Java 21. Singleplayer and LAN-hosted integrated servers are outside its supported deployment scope.

CrimeAdditions supplies permanent sewage, sulfur/niter/apatite mine resources, optional technology-mod processing, a three-piece prison uniform and the Industrial Grower. The grower has datapack-driven crops, water/FE/Phyto-Gro costs, optional JEI/EMI integration and reusable configurable sides with a fixed front. No natural world generation is added.

## Configuration

Server configs are generated under `config/crime/`: `crimeadditions-cavemine-server.toml`, `crimeadditions-certus-server.toml`, `crimeadditions-city-server.toml`, `crimeadditions-server.toml` (augments), `crimeadditions-drugs-server.toml`, and `crimeadditions-vending-server.toml` (when CEconomy and Nifty are installed). They remain server configs and sync to clients. For a world-specific override, place the matching file under `<world>/serverconfig/crime/`.

When upgrading, move existing CrimeAdditions TOML files from `config/` into `config/crime/`, and any world overrides from `<world>/serverconfig/` into `<world>/serverconfig/crime/`, before starting the server to retain your settings.

## Build and verification

For the prepared local vending/trash and duplication runner, use `.\test-offline.bat`. It runs both suites offline and verifies saved items after a fresh server restart. See [local offline tests](docs/LOCAL-OFFLINE-TESTS.md) for results and optional single-suite commands.

Latex is available as `crimeadditions:latex_bucket` in the CrimeAdditions creative tab. It places a milky-white fluid that can be collected again with an empty bucket, and supports standard machine fluid containers. It flows every 15 ticks (water: 5), spreads up to seven blocks across flat ground, falls normally and cannot form infinite sources. Players can wade and swim through it with mild horizontal resistance, while upward movement remains normal. Deep latex can drown you, like water. No survival recipe or drying mechanic is added.

The fluid represents concentrated natural rubber latex: a pourable aqueous liquid, approximately 940 kg/m3 and 80 mPa.s, based on [Sumitomo Seika's natural latex comparison](https://www.sumitomoseika.co.jp/en/product/131/). Wet latex is viscous; drying rubber films can be tacky. The flow timing and 15% horizontal velocity damping are gameplay approximations, not a physical simulation.

```powershell
./gradlew.bat build
./gradlew.bat runGameTestServer
./gradlew.bat runClient -PvisualSmoke=true
```

The release JAR is `build/libs/crimeadditions-1.0.50.jar`. Public dependencies resolve from pinned Maven releases; the exact CEconomy integration binary is versioned in `libs/vendor`. Builds do not require an installed modpack or sibling project. Shared-folder publication is explicit: `publishLatestJar -PworkspaceReleaseDir=<destination>`. The visual smoke client uses `run-visual`, renders a preview and exits without opening a world. Normal `runClient` uses the usual development directory. See [build and CI instructions](docs/BUILDING.md) for the gameplay matrix, dependency checksums and optional local integration overrides.

## Documentation

- [Thermal crop crates, cakes and Phyto-Soil](docs/THERMAL-AGRICULTURE.md): 24 storage blocks including Crate of Sadiroot, four functional cakes, and fertile rechargeable soil. Original supplied Thermal textures; no Thermal runtime dependency.

Hydrochloric acid is available as `crimeadditions:hydrochloric_acid_bucket` in the creative tab. Its source fluid and block use `crimeadditions:hydrochloric_acid`; flowing liquid uses `crimeadditions:flowing_hydrochloric_acid`. It is a translucent, lightly tinted aqueous solution with water-like flow (5 ticks), normal wading/swimming, and no sticky drag. Density/viscosity approximate 30% HCl (1150 kg/m3, 1.9 mPa.s); these are gameplay approximations, not a concentration simulation. It can drown entities, extinguish fire, and cannot hydrate farmland or create infinite sources. Submerged contact deals one heart of magic-type damage, using normal damage immunity timing. It does not dissolve terrain. Source blocks can be collected with empty buckets.

With Mekanism 10.7.19+ installed, `crimeadditions:hydrochloric_acid` is also registered as a liquid chemical, distinct from Mekanism's hydrogen chloride gas. The Rotary Condensentrator converts fluid and chemical 1:1 in either direction. This is a gameplay bridge, not a real chemical reaction. Mekanism remains optional; the fluid and bucket work without it. There is no production/crafting recipe yet. The bucket uses NeoForge's dynamic vanilla bucket model, tinted from the fluid. Run `node tools/generate_acid_resources.cjs` to regenerate its resources; `-PwithoutMekanism` runs development checks without Mekanism.

Physical reference: [PubChem hydrochloric acid](https://pubchem.ncbi.nlm.nih.gov/compound/Hydrochloric-Acid) describes the aqueous acid as a colorless, watery liquid. The faint tint is for in-game visibility.

Molten Redstone (`crimeadditions:molten_redstone_bucket`) is available in the creative tab and can be placed and collected with ordinary buckets. It is a glowing red, viscous molten mineral: traversable with strong horizontal drag, while swimming upward remains possible. Contact with source or flowing liquid ignites entities for five seconds and deals lava-type damage (4 health points per hit, subject to normal damage immunity). Fire Resistance protects against the heat. It flows every 30 ticks, spreads up to three blocks on flat ground, falls normally and cannot form infinite sources. Light level is 12. Density, viscosity and temperature are fictional gameplay values. There is no acquisition recipe yet.

Venom is available as `crimeadditions:venom_bucket` in the CrimeAdditions creative tab. Place and collect it with a bucket. It is green and updates its flow every 15 ticks, between water (5 ticks) and Overworld lava (30 ticks). It spreads up to seven blocks on flat ground and uses normal fluid movement without an extra sticky slowdown. Source and flowing venom apply five seconds of Poison I, refreshed while touching the liquid. It cannot form infinite sources and has no crafting recipe. The bucket retains Minecraft's standard bucket shape and metal shading, with green liquid.

- [Industrial Grower, recipes, configurable sides and launch validation](docs/industrial-grower/README.md)
- [Old Insolator findings and migration schema](docs/migration/industrial-grower/REPORT.md)

- [Phase 1 content, registry IDs and sewage migration contract](docs/PHASE-1.md)
- [Validation results and local build details](docs/VALIDATION.md)
- [Old Ashley mod dependency inventory](docs/migration/ASHLEYSCRIMEADDITIONS.md)
- [Thermal and TConstruct progression inventory](docs/migration/THERMAL-TCONSTRUCT.md)

CalemiCrime remains external. CrimeAdditions does not depend on TConstruct, Thermal or BlockMigrator, and does not register aliases for old content. The supplied KubeJS files were audited without modification.

Production resources are checked in. `tools/generate_resources.py` rebuilds JSON data. Development tests and preview code are excluded from the release jar.

## Apatite (1.0.1)

Adds `crimeadditions:apatite_ore`, `crimeadditions:deepslate_apatite_ore` and `crimeadditions:apatite`. Stone pickaxe or better; drops 4â€“9 crystals with Fortune, Silk Touch returns the ore, and normal mining grants 1â€“3 XP. Both ores and the crystal have common ore/gem tags and appear in the creative tab. No world generation. Original teal crystal artwork; no Thermal textures used.

Dust, Phyto-Gro and the Industrial Grower are implemented; their current behaviour is documented below and in the Industrial Grower guide. Migration mappings remain a separate tool's responsibility.

`-PserverSmoke=true` uses an isolated server directory and shuts down after startup. JEI loads by default in development runs; `-PwithoutJei` excludes it. `-PwithEmi` also loads EMI for testing, or combine it with `-PwithoutJei` to test EMI alone. Both integrations are optional for players. Viewer jars and development launch helpers are excluded from the production jar.

Industrial Growing recipes appear in both viewers with Water, Phyto-Gro, energy and time costs, harvest ranges and chances. Plants are batch inputs and return to output by default; only substrate is a catalyst. Plant retention is available through a server event for future augments. Native EMI recipes replace JEI bridge copies when both viewers are installed. Variable harvest quantities are excluded from EMI recipe-tree calculations. The expandable side panel is excluded from both viewer overlays.

Item sprites are authored directly at 16×16 by `tools/export_refined_items.cjs`, using opaque colors and transparent backgrounds. Re-export with Node and the Sharp dependency; the texture import scripts also call this exporter.

Mekanism 1.21.1-10.7.19.85 resolves from a pinned Maven artifact for normal development runs through Gradle `localRuntime`, and its API is used through `compileOnly`. It is an optional mod dependency and is not included in the release JAR. Use `-PwithoutMekanism` to exclude it at runtime.

Grower item sprites are native 16×16 pixel maps from `tools/export_refined_items.cjs`. Re-export with `node tools/export_refined_items.cjs` when Sharp is available.



## Permanent progression identities (1.0.2)

Adds separate Sulfuride Dust, standard Money Ink source/flow/bucket, four bill stages, a reusable IE-compatible Counterfeit Money Press mold item, and controlled-mine Certus Quartz Ore dropping AE2 crystals. Recipes, mold acquisition and economy redemption remain with later progression scripting. See [implementation, migration mappings and validation](docs/PERMANENT-IDENTITIES.md). All new artwork is drawn directly at its final 16x16 or 32x32 resolution; no enlarged-image downscaling.

## Texture correction (1.0.5)

The permanent items use the established refined-resource workflow: direct native pixel grids, a vanilla-exact Money Ink bucket (only its 24 liquid pixels change), and a vanilla-backed Certus ore. All four bills share an original angled 32x32 mask: damp blank, dry blank, neutral printed, then finished green. The mold uses a separate IE-style steel slab and rectangular die. Production textures are never downscaled. See [texture provenance](docs/TEXTURE-SOURCES.md).

Deepslate Certus Quartz Ore (`crimeadditions:deepslate_certus_quartz_ore`) shares the stone variant's AE2 crystal drops, Fortune, Silk Touch and 2�5 XP, with deepslate hardness and sound. Its texture copies the existing quartz pixels onto the supplied native deepslate reference without resizing. Both variants are available in the creative tab and common ore tags; neither generates naturally.

## Fast flight movement (1.0.22)

Operators and creative players bypass the player displacement checks that cause fast-flight corrections. Grant other trusted players the crimeadditions.movement.bypass permission through a NeoForge permission handler. See [movement permissions and setup](docs/MOVEMENT-PERMISSIONS.md).

## Integrated quest features (1.0.29)

CrimeAdditions now includes every CrimeQuestAddons gameplay feature: nine legacy tasks, successful CEconomy buy/sell tasks, repeat-table rewards, secret tasks, quest completion thresholds and incompatibilities, structure previews, loot-crate blocks, cursor zoom and migrated filters. See `docs/QUEST_FEATURES.md` for the retained feature inventory. Source implementation and legacy IDs are preserved; CrimeAdditions initializes the module directly.

Install the same current CrimeAdditions version on server and all clients and remove the separate CrimeQuestAddons JAR from both. The integration has shipped since 1.0.29. FTB Quests 2101.1.36, FTB Filter System 21.1.4 and CEconomy 1.0.14 or newer are required, along with their dependencies. Keep CalemiCrime's individual quest progression enabled if personal progression within parties is required. The old buy/sell listeners cannot count these task classes twice.

Existing `questsadditions:*` task/reward/crate IDs, `calemicrime:buy`/`sell`, and `crimequestaddons:legacy_filter` remain valid. Cursor zoom retains `config/crimequestaddons-client.toml` (`mouse_zoom`, default false). Both sides must update together for the quest network extensions.

`quest-delivery/config/ftbquests/quests` includes the migrated questbook and its language table. Back up existing definitions before installing it; this is an optional definition replacement, never an automatic world/progression migration. Copy `quest-delivery/quests_structures` into the server working directory's `quests_structures` folder when using those templates. Existing templates already there continue to work. Resource-pack structure pictures retain `assets/questsadditions/textures/structure_icons/`.

Build checks: `./gradlew.bat check assemble compileQuestVerificationJava`. Run the portable quest/migration suite with `./gradlew.bat runGameTestServer -PquestChecks`, the actual CalemiCrime party integration with `-PquestPartyChecks`, or the client smoke with `./gradlew.bat runClient -PquestClientSmoke`. Verification sources are excluded from the release JAR. Unavailable integrations are logged and reported as JUnit skips. The full original-pack migration uses explicit read-only inputs and isolated outputs; see [migration and party verification](docs/QUEST-VERIFICATION.md). `docs/QUEST_SOURCE_VALIDATION.md` records the original addon's historical evidence. Quest dependencies resolve from pinned public Maven artifacts; no installed pack directory is used for portable CI.

## Duplication compatibility fixes (1.0.31)

Includes IE workbench/assembler corrections, quiver safeguards, AE2 cardboard pickup containment, Chipped workstation repairs, and additional Create, Storage Drawers, Mekanism Covers, pulley, charging and cooking-container fixes. See [fix behavior and integration verification](docs/DUPLICATION-FIXES.md). Live deployment is a separate operation.

## Garage-door crash fix (1.0.42)

Optional Macaw's Doors 1.1.5 compatibility replaces recursive connected-door updates with a queue, respects rejected block changes and world-height limits, and preserves fresh redstone state. Eight native garage regressions passed; a separate control reproduced the original overflow with the patch disabled. See [implementation, evidence and manual deployment check](docs/GARAGE-DOOR-FIX.md).
