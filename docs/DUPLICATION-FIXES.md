# Duplication compatibility fixes â€” 1.0.30

CrimeAdditions applies optional compatibility mixins when the affected mods are installed. No third-party JAR is modified or embedded. Each injection is required when its target is present, so an incompatible method change cannot silently disable a safeguard. Startup logs list the selected patches under `CrimeAdditions/DuplicationFixes`.

## Behavior

- **IE Engineer's Workbench:** ordinary inventory transfers leave their remainder in the source slot without spawning it. Blueprint overflow is copied and dropped before the paid output slot refreshes; ingredients are consumed once.
- **IE Assembler:** compact crafting remainders are mapped back to the original nine-slot grid before IE applies its fluid-source mask. Piped fluid produces no invented container. A real filled bucket still returns one empty bucket. Normal shaped, shapeless and IE fluid-aware torch recipes are covered.
- **Supplementaries / Sophisticated:** stack upgrades cannot increase the quiver or lunch basket stack limit. Existing oversized stacks of either cannot insert/extract arrows through container-item right-clicks, use the offhand insertion route, or mutate active-quiver contents. Ordinary single quivers and other stack-upgraded items retain their behavior. Saved oversized stacks are not automatically deleted, split, or retroactively deduplicated.
- **Mekanism / AE2:** empty cardboard boxes cannot pick up any `ae2` block. This restriction happens before snapshots, item consumption, block removal, or crafting-network callbacks. Ordinary non-AE2 pickup, sneaking, and placing already-filled boxes retain their original paths. This is containment of the unsafe moving interaction, not a rewrite of AE2's crafting lifecycle. Previously filled boxes are not rewritten.
- **Chipped selection:** the current server inventory item and components must still match the selected ingredient. Results are recalculated from that ingredient before conversion. Stale selections and forged outputs cannot transmute unrelated items.
- **Chipped destruction:** paired workstation halves are removed together on actual removal, with one loot evaluation. Vanilla player-break effects remain; the old player-only pair removal is replaced to avoid recursive removal and lost drops. Pistons cannot split workstations. Replacement without drops still produces no item.

## Additional fixes in 1.0.31

- **Create repackagers (D02):** preflight whole crafting batches, including repeated ingredients and their components, before subtracting any inputs. Incomplete orders remain ordinary packages containing only their supplied items. Zero-count recipe packages are never queued, and old unfunded queue entries are discarded before output ticks. Complete recipes keep their crafting layout and context.
- **IE charging stations (D05):** manual insertion takes one capacitor; the rest remains in hand. An occupied station refuses a stacked swap. Existing oversized stacks remain recoverable but do not charge. This closes energy multiplication; it does not remove capacitor items.
- **Mekanism Covers (D08):** every actual cover drop also clears its attachment and updates its state. Waterlogging followed by breaking a cable returns one cover.
- **Storage Drawers (D09):** normal and detached drawer upgrade recipes return one drawer per craft, preserving its components rather than copying the input slot's count.
- **Create Addition accumulators (D10):** match Create's existing fluid-tank behavior by suppressing automatic layer filling while any symmetry wand is in the hotbar. Individual placement and paid symmetry placement remain available. Layer filling still works without a wand in the hotbar.
- **Create crafting blueprints (D11):** empty inventory slots cannot fund filtered ingredients or refunds. Empty blacklists still select real items; normal crafting remains functional.
- **Supplementaries pulleys (D14):** an extending movement plan requires wound rope/chain at every moving pulley before any column moves. Retraction into an empty pulley and funded extension remain functional.
- **Create schematic components (D54):** sanitize component maps recursively at the server-side schematic processor boundary, including nested item stacks and the items held by schematic entities (item frames, armour stands). Keep Create's cosmetic component policy and clipboard/filter configuration; reject food conversion, container contents, attributes, custom stack-size and other unapproved item components. Existing native clipboard text checks still run. Legitimate clipboard text remains printable and survives block drops.
- **Slice & Dice cooking conversion (D55):** add one serving-container ingredient for every output portion. A valid two-serving recipe now consumes two bowls. The isolated installed-mod recipe set has 28 cooking recipes and no multi-serving case; the regression uses a controlled native datapack recipe to exercise the confirmed converter defect.

## Remaining audit entries

