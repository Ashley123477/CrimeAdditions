# Industrial Grower augments

The Industrial Grower has four dedicated augment slots. Each installed copy occupies one complete slot. Augment items stack to 64 in player inventories, while every machine augment slot has a limit of 1. The installed-copy limit counts separate occupied slots. Items have original circuit-cartridge icons and do not use Thermal code, names or assets. BlockMigrator was not modified.

## Registered items and default balance

All IDs below have the `crimeadditions:` namespace. Every augment item stacks to 64 outside machines and every machine augment slot holds one. The limits below count separate installed slots.

| Item ID | Installed limit | Category | Effects with n installed copies |
| --- | ---: | --- | --- |
| `growth_accelerator_augment` | 3 | THROUGHPUT | Speed `1 + 0.25n`; FE/op `1.35^n` |
| `monoculture_augment` | 1 | SPECIALIZATION | Retain input template even on consume-plant recipes; FE/op ×1.50; secondary chances ×0.50 |
| `nutrient_recycler_augment` | 3 | GENERAL | Recovery chance `min(0.50, 0.20 + 0.15(n−1))`; FE/op `1 + 0.10n` |
| `yield_optimizer_augment` | 3 | GENERAL | Secondary chance bonus `0.15n`; FE/op `1 + 0.20n` |
| `arboreal_augment` | 1 | SPECIALIZATION | Unlock recipes explicitly requiring this augment |
| `overflow_nullifier_augment` | 1 | GENERAL | Destroy only secondary products that cannot fit; primary products and returned inputs must fit |
| `water_recycler_augment` | 2 | EFFICIENCY | Water multiplier `1 − 0.25 − 0.15(n−1)`; FE/op `1 + 0.10n` |
| `efficiency_augment` | 2 | EFFICIENCY | FE/op `0.75^n`; speed `0.80^n` |

Three Accelerators give 1.75× speed and 2.460375× FE/op: +75% speed and +146.0375% energy. One and two give +35% and +82.25% FE/op. Two Efficiency Modules give 56.25% energy and 64% speed. Recycler recovery is 20%, 35%, 50%; water consumption is 75%, 60%.

Independent energy, speed, water and secondary-multiplier factors multiply. Secondary bonuses add. Final secondary chance is `clamp((baseChance + bonus) × secondaryMultiplier, 0, 1)`; a zero base chance stays disabled. The first recipe output is primary and its count/chance is never modified by Yield Optimizer. Later recipe outputs are secondary. The normal returned input is always a mandatory output, never a voidable secondary.

Effective duration is `max(1, ceil(baseDuration / speed))`; effective total energy is `max(1, ceil(baseEnergy × energyMultiplier))`; effective water is `max(1, ceil(baseWater × waterMultiplier))`. Floating-point values within eight ulps of an integer are normalized before rounding, avoiding accidental 1-FE overcharges. Integer energy saturates at Java's positive int limit for extreme administrator settings.

For a batch costing E FE over D ticks, processing tick p (starting at 0) consumes `floor(E(p+1)/D) − floor(Ep/D)`. The sum is exactly E; maximum draw is `ceil(E/D)`. A base wheat operation with three Accelerators costs 78,732 FE over 229 ticks, drawing at most 344 FE/t, versus 32,000 FE over 400 ticks at 80 FE/t.

Balance values live in the NeoForge server configuration `config/crime/crimeadditions-server.toml`, under `augments`. A world can override it with `serverconfig/crime/crimeadditions-server.toml`. NeoForge synchronizes server configuration; the menu separately synchronizes effective statistics. Copy limits, categories, machine applicability, conflict groups and modifier functions are explicit immutable definitions in the reusable augment API.

## Rules, persistence and automation

Accelerator and Efficiency share `crimeadditions:drive_tuning` and conflict symmetrically. Copies of the same augment are allowed up to its limit. Monoculture and Arboreal can coexist. Specialization status does not itself imply exclusion; future specializations can declare conflict groups.

Installation, removal and save loading recompute effective modifiers immediately. Each operation snapshots its duration, total energy, recovery chance, overflow policy and rolled primary/secondary outputs when it reserves ingredients. An active operation keeps those settings when augments change; the next operation uses the new settings. Reload, redstone pauses, power starvation and blocked outputs never reroll outputs or reserve ingredients twice.

