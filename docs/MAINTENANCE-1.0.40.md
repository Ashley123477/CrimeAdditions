# CrimeAdditions 1.0.40 maintenance

This release targets dedicated multiplayer servers. Singleplayer/LAN timer behaviour is outside the supported deployment scope and was not changed. Progression, production datapack resources, quest timing and economy values are unchanged.

## Server performance

- Industrial Growers share an immutable recipe list sorted by ID, rather than copying and sorting it independently every ten ticks. Recipe-manager snapshot replacement invalidates the cache automatically, including datapack reloads and same-count recipe replacements. Unused recipe managers can be garbage-collected.
- Empty plant slots skip recipe lookup. Idle checks retain their ten-tick interval but use a position-dependent phase, distributing neighbouring growers across ticks. Running batches retain their existing processing, payment and persistence behaviour.
- Trash barrel/dumpster repair queues at most one scan cursor for each pending chunk, sharing scans requested by overlapping chunk-load neighbourhoods. Each tick processes at most 64 queued repair requests, examines at most 64 sections and scans at most 8,192 block cells in populated sections. Remaining work resumes on later ticks.
- Repairs still defer world reads until after the server tick, check that chunks remain loaded, preserve obstructions and repair bins rooted in neighbouring chunks. Bin geometry offsets are cached as immutable lists. Normal placement still creates helper hitboxes immediately; deferred load repair can take several ticks under load.

These are bounded-work and allocation improvements. No claim is made about a measured percentage improvement in server tick time.

## Offline test safeguards

The existing `test-offline.bat` command now acquires a nonblocking OS lock before staging dependencies or opening test worlds. Another invocation fails without overwriting results. Locks release on normal exit, interruption or a crashed owner; the lock file remains safely reusable.

Every Gradle/server process has a configurable 20-minute timeout. Timeout and Ctrl+C handling terminate its process tree before releasing the lock. Old GameTest XML is removed before launch, alongside the existing fresh restart-evidence requirement. Missing reports and failed, skipped-required or timed-out checks cannot be reported as passes. See [local offline tests](LOCAL-OFFLINE-TESTS.md).

## Verification

New regressions cover shared ordering across 1,000 recipe lookups, deterministic selection, same-count replacement, datapack addition/removal, staggered starts of ten supplied growers, bounded trash repair with eventual completion, and runner locking/timeouts/interruption/stale results.

Verified locally on 21 October 2026 with Java 21, Minecraft 1.21.1 and NeoForge 21.1.262:

| Check | Passed | Failed | Skipped |
| --- | ---: | ---: | ---: |
| Baseline, including grower regressions | 64 | 0 | 1 |
| Vending/trash and CPlots | 29 | 0 | 0 |
| Duplication integrations | 30 | 0 | 0 |
| Python tooling regressions | 19 | 0 | 0 |

The baseline skip is the native Immersive Engineering mold integration, whose optional runtime is absent in that suite. Every new required check ran. Fresh-process restart verification preserved all 15 native evidence stacks by exact counts/components. The normal configuration-cache-enabled build and existing packaging checks passed. Archive inspection found no verification classes and confirmed all 304 production datapack files match the existing 1.0.38 release archive. No live server installation was changed.

The release artifact is `build/libs/crimeadditions-1.0.40.jar`. Verification results and archive checks are recorded in [the validation record](../validation/maintenance-1.0.40-results.json).
