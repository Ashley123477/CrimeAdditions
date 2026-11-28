# Industrial Grower — CrimeAdditions 1.21.1

## Registry additions and resources

All content is owned by `crimeadditions`.

| Registry | IDs |
|---|---|
| Blocks and corresponding items | `apatite_ore`, `deepslate_apatite_ore`, `industrial_grower` |
| Items | `apatite`, `apatite_dust`, `phytogro` |
| Block entity / menu | `industrial_grower` |
| Recipe type and serializer | `industrial_growing` |

Apatite ore and apatite registration were already present in the working project and were extended, not duplicated. No world generation, Thermal/TConstruct dependencies, registry aliases or BlockMigrator changes were introduced. Earlier sulfur, niter, sewage and uniform behavior is retained.

Apatite ores require a stone-tier pickaxe or better. Normal hardness is 3, deepslate 4.5. Drops are 4–9 apatite, multiplied by vanilla Fortune `ore_drops`; Silk Touch returns the exact ore variant. The ore grants 1–3 XP through NeoForge's standard `DropExperienceBlock` handling, with Silk Touch suppressing XP. Ore tags include `c:ores/apatite`, ore-ground categories and `c:gems/apatite` for the mineral.

One apatite becomes one apatite dust through optional Mekanism crushing or optional Create Crushing Wheels (150 ticks). No crafting-table or milling conversion is provided. Dust uses `c:dusts/apatite`. The installed MMP jar has no competing apatite crushing recipe, so this Mekanism route stays enabled when MMP is installed.

**Phyto-Gro:** two items in `c:dusts/apatite` + one item in `c:sands` + one vanilla charcoal → **8 Phyto-Gro**. The machine consumes it as a real resource; no separate fertilizer-on-crops mechanic is added.

## Machine behavior and GUI

The server-authoritative `GrowerBlockEntity` owns seven inventory slots, a 16,000 mB water-only tank, and a 1,000,000 FE buffer. FE input is capped at 16,000 FE per receive call, with no energy extraction. **There is no redstone-dust charging.** An FE-producing mod/device is needed to power it; the core itself has no mandatory mod dependency.

Slots: **0 plant/seed**, **1 Phyto-Gro**, **2 optional retained substrate**, **3–6 output**. The GUI puts FE/water bars at the left, inputs centrally, four output slots to the right, with a processing arrow and compact redstone and side-configuration tabs on the right. The neutral grey panel uses recessed, lightly tinted slots and subtle bevels. Slot borders use blue for plant input, purple for the extra Phyto-Gro/substrate slots and orange for outputs. Tooltips show exact FE/water amounts and side modes. Ordinary water buckets can manually fill a bucket's worth when space permits and play the vanilla bucket-empty sound once on success. Other fluid containers use the standard fluid capability via automation; there is no extra container slot.

A valid batch checks ingredients, first-tick FE and worst-case output capacity, then reserves its water and Phyto-Gro once at the start. Its FE cost is spread over the processing ticks using cumulative integer division, so the total matches the recipe exactly. Insufficient FE pauses the job without charging or advancing. Plant consumption is recipe-controlled. By default, one plant is reserved per batch and returned to output with the harvest. A future retention augment can opt into keeping it in input through `GrowerPlantRetentionEvent`. Substrates are retained. Output chances/counts are rolled once and saved alongside the paid batch. Removing ingredients after payment does not cancel an already-paid job; missing ingredients prevent the next job.

Progress pauses under redstone control or if the pending harvest cannot fit. Output merging simulates all results together, including stack components, before committing. Full slots cannot discard a harvest or force another chance roll. Chunk unload/reload and server saves preserve the paid job independently of later recipe edits. A datapack reload changes subsequent jobs, not a paid in-flight job.

Breaking the block drops its seven inventory slots. Stored water/FE and unfinished paid work are lost; pending harvests are not dropped early, avoiding instant completion by breaking. No wrench/silk-touch inventory-carrying variant is implemented. Use of normal Minecraft chunk saving does not promise rollback-proof transactions across separate chunks after a server crash.

Redstone modes: **ignored**, **requires signal**, **stops on signal**. Processing state changes the `lit` property; the active front is brighter and the block emits light level 7. Rendering combines the baked block model with a block-entity renderer for square port markings. Side changes synchronize to clients immediately and on chunk load.

