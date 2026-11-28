# Permanent city generation limit

Install `crimeadditions-1.0.6.jar` on the NeoForge 1.21.1 server, replacing the previous CrimeAdditions jar. NeoForge 21.1.252/Java 21 were tested. Keep CrimeAdditions when BlockMigrator is removed: there is no dependency on it. No cleanup was run and the archived 1.18.2 world was not modified.

## Installation and configuration

Before the queued cleanup restart, stop the server and place [this example](city-generation-server.toml) in `config/crime/crimeadditions-city-server.toml`:

```toml
[cityGeneration]
enabled = true
dimension = "minecraft:overworld"
minX = -1024
maxXExclusive = 1024
minZ = -1024
maxZExclusive = 1024
```

This NeoForge SERVER config is per world. Its `serverconfig` override takes precedence over the instance's `config` file. Keep the instance-wide default disabled; do not distribute the enabled example through `defaultconfigs` to unrelated worlds. Registration is unconditional when disabled. The shipped defaults are disabled, overworld, and the bounds above. Coordinates must be divisible by 16, minimum < maximum exclusive, and within +/-30,000,000. Invalid alignment/order aborts config loading. The dimension must be a valid resource ID. Every change needs a restart: a volatile immutable policy is captured at config Loading; live Reloading does not update it.

NeoForge's inspected `ServerLifecycleHooks.handleServerAboutToStart` loads SERVER configs, runs biome/structure modifiers, then posts `ServerAboutToStartEvent`. The policy therefore exists before BlockMigrator's cleanup callback, independently of listener ordering, and before level/chunk loads. Verify the startup log `City generation startup policy: CityBounds[enabled=true, dimension=minecraft:overworld, ...]` before `Preparing level`. Install and enable this feature before the cleanup restart. BlockMigrator's preview/confirm/backups remain separate. The locally inspected pack contained BlockMigrator 1.0.10; install the intended 1.0.14 separately.

Dimension IDs are normalized when the boundary policy is constructed: `overworld` and `minecraft:overworld` select the same dimension. Explicit custom namespaces are preserved. This normalization does not mark, rewrite or regenerate existing saved chunks.

The vanilla world border stays independent: this feature changes no border settings. Retain the current border. Expansion requires changing both generation bounds and the border explicitly.

## Generation hooks and saved worlds

There is no generator wrapper or replacement and no new generator codec. Seed, generator type, noise settings, biome source, random state, structures, modifiers and datapacks remain attached to the original generator. Existing chunks are not swept, cleared, or newly marked on deserialization. Unmarked existing outside chunks also remain intact until separate cleanup removes their archived files.

Fresh outside chunks are marked at `ChunkMap.createEmptyChunk`, before neighbors can generate into them. Marked ProtoChunks skip `ChunkStep.apply` tasks for STRUCTURE_STARTS, STRUCTURE_REFERENCES, NOISE, SURFACE, CARVERS, FEATURES and SPAWN. Their status advances normally; structure-start notification and required feature heightmap priming still happen. BIOMES uses the original generator. INITIALIZE_LIGHT, LIGHT and FULL use the original pipeline for light engine setup, skylight, full-chunk promotion and saving. No complete terrain is generated and then erased.

`WorldGenRegion.ensureCanWrite` rejects writes to marked destinations, including full saved void chunks with player builds. `addFreshEntity` rejects generation entities there. Direct ProtoChunk block, block-entity and entity-NBT insertion are guarded too. Ordinary LevelChunk player writes are unrestricted. Structures starting inside may be clipped; features retain their inside behavior, although decoration reading void across the edge can naturally differ. Existing city contents are never deliberately rewritten by this feature.

New markers apply only to the configured dimension of the currently opened saved world. Default settings leave Nether, End, custom dimension IDs, world2 and world3 unaffected. Separate saved worlds must retain disabled per-world/default settings unless intentionally configured.

### Pack compatibility

Installed C2ME 0.4.0-alpha.0.122 bypasses vanilla fresh-chunk creation. An optional `@Pseudo` mixin hooks `ReadFromDisk.createEmptyProtoChunk`, checking the returned chunk's original ServerLevel height accessor for dimension. It does not hook disk deserialization. Bytecode inspection confirmed `VanillaWorldGenerationDelegate` invokes `ChunkStep.apply`, so the same stage guard works. The optional target is skipped without C2ME; when present its injection is required. Repeat checks after updating C2ME/Minecraft.

