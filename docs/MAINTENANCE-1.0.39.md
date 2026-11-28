# CrimeAdditions 1.0.39 maintenance

Verified locally on 20 October 2026 with Java 21, Minecraft 1.21.1 and NeoForge 21.1.262. The release artifact is `build/libs/crimeadditions-1.0.39.jar`. No live installation was changed.

## Behaviour and performance

- Structure tasks now respect `checkItem`. A disabled filter does not restrict validation; an enabled missing or mismatching filter rejects it on both client and server.
- Once a guide is locked, unfiltered right-click validation uses an empty hand. Held building items retain their normal interaction. An enabled validation filter uses its matching item. Task-button submission remains available.
- Structure previews reuse their block map while the template, world, base and rotation stay the same. Looking up preview states no longer evaluates a real-world fallback unnecessarily.
- Cave mining writes a 24-byte checksummed authorization before allowing each break. The record is still forced to disk, preserving authorization-before-mutation; full-map compression is removed from the per-break path.
- Cave snapshots compact periodically or at record limits and state transitions. Reset plans remain durable before block changes and replay idempotently. Snapshot epochs prevent stale records from being applied after compaction.
- Section totals/depletion and audit positions are cached. Per-section reset queues avoid copying/scanning the full pending plan each tick; unloaded-cell inspections have a shared bound.

Legacy two-file cave saves load and receive an epoch before their first new break authorization. Back up `crimeadditions-cave-baseline.nbt`, `crimeadditions-cave-journal.nbt` and the new `crimeadditions-cave-breaks.bin` together with the world. Corrupt/truncated records and failed writes keep protection closed. See [Cave mine setup](../CAVE_MINE.md) for persistence details.

Production datapack resources were compared against the previous artifact and are unchanged. No progression recipes, mold acquisition, counterfeit production or economy redemption were added.

## Local verification

| Suite | Passed | Failed | Skipped |
| --- | ---: | ---: | ---: |
| Baseline | 61 | 0 | 1 |
| AE2 | 61 | 0 | 1 |
| Quests | 26 | 0 | 2 |
| Party | 27 | 0 | 1 |
| Cave mine | 8 | 0 | 1 |
| NPC facing | 5 | 0 | 0 |
| Vending/trash and CPlots | 28 | 0 | 0 |
| Duplication integrations | 30 | 0 | 0 |
| **Total** | **246** | **0** | **6** |

Skips cover the native IE mold check in baseline/AE2, external original-pack migration in quest/party runs, party-specific progression in the portable quest run, and installed-pack ore inventory in the portable cave run. Required CI checks were validated against every report; none were missing or skipped.

The nine Python report/staging tests passed. The actual Windows client completed native quest UI/synchronization, ghost rendering and structure-click cancellation assertions. The fresh-process duplication restart matched all 15 native evidence stacks by exact counts/components. Build and packaging checks passed, including the documented default configuration-cache-enabled build command. Release inspection found no verification code or fixtures in the JAR.

Machine-readable evidence: [maintenance results](../validation/maintenance-1.0.39-results.json). Logs use `build/maintenance-*.log`; gameplay reports are in `build/ci-gametest/<suite>/test-results/`.

## CI and offline dependencies

Hosted CI now includes NPC-facing and Xvfb client jobs, and requires the new quest/cave regressions by name. Client smoke removes the old success marker before launch and requires a fresh marker after exit.

Vending/trash and duplication have an opt-in offline integration job, including duplication restart verification. Its dependency manifest pins 22 public JAR filenames/hashes; the staging helper verifies local files without lookups/downloads and rejects stale extra JARs. Configure the prepared runner and `CRIME_INTEGRATION_MODS` as described in [Building](BUILDING.md#offline-optional-integration-matrix). Those GitHub runner settings were not changed, and the workflows have not been dispatched from this local checkout.
