# Cave mine setup

CrimeAdditions 1.0.28 adds a recorded-position cave mine with four independent 70% reset sections. It keeps the existing CPlots protector at `-253 86 -111`; you do not need four protector blocks. CPlots can keep Block Breaking on ALLOW: this system applies an additional restriction and never overrides a CPlots denial.

## First activation

1. Install the new CrimeAdditions jar, replacing the previous version, on the server and clients. Restart the server.
2. Run `/cavemine capture` as an operator. This reads the **current live world**, validates the CPlots protector and its bounds, and records every position. It does not replace any ore yet. The cave is locked against mining and building during capture.
3. Check `/cavemine status` until it says `prepared`. The baseline should contain **221,184 blocks**. The audited reference had **851 mining positions**: 805 gold markers, 14 raritanium and 32 red oil sand. If you changed the live cave afterward, its actual count may differ; inspect the reported count before enabling.
4. Run `/cavemine enable`. This saves and applies the first shuffled ore distribution gradually. Each section opens for mining when its initial reset finishes. Unloaded sections wait until their chunks are loaded; regeneration never force-loads them.
5. Use `/cavemine distribution` to inspect the assigned block counts, including depleted positions and fixed oil sand.

The default inclusive bounds are X **-309 to -214**, Y **65 to 112**, Z **-111 to -64**. Sections split at X **-261** and Z **-87**:

| Section | X | Z |
| --- | --- | --- |
| 1 | -309 to -262 | -111 to -88 |
| 2 | -309 to -262 | -87 to -64 |
| 3 | -261 to -214 | -111 to -88 |
| 4 | -261 to -214 | -87 to -64 |

## Mining and regeneration

Only recorded ore positions can be broken, and their current block must match the assigned type. The configurable block allowlist alone does not make arbitrary new blocks mineable. Stone, paths, supports, plants, water, the protector and other decoration stay protected. Placement is blocked outside explicit maintenance. Normal block-state updates, such as redstone ore lighting up, still work.

A section resets once at least 70% of **its recorded mining blocks**, including fixed oil sand, have been mined. Counting occurs after the block actually disappears; canceled attempts do not count. Mining is temporarily blocked in that section while it resets. All four sections share a default budget of **32 ore updates per server tick**, rather than replacing the entire region.

The shuffled slots are divided into connected veins using six face neighbors. Entire veins within a section receive a common ore type. A vein crossing a section boundary can have different common types on either side. Diamond, emerald and certus quartz can only go into complete, single-section veins of **four blocks or fewer**. Large veins cannot receive them, even if a section boundary splits them into smaller pieces. Red oil sand keeps its recorded location and block type, regenerates normally, and cannot fall away when nearby ore is mined.

| Ore, all deepslate | Weight |
| --- | ---: |
| Coal | 14% |
| Iron | 13% |
| Gold | 5% |
| Copper | 15% |
| Redstone | 8% |
| Tin | 8% |
| Zinc | 7% |
| Lapis | 4% |
| Nickel | 4% |
| Silver | 4% |
| Lead | 4% |
| Apatite | 4% |
| Niter | 3% |
| Sulfur | 3% |
| Raritanium | 2% |
| Diamond | 1% |
| Emerald | 0.5% |
| Certus quartz | 0.5% |

These are block-weight targets for shuffled slots. Keeping whole veins and applying the rare-ore limits means an individual cycle will not match every percentage exactly. Each reset makes a fresh plan and saves that plan before modifying blocks.

## Admin commands

All commands require operator permission level 2.

| Command | Action |
| --- | --- |
| `/cavemine status` | Capture progress, error, section depletion, cycles and reset status. |
| `/cavemine distribution` | Counts of currently assigned block types. |
| `/cavemine reset all` | Queue a fresh shuffle and regeneration for all sections. |
| `/cavemine reset 1` | Reset only section 1; accepts 1 through 4. |
| `/cavemine maintenance on` | Pause mining, stop any partial reset, and permit creative operators to edit the cave. |
| `/cavemine add x y z` | In maintenance, record a new configured ore position. |
| `/cavemine exclude x y z` | In maintenance, remove a position from regeneration and mining. |
| `/cavemine maintenance off` | Validate the recorded blocks and resume mining. |
| `/cavemine reload` | Revalidate and reload the configured ore pool and protection bounds. |