Every operation requires the full recipe Phyto-Gro amount at its start. It is reserved in saved batch state. Recovery rolls once, only after a successful output commit, refunding the entire reserved quantity on success. Refunds go into the nutrient slot; if the player filled that slot meanwhile, excess is dropped once beside the machine. Breaking the block returns reserved Phyto-Gro and any normally reserved returned input, along with the machine inventory and augments. Water and already spent energy are not refunded.

Monoculture never reserves, consumes, or returns the original template. Recipe-defined secondary seeds remain legitimate harvest products and are subject to Monoculture's chance reduction. Players can explicitly remove and replace the input. Existing crop/harvest automation cannot extract input templates.

Normal directional and unsided item routing excludes augments and rejects augment items in crop/nutrient/substrate slots. Opt-in maintenance integrations use the separate `AugmentCapabilities.ITEMS` block capability, ID `crimeadditions:machine_augments`, with four slots and no direction context. It supports validated insertion, extraction and simulation; reads return defensive copies. Ordinary hoppers and standard harvest pipes do not manage augments. GUI shift-click routes augments to the dedicated inventory and removes them into the player inventory with normal transfer semantics.

Augments and in-flight operation settings are part of full block-entity NBT, so movement systems preserving block-entity data preserve them. The grower itself supports ordinary breaking and dropping contents, rather than a wrench pickup that retains the entire machine in an item. No additional movement integration or BlockMigrator change was introduced. Legacy stacked installations are normalized into legal single-item slots. Original legal slot placements are preserved first, then surplus copies fill free compatible slots up to maxInstalled. Excess/conflicting/inapplicable items remain in a persisted return queue, logged as a warning and dropped once on the next server tick or when the block breaks. Reload before delivery preserves the queue; this does not change in-flight job costs or rolls.

## Arboreal recipes

`GrowingRecipe` gains optional `required_augment`, encoded as an item ID and synchronized with the recipe. Missing requirements preserve existing recipe behavior. Required augment checks are generic and server-side. JEI and EMI input tooltips display translated required augment names without changing base output probabilities.

Eight explicit recipes cover oak, spruce, birch, jungle, acacia, dark oak, cherry and mangrove. No arbitrary sapling-tag entries are admitted. Each costs 2,000 mB water, four Phyto-Gro and 160,000 FE over 800 base ticks, yields 6–10 matching logs and has a 10% secondary sapling/propagule chance. The normal original input is returned unless Monoculture retains it.

## Crafting recipes

Recipes are shaped 3×3 recipes yielding one augment. They require Create, Mekanism, Immersive Engineering and AE2 to be loaded; the optional-mod conditions prevent unresolved recipes in a standalone installation.

Common pattern:

```text
S P S
A X B
S P S
```

`S = create:sturdy_sheet`, `P = create:precision_mechanism`, `A = ae2:engineering_processor`, `B = immersiveengineering:component_electronic_adv`. Specialty centers:

| Augment | X | Variation |
| --- | --- | --- |
| Growth Accelerator | `mekanism:energy_tablet` | Common pattern |
| Monoculture | `crimeadditions:phytogro` | Both P positions also use Phyto-Gro (three total) |
| Nutrient Recycler | `crimeadditions:phytogro` | Both P positions use `crimeadditions:apatite`; top-left and bottom-right S positions use `crimeadditions:apatite_dust` |
| Yield Optimizer | `mekanism:alloy_atomic` | Common pattern |
| Arboreal | `create:mechanical_saw` | Common pattern |
| Overflow Nullifier | `ae2:annihilation_core` | Common pattern |
| Water Recycler | `create:fluid_pipe` | Common pattern |
| Efficiency | `mekanism:ultimate_control_circuit` | Common pattern |

Ingredient IDs were checked against installed 1.21.1 jars: Create 6.0.10, Mekanism 10.7.19.85, IE 12.4.2-194 and AE2 19.2.18. `docs/compatibility/augment-ingredients.json` records jar paths, SHA-256 hashes and item model evidence. Integration GameTests also load those mods and assert that every ingredient resolves and every augment recipe is registered.

## GUI and verification