| Entry | Finding on the installed versions |
|---|---|
| D12 toolbox disassembly | Native mounted-storage extraction and unmount conserve contents. Installed Create clears destination slots before copying. No additional patch. |
| D13 placards, filters and FramedBlocks camouflage | Native placard requirements demand exact displayed components; installed FramedBlocks registers camouflage material requirements. Regression checks cover both. The separate unsafe component boundary is fixed under D54. |
| D15 AE2 cell persistence | Immediate native drive extraction with fluid-before-item cells and two item types survives cell serialization. This is a boundary regression, not the complete redstone level-emitter timing rig; that timing report remains unconfirmed here. |
| D16 repeatable auto-claim quest rewards | Conditional quest design. No repeatable/auto_claim keys were found in the inspected live quest definitions. A two-player payout reproduction was not performed; no speculative patch. |
| D17 Etched discs | Repeated survival disc transfers through the native album menu conserve the disc. The historical stack report remains unconfirmed. |
| D18 FramedBlocks wrench remainder | Installed recipe returns `copyWithCount(1)`. A stacked-tool remainder fixture passes. The original report's Modern Industrialization wrench is absent. |

## Tested dependency baseline

Minecraft 1.21.1, NeoForge 21.1.262, Java 21. IE 12.4.2-194; Chipped 4.0.2; Sophisticated Core 1.5.12.2400 and Storage 1.6.6.2181; Supplementaries 4.0.1; Mekanism 10.7.19.85; AE2 19.2.18. Resourceful Lib 3.0.12, Athena 4.0.6, Moonlight 3.7.2 and GuideME 21.1.19 supply the optional test dependencies. Additional integrations use Create 6.0.10 (embedded Ponder/Flywheel/Registrate), Create Addition 1.6.0, Storage Drawers 13.11.4, Mekanism Covers, FramedBlocks 10.6.3, Etched 5.1.0, Slice & Dice 4.3.4, Farmer's Delight and KotlinForForge. Exact filenames and SHA-256 values are recorded in the verification report. Re-run the integration suite when updating these mods.

## Reproducible integration checks

As of 1.0.39, `config/integration-tests.json` pins the exact optional dependency filenames and SHA-256 hashes. `tools/prepare_integration_mods.py` stages locally supplied matching files without downloads. An opt-in offline CI job runs this suite and its fresh-process persistence check; setup and commands are in [Building](BUILDING.md#offline-optional-integration-matrix). With `-PciChecks`, both commands use `build/ci-gametest/dupes` instead of `run-dupe-checks`.

Provide an isolated directory containing only these optional mod JARs and dependencies: IE, Chipped, Resourceful Lib, Athena, Sophisticated Core/Storage, Supplementaries, Moonlight, AE2, GuideME, Create, Create Addition, Storage Drawers, Mekanism Covers, FramedBlocks, Etched, Slice & Dice, Farmer's Delight and KotlinForForge. The build extracts Create's embedded libraries into a compile-only build directory automatically. Mekanism and CrimeAdditions' mandatory dependencies use the existing pinned development dependencies. The directory is an explicit read-only input; no installed pack is discovered implicitly.

```powershell
./gradlew.bat runGameTestServer -PdupeChecks '-PdupeModsDir=C:/path/to/dependencies'
```

This runs the native mod APIs, not copies of their algorithms. Coverage includes partial/full/ordinary transfers; paid blueprint overflow; verified native hopper collection of real overflow entities; 36 shaped/shapeless bucket position/source cases and second crafts after native state serialization; four native IE creosote torch cases; single and legacy stacked quivers with ordinary/tipped arrows; AE2 CPU block variants and a native pending-job state; stale Chipped selection, ordinary breaking, both halves, replacement, piston reaction and native TNT explosion paths.

The pending AE2 job fixture is seeded through native CPU serialization with reserved diamonds/sticks. It verifies denial before mutation and ordinary cancellation, rather than constructing a complete survival logistics network.

For a negative control, add `-PdupeControl`. It removes the new mixin registration from generated development metadata only and uses `run-dupe-control`. The same safety assertions are expected to fail against the original behavior. This flag is only accepted with `-PdupeChecks`; do not publish a control build.

After the patched suite succeeds, retain `run-dupe-checks/world`, then run:

```powershell
./gradlew.bat runServer -PdupeChecks -PdupeReload '-PdupeModsDir=C:/path/to/dependencies'
```

The restart task prepares a localhost-only server on port 25628 with a test EULA file and exits after verification. The fresh process compares actual native workbench remainders, blueprint output, filled quivers, repackager outputs, charged capacitors, a refunded diamond, a printed clipboard and a retracted chain in a saved evidence chest against its exact pre-shutdown counts/components. Results are written under `run-dupe-checks/test-results`. Test sources and evidence fixtures are excluded from release packaging. Baseline content/quest checks remain separate from these optional integrations.

These patches close the tested interactions. They do not detect every unknown duplication exploit or remove previously duplicated items. Unconfirmed timing and conditional quest reports remain explicitly open above. Live deployment remains a separate operation.
