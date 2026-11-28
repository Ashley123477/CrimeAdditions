# Validation

## Hydrochloric acid (2026-10-03)

Build and compilation passed using cached Minecraft artifacts (`-x createMinecraftArtifacts`, because the existing artifact is locked). Both new acid GameTests passed with Mekanism 10.7.19.85 and with `-PwithoutMekanism`: bucket placement/pickup, source and shallow-flow contact damage, no damage above the liquid surface, no extra sticky drag, swimming/drowning flags, downward/horizontal flow, finite sources, optional chemical registration and conditional rotary recipe loading. Each full suite ran 51 tests with 50 passing; the unrelated molten-obsidian `slowflowfallsandhaslimitedreach` test failed in both runs. That separate feature was not changed for this task.

The isolated client render check passed and the generated screenshot was inspected: the acid bucket has its metal bucket shell and pale tinted liquid, with no missing texture. Four existing bill sprites appeared as missing textures in that preview; this check does not certify unrelated artwork. Logs: `validation/hydrochloric-acid-mekanism.log`, `validation/hydrochloric-acid-standalone.log`, `validation/hydrochloric-acid-client.log`. Preview: `validation/hydrochloric-acid-client.png`. The temporary early loading-window setting was restored after the client exited. Fresh unsandboxed `--no-daemon` Gradle processes were required to avoid the local bootstrap jar-access issue. No in-world visual swim test was performed.

## Venom (2026-10-01)

Follow-up: the bucket now preserves every vanilla Minecraft water-bucket outline and metal pixel; only its 24 liquid pixels change to green. Venom flow updates every 15 ticks and loses one level per block, with seven-block spread on flat ground. Removed the extra sticky movement multiplier, reduced viscosity to 2000 and increased fluid push to 0.0115. Build and all 37 current GameTests passed, including the revised venom flow checks. The running client locked the existing Minecraft artifact, so verification reused it with `-x createMinecraftArtifacts`. Restart the client to load the updated Java behavior.

Build and all 15 GameTests passed with the development Mekanism installation. New venom tests verify bucket placement and source pickup, five seconds of Poison I from source and flowing liquid, no poison when standing above a shallow fluid surface, delayed flow, two-level decay per block, three-block spread and disabled source conversion. The green bucket sprite is native 16×16 pixel art, retained in `tools/export_refined_items.cjs`. Venom uses the vanilla animated water textures with a green tint. In-world client rendering was not separately smoke-tested for this addition.

Environment: Windows, Java 21.0.12, NeoForge 21.1.252, Minecraft 1.21.1. Validation occurs only inside this project. The old 1.18.2 world and BlockMigrator were not modified.

## Automated runtime checks

Five GameTests pass in standalone CrimeAdditions and with the installed Mekanism 10.7.19.85, IE 12.4.2-194 and More Mekanism Processing 6.8 jars:

1. All 16 liquid block LEVEL values, source/flowing/falling distinction, fluid amounts, canonical falling round trip, bucket registration, disabled source conversion.
2. Scheduled downward and horizontal sewage flow in a temporary test structure.
3. Both ore families and both substrates: stone tool accepted, wooden tool rejected, Silk Touch returns exact ore, 128 random trials per ore of base and Fortune III drops, bounded yields and observed Fortune increase.
4. Clothing slot assignment, zero defense/toughness, unenchantability, absence of raw-mineral crafting and milling shortcuts.
5. Optional recipe presence/absence, actual Mekanism sulfur output ID, saltpeter tag interoperability, and absence of crafting recipes producing owned niter dust. MMP's existing niter crusher route takes precedence when present.

Logs: `validation/standalone.log` and `validation/compatibility.log`. No Phase 1 recipe/loot/tag decoding errors were observed. The full installed modpack is not launched by these tests; optional integration tests use the three relevant jars in an isolated runtime.

## Client rendering

The opt-in development client smoke check opens a separate `run-visual` directory, never opens a world, renders an adult player skin wearing the custom equipment models with the final texture maps, from front and back, renders every resource/ore/bucket item, verifies both sewage atlas sprites and saves a screenshot before exiting. Client/model output is in `validation/client-render.png` and `validation/client.log`. A separate sprite contact sheet is `validation/texture-preview.png`.

This verifies asset loading and actual client model rendering. It is not an exhaustive multiplayer/NPC pose test or a production sewer migration rehearsal. Ore loot and fluid physics are independently exercised by GameTests.

## Reproduce