The main GUI is 176x196. Including the two collapsed right tabs, its visible extent is 200x196. Opening Augments extends the visible width to 272 pixels, with a flush 96x124 right-side panel containing four single-item slots in a 2x2 grid, Installed count, and a proper Statistics hover button. Augments and side configuration are mutually exclusive panels; side configuration remains available below the expanded augment panel. The main screen has matching 12x54 FE/water gauges, an aligned 18px slot grid, a processing arrow, one Status strip and a redstone button. The player inventory and hotbar return to the original compact coordinates.

Closed augment slots are inactive in the client menu; vanilla ContainerScreen neither renders them nor includes them in hit testing. Open/close is purely local presentation state and never moves or recreates inventory stacks. The GUI is repositioned at narrow screen widths and JEI/EMI exclusion bounds follow the visible right panel. Default state is collapsed.

Empty augment slots display exactly the translated `Augment Slot`. Normal item hover shows the item name and Hold [Shift] for details; Shift shows Description, Results, Machine and a Ctrl hint; Ctrl shows named incompatible items and Max Installed (separate machine slots). No category or registry IDs appear in normal augment tooltips. Arboreal details explain trees and saplings. The client modifier-key event listener is isolated from dedicated-server code.

Regression tests cover insertion/removal and simulation, invalid item and invalid-save rejection, applicability, aggregate limits, symmetric conflicts, compatible specializations, persistence/full-BE movement copies, all formulas and chance caps, exact accelerated energy charging, retained wheat seeds and carrots, no original-template duplication, explicit crop replacement, nutrient requirement/reservation and no rerolls/refund duplication, recipe gating/costs, primary/secondary overflow, mandatory returned inputs, safe maintenance automation and GUI shift-click transfers. All existing content and grower tests are included. All 37 tests passed in both baseline and installed-mod runs; the release jar build, GUI visual smoke and existing EMI integration smoke also passed.

Validation logs: `build/augment-panel-gametest.log` (baseline), `build/augment-panel-compat.log` (installed technology mods and jar build), `build/augment-panel-client.log` (GUI visual smoke and GUI interaction/tooltip regression checks). The build uses existing cached NeoForge artifacts (`-x createMinecraftArtifacts`), because another Java process holds the artifact jar open. The GUI check temporarily disables the development profile's early loading window to avoid a NeoForge bootstrap filesystem error and restores the original config afterward.

Release artifact: `build/libs/crimeadditions-1.0.1.jar`. Development/GameTest classes and optional technology-mod jars are not bundled in this release artifact.


## Corrected GUI coordinates

All coordinates are relative to the main GUI top-left, before window scaling.

| Element | Coordinates / dimensions |
| --- | --- |
| Main GUI | 176x196 |
| Collapsed visible extent | 200x196, including right tabs |
| Expanded Augments visible extent | 272x196 |
| FE / Water | (8,18) / (26,18), both 12x54 |
| Crop / Phyto-Gro / substrate | (62,28) / (62,46) / (80,46) |
| Output slots | (116,28), (134,28), (116,46), (134,46) |
| Progress arrow | (88,29), 18 pixels wide |
| Status strip / Redstone | (8,80), 160x16 / (146,80), 20x16 |
| Inventory title | (8,102) |
| Player inventory | First slot (8,114), 18px columns and rows |
| Hotbar | First slot (8,172), identical 18px columns |
| Augments tab | (176,20), collapsed 24x24 |
| Expanded Augments panel | (176,20), 96x124 |
| Augment slots | (207,52), (225,52), (207,70), (225,70) |
| Statistics button | (184,112), 80x24, hover for effective statistics |
| Sides tab | (176,48) when augments closed; (176,148) when open |
| Expanded Sides panel | (176,48), 100x148; mutually exclusive with Augments |

Shift-clicking 64 Accelerators installs one in each of three separate slots, rejects a fourth, and leaves 61 in the player inventory. GUI cursor placement and maintenance automation obey the same limit and conflict/applicability rules. Extraction preserves item counts. The client smoke uses vanilla's actual slot finder to verify closed/open hitboxes, panel toggling, resize coordinates, item preservation and translated normal/Shift/Ctrl tooltips. Screenshots are saved under `docs/validation/augment-panel/`.
