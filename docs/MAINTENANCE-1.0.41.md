# CrimeAdditions 1.0.41: trash-bin chunk-loading fix

Trash barrel and dumpster helper hitboxes now derive their outline, collision and lighting shapes from their own saved block state. They no longer look up the parent bin or request another chunk during a shape query.

The supplied 21 October thread dump shows a C2ME/ScalableLux lighting worker waiting in `TrashPartBlock.getShape` -> `Level.getBlockState` -> `ServerChunkCache.getChunk`. A preceding `hasChunkAt` check did not make that read safe during asynchronous lighting. Removing world access from geometry queries eliminates this blocking path.

A `bin_shape` property records the barrel geometry or one of four dumpster orientations alongside the existing helper offsets. The server's existing bounded chunk-repair pass upgrades saved helpers and synchronizes them to clients. Until repair reaches an old dumpster helper it uses the default barrel geometry; repair preserves bin inventories, obstructions and helpers belonging to another bin. Native interaction and break permission checks continue to run at the parent bin.

Install **1.0.41 on the server and every client**, then restart them. Existing saves need no manual conversion. This release also retains the [1.0.40 maintenance changes](MAINTENANCE-1.0.40.md).

## Verification

Two new required GameTests exercise every barrel/dumpster orientation and occupied helper cell. They reject every world-access attempt during outline, collision, occlusion and lighting queries, exercise background-thread geometry/lighting calls, and verify saved helper upgrades, geometry persistence and inventory preservation. The existing suite continues to cover native bin opening, clipping, obstructions and parent protection.

Verified locally on 21 October 2026 with Java 21, Minecraft 1.21.1 and NeoForge 21.1.262:

| Gameplay suite | Passed | Failed | Skipped |
| --- | ---: | ---: | ---: |
| baseline | 64 | 0 | 1 |
| ae2 | 64 | 0 | 1 |
| quests | 26 | 0 | 2 |
| party | 27 | 0 | 1 |
| cavemine | 8 | 0 | 1 |
| npc | 5 | 0 | 0 |
| vending | 31 | 0 | 0 |
| dupes | 30 | 0 | 0 |
| trash-c2me-scalablelux | 31 | 0 | 0 |

Python tooling: **19 passed, zero failed**. Across these runs: **305 passed, zero failed, six optional skips**. Baseline/AE2 skip the absent native Immersive Engineering mold runtime. The quest runs skip optional original-pack migration; the isolated quest suite also skips the absent CalemiCrime party runtime. Cave mine skips its installed-pack ore inventory check without Create. Every required regression executed.

The extra lighting integration loaded C2ME 0.4.0-alpha.0.123 and ScalableLux 0.3.0-alpha.0.8, matching the supplied dump. It used an isolated test world; the affected live server world was not opened. Fresh-process duplication restart verification preserved all 15 evidence stacks by exact counts/components. The existing client smoke test passed startup, quest synchronization, rendering and interaction checks.

The configuration-cache-enabled build and packaging checks passed. The published archive matches `build/libs/crimeadditions-1.0.41.jar` byte for byte, contains the tested helper classes and excludes verification classes. Release cleanup now retains the current local build archive while removing older versions. Detailed results, logs and the SHA-256 are recorded in [the validation record](../validation/trash-chunk-loading-1.0.41-results.json).