## Reusable side configuration

The internal API lives in `com.ashley.crimeadditions.machine.api`:

- `MachineFace`: stable relative front/back/left/right/top/bottom identifiers.
- `SideMode`: disabled, input, output, input/output with shared colors/labels.
- `SideConfiguration`: defaults, serialization, routing and cycling.

This is a reusable package inside CrimeAdditions, not a separate mod dependency. Future machines can use it without depending on grower recipes.

The **front is permanently disabled for item and water automation** and its face preview cannot be changed. The compact GUI has a separate collapsible side tab. Its unfolded cube layout uses the actual block textures rather than letter buttons. The collapsible tab is on the right. Left-click a face to cycle Disabled → Input → Extra → Output → Input/output → Disabled; right-click cycles in reverse. Shift-click disables it immediately. Both paths preserve the front lock on the server. Blue square rims mark seed inputs, purple rims with a cross mark extra inputs, orange corner squares mark outputs, and combined faces use blue rims with orange corners. These markings appear both in the preview and on the placed block. The water gauge tiles Minecraft's animated, tinted water sprite. Directions are relative to a player looking at the front: left is clockwise from the outward front direction, and right is counterclockwise. Defaults: bottom output; back extra; left/right/top input; front disabled.

Input faces expose the plant/seed slot and accept water. Extra faces expose Phyto-Gro and retained substrate slots and also accept water. FE input is available on all six faces, including the front, output and disabled faces, independently of routing. Output faces expose extraction from the four product slots; they do not accept water. Combined faces provide both behaviors. Fluid output and FE output are not supported. Unsided capability queries expose combined behavior for systems that deliberately request internal access. These are pull-based output capabilities: hoppers/pipes extract products; the machine does not actively push into adjacent inventories.

Settings persist under named relative faces. The server validates menu interactions and locks the front independently of GUI state. A change invalidates NeoForge capability caches at the block position so compliant pipes/cables refresh their connections, and immediately sends the side update to tracking clients even while idle. Standard NeoForge item/fluid/energy capabilities are used, including Mekanism-compatible interfaces; individual transport-mod behavior remains for manual pack testing.

## Data-driven recipe format

Place files under `data/<namespace>/recipe/<path>.json` in a datapack, or emit equivalent custom JSON from compatible KubeJS recipe hooks:

```json
{
  "type": "crimeadditions:industrial_growing",
  "plant": { "item": "minecraft:wheat_seeds" },
  "consume_plant": false,
  "water": 500,
  "phytogro": 1,
  "energy": 32000,
  "duration": 400,
  "outputs": [
    { "item": { "id": "minecraft:wheat" }, "min": 2, "max": 4, "chance": 1.0 },
    { "item": { "id": "minecraft:wheat_seeds" }, "min": 1, "max": 1, "chance": 0.25 }
  ]
}
```

`plant` accepts standard ingredients, including tags/alternatives. Optional `substrate` also accepts an ingredient. Both inputs require one matching item. `consume_plant: true` destroys the plant; `false` returns it to output by default, with an opt-in retention event for future augments. Each output is an ItemStack object, permitting supported item components, plus inclusive min/max and chance. The first output is treated as the primary result for display; shipped recipes make it guaranteed. Secondary yields use independent rolls.

Validated bounds: 1–16,000 mB water, 1–64 fertilizer, 1–1,000,000 FE, 1–72,000 ticks, 1–4 yields, inclusive count 1–64 bounded by the item's maximum stack size, min <= max, and probability 0–1. Missing required fields/invalid item IDs fail recipe decoding. Counts default to 1, chance to 1, plant consumption to false, and substrate to absent. Set both min and max explicitly for counts above 1. Matching recipe IDs are sorted for deterministic selection; avoid overlapping inputs/substrates unless that priority is intentional.

No crop list exists in Java. Farmer's Delight, Cultural Delights, CalemiCrime or other plants can be added by datapack without recompiling. Use NeoForge `neoforge:conditions` mod-loaded gates for optional crops. No old drug/crop progression recipes were silently ported.

## Initial recipes

Plant is returned to output in all shipped recipes by default. Substrates listed below are retained. Times assume 20 ticks/second.

