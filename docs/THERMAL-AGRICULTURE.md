# Thermal crates, cakes and Phyto-Soil

Added at the user's request on 2026-10-04 for Minecraft 1.21.1 / NeoForge. All registry IDs belong to `crimeadditions`; Thermal and CoFH Core are not required.

## Storage blocks

24 blocks retain Thermal's original IDs and artwork with the namespace changed:

- Cultivation: `amaranth_block`, `barley_block`, `bell_pepper_block`, `coffee_block`, `corn_block`, `eggplant_block`, `flax_block`, `green_bean_block`, `hops_block`, `onion_block`, `peanut_block`, `radish_block`, `rice_block`, `sadiroot_block`, `spinach_block`, `strawberry_block`, `tea_block`, `tomato_block`.
- Foundation: `apple_block`, `bamboo_block`, `beetroot_block`, `carrot_block`, `potato_block`, `sugar_cane_block`.

The six Foundation crates pack nine vanilla ingredients and unpack to nine ingredients. The eighteen Cultivation crates are decorative blocks, with no produce packing/unpacking recipes. Original crate/bale/bag labels are preserved. Blocks drop themselves and use wooden-block properties. Tags use the NeoForge `c` namespace. Bamboo has a distinct Thermal-style storage block alongside vanilla's bamboo block.

Standalone Cultivation produce items are excluded at the user's request. The crates remain available in the creative tab and through server recipes or datapacks.

## Phyto-Soil

`phytosoil` crafts with four charcoal, four existing CrimeAdditions Phyto-Gro and one dirt, using Thermal's pattern. A hoe creates `phytosoil_tilled`, keeping its charge. The tilled form supports vanilla crops and melon/pumpkin stems, stays fertile without water and does not dry out or trample. Solid obstruction restores untiled soil and preserves charge. Breaking either form returns the untiled item.

Use Phyto-Gro to add one charge, up to four. Random soil ticks give the plant above one extra random tick plus one per charge; charged ticks may consume one charge with Thermal's probability. Applying fertilizer at full charge triggers a growth cycle. Mature crops do not consume charge. Consumption respects creative mode.

## Cakes

All four cakes have seven bites, progressively smaller shapes, comparator output from 14 down to 2, and no drop when broken. Custom cakes do not convert into a vanilla candle cake.

- `carrot_cake`: full-height cake; each bite restores two hunger and grants 90 seconds of Night Vision. Can be eaten at full hunger.
- `chocolate_cake`: each bite restores two hunger with Thermal's 0.2 saturation multiplier; requires hunger.
- `spice_cake`: restores two hunger and grants five seconds of Panacea, clearing non-ambient harmful effects. Can be eaten at full hunger. Panacea is implemented locally with the original CoFH icon.
- `potion_cake` (Witch's Food Cake): restores two hunger and applies the crafting potion each bite. Timed effects last one-quarter of the potion duration; instant effects use half strength. Craft with milk/potion/milk, sugar/egg/sugar, wheat/wheat/wheat. Both empty buckets and the glass bottle return. Potion components survive placement, saves, synchronization and pick-block; frosting and tooltip reflect the potion. Can be eaten at full hunger.

Ordinary cake recipes retain Thermal's patterns. Chocolate cake uses vanilla sweet berries in place of strawberries; spice cake uses vanilla beetroot in place of sadiroot and vanilla wheat for its grain. Carrot cake keeps its original ingredients.

## Sources and checks

Textures and models are Team CoFH / Thermal artwork imported from the supplied server jars: Thermal Foundation 1.18.2-9.2.2.58, Thermal Cultivation 1.18.2-9.2.1.20 and CoFH Core 1.18.2-9.2.3.47. PNGs are copied byte-for-byte; JSON namespaces and recipe output fields are adapted for 1.21.1. Source jar names, paths and SHA-256 hashes are in `art/reference/thermal-agriculture-import.json`. Behavior is reimplemented against this project's local NeoForge API.

Reimport with `tools/import_thermal_agriculture.py --mods-dir <legacy mods directory>`. Check with `gradlew.bat build`, `gradlew.bat runGameTestServer`, and `gradlew.bat runClient -PagricultureVisualSmoke=true`. The preview uses `run-visual`, opens no world and writes `run-visual/screenshots/thermal-agriculture.png`. Development checks are excluded from the release jar.

GameTests check that all crates remain registered, standalone produce and Cultivation packing/unpacking recipes are absent, and Foundation packing/unpacking still works. They also cover soil support and charging, cake bites and comparator signals, potion crafting, remainders, save/load and pick-block.
