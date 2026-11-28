# City generation validation — 2026-10-04

Release: `build/city-release/crimeadditions-1.0.6.jar`.

SHA-256: `63BF3E934AD8292A24D69EED46CB822682918E189B3A53ED84F673B1716C4D0B`.

The final build and five-phase dedicated-server integration suite passed against a frozen copy of this source project at `build/city-source-snapshot`. Another user-authorized chat was editing agriculture code concurrently; no edits to its files were made here. The snapshot includes the shared source state captured at that time, including agriculture additions already present, and excludes later edits. This validates the generation feature, not that other feature's gameplay or visual assets. The jar is kept in `build/city-release` to avoid overwriting the other chat's release output.

The final run used Minecraft 1.21.1, NeoForge 21.1.252 and the installed generation-mod subset listed in [the implementation guide](CITY-GENERATION.md). The runner created a new disposable world with the unchanged vanilla noise generator and seed 71173. BlockMigrator was not loaded in these tests. Logs are in [validation/city-generation](validation/city-generation).

| Phase | Result and assertions |
| --- | --- |
| baseline | Passed. Disabled generation produced ordinary terrain, no provenance; existing city and outside chests were populated with seven diamonds. Saved city block palettes, biome palettes, block entities and structure data were recorded. |
| enabled | Passed. Axis chunks -65 and 64 were new marked empty FULL chunks; -64 and 63 remained inside. Lighting and biome data were valid. Skipped task callbacks did not execute at any of the seven terrain-producing stages. |
| reloaded | Passed after full shutdown/startup. Provenance/void persisted; a chest built in void and its diamond inventory survived. Recorded city contents were unchanged. |
| compat | Passed. Fresh C2ME-created outside chunks were marked and void, while a fresh inside chunk generated terrain. Required mixins operated with installed C2ME/ScalableLux and generation mods. |
| expanded | Passed with bounds enlarged to -2048/2048. Previously saved void stayed void; player builds/inventories and exact city data stayed intact. Fresh unsaved admitted chunks generated terrain. C2ME-generated saved void retained provenance and valid lighting after restart. |

Each enabled phase also exercised real `SimpleBlockFeature` placement against outside destinations on all four edges, real two-block `StructureTemplate` placement straddling X=1024 (inside stone retained, outside stone refused), synthetic block/entity writes on all four edges, direct ProtoChunk block writes, and unchanged unmarked existing ProtoChunk contents. Original generator NBT codecs successfully round-tripped in every final phase. Nether and End chunks did not acquire provenance; policy checks covered custom/world2/world3 dimension IDs and disabled behavior. Invalid alignment was rejected by the bounds constructor.

Final `build` passed with the cached Minecraft artifacts (`-x createMinecraftArtifacts`, `--no-daemon`, `--no-configuration-cache`, `--no-problems-report`). The jar was inspected for all city classes/mixins and mixin metadata; it contains no GameTest classes. Initial exploratory failures identified the C2ME bypass, which was fixed, and a test corner already generated during the disabled baseline, which was changed to an unsaved coordinate. One exploratory Gradle invocation reported a locked problems-report file after successful server assertions; final runs disabled that report and passed normally. Minecraft exit status alone was not used as evidence.

Limits: no production city or archived 1.18.2 world was loaded or rewritten; no cleanup or archive restoration was executed. BlockMigrator 1.0.14 startup ordering was checked against its source and NeoForge lifecycle source, not by executing a cleanup. No human player session, full pack/KubeJS configuration, naturally selected boundary-spanning large structure, physical custom dimension, unknown generator, or arbitrary future mod version was certified. Entity rejection was exercised through generation APIs; saved player entities were not exercised in an interactive session. Expansion intentionally has no untouched detector and no deletion implementation; the documented reviewed offline dry-run workflow remains required.