| Recipe | Primary count | Secondary | Water mB | Phyto-Gro | FE | Seconds | Substrate |
|---|---:|---|---:|---:|---:|---:|---|
| bamboo | 3–5 | — | 500 | 1 | 32,000 | 20 | — |
| beetroot | 2–4 | beetroot_seeds 25% | 500 | 1 | 32,000 | 20 | — |
| brown_mushroom | 2–3 | — | 750 | 1 | 48,000 | 24 | minecraft:mycelium |
| cactus | 2–3 | — | 500 | 1 | 32,000 | 20 | minecraft:sand |
| carrot | 3–5 | — | 750 | 1 | 48,000 | 24 | — |
| cocoa | 2–4 | — | 500 | 1 | 32,000 | 20 | minecraft:jungle_log |
| glow_berries | 2–3 | — | 750 | 1 | 48,000 | 24 | — |
| melon | 4–6 | melon_seeds 20% | 750 | 1 | 48,000 | 24 | — |
| nether_wart | 2–4 | — | 1000 | 2 | 64,000 | 30 | minecraft:soul_sand |
| potato | 3–5 | poisonous_potato 2% | 750 | 1 | 48,000 | 24 | — |
| pumpkin | 1–2 | pumpkin_seeds 20% | 750 | 1 | 48,000 | 24 | — |
| red_mushroom | 2–3 | — | 750 | 1 | 48,000 | 24 | minecraft:mycelium |
| sugar_cane | 2–3 | — | 500 | 1 | 32,000 | 20 | — |
| sweet_berries | 2–4 | — | 500 | 1 | 32,000 | 20 | — |
| wheat | 2–4 | wheat_seeds 25% | 500 | 1 | 32,000 | 20 | — |

## Late-game 5×5 mechanical recipe

The proposed recipe discussed before implementation is installed conditionally when Create, Mekanism, IE and AE2 are all present. Without those mods the grower remains available through commands/creative; no cheap fallback crafting recipe undermines the pack's progression gate.

```text
H C G C H
C P E P C
V F M F V
S P B P S
H C G C H
```

| Key | Count | Verified installed item | Replaces progression role |
|---|---:|---|---|
| H | 4 | `immersiveengineering:heavy_engineering` | Heavy industrial construction; old engineering blocks |
| C | 6 | `mekanism:ultimate_control_circuit` | Late-tier processing replacing Enderium/Lumium component gates |
| G | 2 | `ae2:quartz_vibrant_glass` | Advanced glass/growth chamber replacing Enderium glass |
| P | 4 | `create:precision_mechanism` | Precision automation; expanded original Create mechanism gate |
| E | 1 | `immersiveengineering:ethanol_bucket` | Preserved agricultural refining/chemical input |
| V | 2 | `create:sturdy_sheet` | Reinforced fabrication replacing removed machine subassemblies |
| F | 2 | `crimeadditions:phytogro` | Direct apatite/fertilizer progression gate |
| M | 1 | `mekanism:ultimate_energy_cube` | Advanced FE infrastructure replacing charge-bench/coil gate |
| S | 2 | `mekanism:steel_casing` | Structural machine assembly replacing tree-extractor component blocks |
| B | 1 | `ae2:engineering_processor` | Advanced controller replacing remaining RF/control component role |

This matches progression roles rather than claiming identical economic cost. It requires an actual 5×5 Create mechanical crafting setup. Create's normal ingredient-remainder handling applies; no custom bucket logic is added. The installed Create 6.0.10 recipe schema uses `result.id`, `accept_mirrored` and `processing_time` for milling. Every ingredient was checked in the installed jar resources; no speculative IDs are used. IP is not needed for this particular recipe.

## JEI and visuals

The pack contains JEI 19.57.0.450. `GrowerJeiPlugin` supplies an Industrial Growing category with plant/substrate, water, fertilizer amount, FE, seconds, outputs and count/chance tooltips. The grower is its catalyst and the GUI progress area opens the category. JEI is compile-only and discovered through JEI's plugin annotation; core classes never load its API when absent. The installed jar is copied to `libs/` only as a local compile dependency and is not bundled in the production jar.