To add ore: enter maintenance, place the configured ore blocks, record each with `add`, then leave maintenance. Run `reset all` afterward if you want the new slots included in a fresh shuffle immediately. To change an existing slot's fixed/shuffled classification or expected block, exclude it, place the desired configured block, and add it again. The original baseline is retained even after edits. Changes through WorldEdit or direct world editing also require maintenance.

## Configuration and persistence

The server creates `config/crime/crimeadditions-cavemine-server.toml`. It contains the region, protector location, reset threshold, shared update budget, capture budget, `oreWeights`, `breakableBlocks`, `fixedRegeneratingBlocks` and `smallVeinBlocks`. After editing the loaded config, use `reload`. Removing an assigned ore from the allowlist locks those slots; change them deliberately in maintenance. A missing mod/block ID or invalid weight stops operation rather than substituting another block silently.

Three world-owned files are stored in `world/data`:

- `crimeadditions-cave-baseline.nbt`: the original palette and state of **every position, including air**, plus block entity NBT. The initial capture is never replaced by a reset.
- `crimeadditions-cave-journal.nbt`: recorded mining cells, fixed flags, assigned states, pending breaks, depletion, cycles and remaining reset plans. Additions and exclusions live here.
- `crimeadditions-cave-breaks.bin` (1.0.39+): 24-byte checksummed break authorizations tied to the snapshot's UUID epoch. Each record is flushed before permitting its block change.

The NBT files use compression and atomic replacement. Their capture identity is checked with a SHA-256 baseline hash. Back up all three **together with the world**. Each break appends a small durable authorization instead of recompressing the full journal. The controller compacts after 200 active dirty ticks (about ten seconds at 20 TPS), at 1,024 break records, when a reset completes, and at explicit checkpoints. A fresh reset plan is always committed before changing any of its blocks. In-progress resets replay their saved plan idempotently; progress does not require a full snapshot on every batch. Atomic epoch changes prevent old break records from replaying after a newer checkpoint. Legacy two-file saves load normally and gain the sidecar on their first break.

Section depletion counts and audit positions are cached until the recorded topology changes. Regeneration uses per-section queues, a shared mutation budget and a bounded inspection budget for unloaded chunks. An ordinary restart resumes capture or reset progress. If an unclean shutdown rolls the Minecraft chunk files back further than the journal, an integrity mismatch may pause mining for inspection instead of guessing or overwriting blocks. Partial records, checksum failures and journal I/O errors keep mining locked.

Regeneration touches only recorded mining cells. The full baseline is retained as recovery evidence; there is deliberately no automatic cuboid rollback that could overwrite later cave edits. Unexpected changes at a mining slot pause operation. Inspect `/cavemine status`, enter maintenance, repair the block or explicitly exclude/re-add it, then resume. A missing/corrupt journal or a failed journal write keeps mining locked. Restore paired data from a world backup and restart to recover an unreadable journal; it is not silently discarded.

Protection covers player break/place events, explosions, pistons, falling fixed blocks, and normal server block-change/destruction methods (including many machine and environmental changes). A mod that directly mutates chunk storage can bypass those normal methods; the rolling ore-position audit catches mismatches and pauses mining. This implementation has been tested locally with the installed ore mods; the live server has not been modified or activated by the build.

## Verification

Run the cave integration checks with the installed mod registries:

```powershell
./gradlew.bat runGameTestServer -PcaveMineChecks -PcavePackChecks '-PpackModsDir=C:/path/to/mods' --console=plain
```

Tests cover configuration IDs, rare-vein limits across section boundaries, shuffle variation, full baseline/block-entity persistence, canceled and incomplete breaks, the depletion threshold, the shared mutation budget, restart and partial-reset recovery, fixed-block gravity, direct block-change protection, manual additions/exclusions, and corrupt-data locking.

Portable CI also checks fixed-size break writes, absence of full snapshot rewrites during normal mining, pre-compaction restart recovery, epoch rollover, periodic compaction, stale records, truncated/corrupt records and failed writes. Run it without pack dependencies using `./gradlew.bat runGameTestServer -PciChecks -PcaveMineChecks -PwithoutMekanism -PwithoutJei`.