The generation-mod subset tested includes C2ME, ScalableLux 0.3.0-alpha.0.8, Quark 4.1-486/Zeta 1.1-40, Farmer's Delight 1.3.4, Mekanism 10.7.19.85, Create 6.0.10, AE2 19.2.18, Immersive Engineering 12.4.2-194, Immersive Petroleum 4.5.0-39 and More Mekanism Processing 6.8. Standard placed features and biome/structure modifiers use the unchanged generator; outside stages are skipped and cross-edge generation APIs are guarded. ScalableLux retains control of the normal lighting stages.

This is not certification of every installed mod, script, or possible world-generation setting. Mods that directly mutate section palettes, use a real ServerLevel to write during generation, or populate chunks after generation can bypass these APIs and require separate review. Future scheduling rewrites and arbitrary custom generators require retesting. No changes to pack configs or scripts were made.

## Provenance and expansion: fail closed

New void has the persistent NeoForge chunk attachment `crimeadditions:city_void_version`, integer version 1. NeoForge copies it on promotion and serializes it with chunk attachments. It persists after players build, place inventories or bring entities into a chunk. **It records origin, not proof of untouched state.** No reliable untouched detector or automatic deletion/restoration/regeneration operation is implemented.

Increasing bounds does not remove provenance or regenerate saved chunks. Marked partial chunks continue completing as void after expansion or disabling; full saved chunks load normally. Only unsaved chunks in the newly admitted area generate original terrain. Air palettes are never used to authorize discarding chunks, entities or inventories.

Expansion uses a separate explicit, reviewed offline restoration plan:

1. Stop the server and verify backups of the entire current world and the BlockMigrator archive, including region/entities/poi/MCC files. Work on a copy.
2. **Dry run first:** produce a read-only manifest of proposed expanded coordinates, current and archived paths/checksums, overlapping saved chunks, provenance versions and matching terrain/entity/POI/MCC records. Treat every current chunk as protected. Unknown provenance, conflicts or incomplete archive records stop the plan.
3. Review the manifest. Prefer restoring verified archived terrain to coordinates with no current saved records. Never replace an overlapping MCA file wholesale to restore a subset. Coordinate terrain, entity, POI and external MCC restoration and account for required migration mappings.
4. Refuse regeneration of saved marked void without independent reviewed evidence that no blocks, block entities/inventories, entities, POI or other saved state were modified. This release supplies no such proof. Preserve the chunks or use a reviewed offline archive restoration plan. Marker presence and an air palette are insufficient.
5. Validate the restored copy and inventories/entities against the dry-run plan, then apply only the approved offline changes. Change configured bounds and border separately and restart. Retain backups. Bounds changes trigger no destructive operations.

## Tests

`tools/Test-CityGeneration.ps1` requires a new test directory inside the source project and never deletes/reuses a world or invokes BlockMigrator. It uses a normal noise generator and real restart phases. It checks success assertions in logs because Minecraft crashes can return exit code zero.

```powershell
./tools/Test-CityGeneration.ps1 -TestDirectory run-city-new-test
./tools/Test-CityGeneration.ps1 -TestDirectory run-city-new-pack-test -PackModsDirectory 'C:/path/to/mods'
$env:GRADLE_USER_HOME = "$PWD/.gradle-user"
./gradlew.bat build -x createMinecraftArtifacts --no-daemon --no-configuration-cache --no-problems-report
```

The artifact exclusion uses this project's cached Minecraft artifacts; a fresh checkout should run ordinary `build` first. Tests cover -64/63 inside and -65/64 outside on both axes, disabled behavior, dimension selection, skipped terrain callbacks, cross-edge SimpleBlockFeature and actual StructureTemplate placement, block/entity API guards, valid biomes/lighting/status, NBT provenance, codec round trips, reloads, city content and chest inventories, building in void and safe bounds expansion. Development tests are excluded from the release jar. See `CITY-GENERATION-VALIDATION.md` for actual runs and limitations.