Six 32×32 machine faces include inactive/active fronts, sides, back, top and bottom. The compact original GUI is drawn from code. New powder sprites are original 16×16 art. No Thermal texture/model was extracted or repackaged for this feature. Earlier user-requested sulfur/niter Thermal sprites from the preceding task were left unchanged.

Vanilla 1.21.1 stone/deepslate/ore references were inspected at 512×512. Apatite retains the exact vanilla diamond-ore substrate pixels outside mineral deposits and uses the existing original apatite color palette. Machine appearance also references the general industrial-agricultural visual language described on [Team CoFH's Insolator page](https://oldcofh.github.io/docs/thermal-expansion/machines/phytogenic-insolator/), without importing its art.

## Migration and validation

See [old Insolator findings and schema](../migration/industrial-grower/REPORT.md). The supplied world has zero matching placed blocks/block entities across 64,717 readable chunks. The world was opened read-only; no migration is implemented.

Per the user's final instruction, **no automated gameplay tests were added or run**. Existing tests were skipped with `-x test` and `runGameTestServer` was not invoked. Build compilation, a client launch with JEI present and a dedicated-server launch without JEI succeeded. The launch helper stops the isolated server after it reaches ready state; it makes no gameplay assertions. Test/development source sets are excluded from the release jar. Manual GUI, automation, processing, reload and full-modpack compatibility checks remain for the user; successful startup is not a claim that those scenarios have been tested.

Dedicated startup loaded the data without grower recipe errors. The check used an isolated project-local world and localhost port, not the supplied 1.18.2 world. Launch logs are in this directory. Source generation uses `tools/generate_resources.py` (which also runs the grower data generator); art export is separate and only needed when changing source artwork.

## Built artifact

`build/libs/crimeadditions-1.0.1.jar` — 182,148 bytes. SHA-256: `1a999c0cd3fc08538c57e5aed72be79c0de93cd6901de2f50a299ffa95bdf7eb`. Final build log: `build.log`. No automated test-pass claims are made for this feature.

Side-tab UI revision: replaced the permanent side panel with a collapsible tab, textured cube-face controls, immediate server-authoritative Shift-click disable, and role-colored slots. Build passed with tests skipped; this UI revision awaits manual in-game interaction checking.



### UI corrections and development runtime (2026-09-30)

Item sprites are authored directly at 16×16 with binary transparency; large-image downscaling is no longer used. Input and retained-substrate tooltip labels are capitalized; empty output slots have no role tooltip. Water is capitalized. Guide and status text has no shadow. The side tab uses a pixel cog, the redstone tab uses Minecraft's redstone item, and the locked front has a silver shackle and gold body with a keyhole. GUI port borders are centered and equally thick; the back uses the bottom texture.

Verified `build` and the isolated grower visual preview with Mekanism 10.7.19 loaded. Confirmed no Mekanism classes, nested jar or mod dependency declaration in the production jar. Development runs include `libs/dev/Mekanism-1.21.1-10.7.19.85.jar` through `localRuntime` only.


### Side fans and job power

Future augments can listen to `machine.api.GrowerPlantRetentionEvent` on `NeoForge.EVENT_BUS`, inspect `getMachine()` and `getRecipe()`, then call `setRetained(true)` when their retention upgrade is installed. The event fires for recipes with `consume_plant: false` at batch preparation. Its default is false; no retention augment or upgrade slot is added yet. The chosen behavior is reserved for the batch, so changing a future upgrade mid-job does not duplicate inputs. Schema 3 saves returned-plant reservations and migrates old retained batches once when ticked.

The existing side texture supplies the fan blades for an eight-frame animation, with 45-degree steps around the original hub. The grille and hub stay stationary. The world renderer and side configuration preview use the same frame sheet and advance once every two ticks during processing. While idle, redstone-paused, short of FE or blocked on outputs, they show the original side fan. The colored port rings leave the fan visible inside them. Port color rendering is independent of `lit`, and side changes are delivered directly to tracking players.

Schema 2 saves the batch's total `JobEnergy`; progress determines the amount already charged. Old batches without this field are treated as fully prepaid. All eight server GameTests passed, including incremental charging, exact totals with rounding, power pauses, reloads, legacy jobs, FE on disabled faces, and left/right mappings.