```powershell
./gradlew.bat build
./gradlew.bat runGameTestServer
./gradlew.bat runGameTestServer '-PcompatModsDir=C:\path\to\1.21.1\mods'
./gradlew.bat runClient -PvisualSmoke=true
```

`compatModsDir` only loads Mekanism, IE and MMP for development; these jars are never bundled in the release. Tests live in `src/gametest`, outside the main jar. Normal `runClient` remains available for manual play testing.

On this machine the default Gradle home resolved to unwritable `C:\.gradle`, so commands set `GRADLE_USER_HOME` to the project `.gradle-user`. Java's archive extraction needed a fresh unsandboxed `--no-daemon` Gradle process. During final verification an already-running development client locked the compiled Minecraft jar, so final commands used `-x createMinecraftArtifacts -x downloadAssets` to reuse the artifacts already built successfully against the same NeoForge version. CrimeAdditions compilation, resource processing, packaging and tests were still run. The running client was not terminated.

## Final artifact

`build/libs/crimeadditions-1.0.0.jar`: 95,020 bytes. SHA-256: `ea7907d839cdaf59921d7c64e4a49088c1408e6afea5eda9984c6c0e296ba63e`. Final build, all five standalone GameTests and the full-player uniform rendering check passed after the UV correction. The jar contains all 15 production PNGs, excludes development test classes, and contains no worldgen resources. All 219 legacy KubeJS source hashes still match the audit manifest.

The subsequent lettering/hand-cap resource correction passed build and the isolated client rendering check. A raw-alpha check confirms every pixel of the lower arm cap is transparent. Gameplay code and data did not change; the earlier five GameTest results remain applicable.

The Thermal item texture follow-up passed build and the isolated client preview. All three PNGs inside the release jar were verified byte-for-byte against the supplied Thermal 1.18.2 originals. `validation/thermal-items.png` shows sulfur, niter and niter dust left to right. The earlier general sprite contact sheet predates this item revision. No gameplay code/data changed.

## Grower routing, incremental FE and fans (2026-09-30)

All eight GameTests passed with development Mekanism loaded. New tests verify FE on every disabled face, corrected left/right orientation for every horizontal facing, idle side-update tags, incremental FE with an uneven 101 FE / 4 tick cost, pause/resume, reload, and no double charge for legacy prepaid batches. Side port centers retain the fan view, and colored markings remain legible when idle. In-flight total FE is saved as `JobEnergy` in schema 2; legacy jobs without this field already paid in full.

The side fans now use eight texture frames derived from the existing side artwork. Only the original blade pixels rotate; the grille and hub stay fixed. While idle the world and GUI render the original side artwork directly, without a texture overlay that could cover the fan. World rendering and the configuration preview share the same frame selection when active. The frame sheet is 16x128 with no partial alpha. `tools/export_grower_fan.cjs` regenerates it after side-art changes. Build and client render smoke checks cover this visual change.

## Bucket sound and returned plants (2026-09-30)

All 13 GameTests passed. New checks cover one bucket-empty sound on successful filling, no sound or bucket use when full, output-space reservation including the returned plant, one returned plant after save/reload, schema-2 batch migration and opt-in augment retention through `GrowerPlantRetentionEvent`. A reserved returned plant is also available for dropping if the machine is broken. Schema 3 persists this reservation and deferred migration. The updated EMI fixture verifies that plants are inputs and returned outputs; only substrate is a default catalyst. The client render check confirms the idle fan uses its original side artwork.

## Crushing-only raw mineral processing (2026-09-30)

Removed crafting-table conversions from apatite, sulfur and niter into dust. Apatite's Create route now uses Crushing Wheels instead of milling. Existing Mekanism crushing and dust interoperability recipes remain. Build and all 13 server GameTests passed. Release archive inspection confirms the deleted crafting/milling recipes are absent and the four crusher recipes are present. Create's recipe format was checked against its installed 6.0.10 jar.
# Latex validation (2026-10-03)

`gradlew.bat build runGameTestServer -x createMinecraftArtifacts --no-daemon` passed using the project `.gradle-user` cache and Java 21. All 44 required GameTests passed, including two new latex tests covering placement/pickup, empty collision, mild horizontal drag with unchanged vertical movement, machine bucket drain/refill, delayed horizontal/vertical flow and finite sources. The build reused existing Minecraft artifacts; normal mod compilation and packaging ran. The 16x16 bucket sprite was exported and inspected. In-world client rendering was not separately tested.
