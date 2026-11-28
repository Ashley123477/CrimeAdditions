# Thermal / TConstruct progression dependency inventory

No content in this inventory is approved for recreation except the Phase 1 sulfur/niter family and sewage world block replacement. CalemiCrime remains external. No old script, world, or BlockMigrator file was modified.

## High-impact redesign work

| System | Evidence | Later decision |
|---|---|---|
| Sulfur/niter | RecipeAddition.js:7,133,227,273; data/thermal/loot_tables/blocks/sulfur_ore.json | Phase 1 preserves 3–5 sulfur base drops and adds Fortune. Chemistry must later change its old dust IDs explicitly. Old saltpeter conversion consumed phytogro; new 1:1 dust interoperability is intentional and needs balance review when porting progression. |
| Apatite/phytogro | RecipeAddition.js:157,224–227,251,259,274; CaveSystemBreaking.js | Review fertilizer, compost, planter and insolator dependencies separately; do not add apatite yet. |
| Alloys | RecipeAddition.js:98,127,164,180,249,260,274 | Electrum/invar availability and signalum/lumium/enderium gate replacements need installed-stack review. |
| Oil refinery | RecipeAddition.js:146,150,232–235,257–258; FluidTags.js:2–4; ItemTags.js:4 | IE/IP refinery and hydrotreater need actual current fluid IDs, quantities and byproducts. Tar also serves as a slimeball substitute and CalemiCrime ingredient. |
| Latex/rubber | RecipeAddition.js:187–202,254,262,271,275–292 | Logs, chiller, Nifty rubber and hazmat fabric form a shared chain; select ownership later. |
| Foods/crops | RecipeAddition.js:132,176,217,219–220,293 | Tea and eggplant have conversions; use current crop mods where available. |
| Manyullyn gate | RecipeAddition.js:128–129 | Redesign Hostile Networks loot fabricator/simulation chamber tier; no Manyullyn item. |
| Molten obsidian/ender slime | RecipeAddition.js:151,207,255–256 | Ender pearl processing must move to current technology; do not recreate these fluids or slime balls. |
| Venom | RecipeAddition.js:174,185,299,302 | Poisonous potato and spider-eye routes need new ingredients/processes. |
| Blazing blood | RecipeAddition.js:298,303–305 | Remove casting/melting loop and redesign blaze-rod sourcing. |
| Casting/melting | RecipeAddition.js:295–308 | Includes honey/caramel, redstone, CalemiCrime LSD and unprocessed meth; migrate gameplay outcomes, not TConstruct machines/casts. |
| Tank interactions | RightClickEvents.js | Remove TConstruct container/depot/burner hooks; choose supported containers later. |
| Removals | RemoveRecipes.js | Many entries merely disable old recipes. Retire them when their mods are absent; they are not requests to recreate those outputs. |
| Hostile Networks/auctions | data/hostilenetworks/data_models; data/darkauction/items.json | Replace/remove Thermal mobs, predictions/rewards and obsolete auction items deliberately. |

## Active scripts and supplied data

All literal IDs are listed, including recipe IDs and serializer IDs. “Use type” describes evidence, not a declaration that a recipe ID is a registered item. Full snippets are in `references.json`.

| Old ID | Use type | KubeJS uses (file:line) | Future action |
|---|---|---|---|
| tconstruct:armor/building/slime_boots | recipe removal/filter | server_scripts/RemoveRecipes.js:752 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:blazing_blood | fluid | server_scripts/RecipeAddition.js:298,303,304,305 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:casting_table | recipe serializer | server_scripts/RecipeAddition.js:300,301,302,303,304,305,306,307,308 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:earth_slime | Hostile Networks data model | data/hostilenetworks/data_models/slime.json:4 | Sewage world replacement only where confirmed; map block LEVEL to crimeadditions:sewage. Do not recreate slime items. |
| tconstruct:earth_slime_sling | auction data, recipe removal/filter | data/darkauction/items.json:3; server_scripts/RemoveRecipes.js:738 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:efln_ball | recipe removal/filter | server_scripts/RemoveRecipes.js:742 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:ender_slime | fluid | server_scripts/RecipeAddition.js:151,256 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:ender_slime_ball | item/block ingredient or result | server_scripts/RecipeAddition.js:207,256 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:ender_slime_sling | recipe removal/filter | server_scripts/RemoveRecipes.js:741 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:gear_cast | item/block ingredient or result | server_scripts/RecipeAddition.js:306 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:gear_red_sand_cast | item/block ingredient or result | server_scripts/RecipeAddition.js:308 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:gear_sand_cast | item/block ingredient or result | server_scripts/RecipeAddition.js:307 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:glow_ball | recipe removal/filter | server_scripts/RemoveRecipes.js:743 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:ichor_slime_sling | recipe removal/filter | server_scripts/RemoveRecipes.js:740 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:manyullyn_ingot | item/block ingredient or result | server_scripts/RecipeAddition.js:128,129 | Redesign high-tier gate with current technology stack; no Manyullyn recreation. |
| tconstruct:melting | recipe serializer | server_scripts/RecipeAddition.js:295,296,297,298,299 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:molten_obsidian | fluid | server_scripts/RecipeAddition.js:151,255 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:potion_bucket | recipe removal/filter | server_scripts/RemoveRecipes.js:766 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:rod_cast | item/block ingredient or result | server_scripts/RecipeAddition.js:303 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:rod_red_sand_cast | item/block ingredient or result | server_scripts/RecipeAddition.js:305 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:rod_sand_cast | item/block ingredient or result | server_scripts/RecipeAddition.js:304 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:scorched_fuel_gauge | item interaction | server_scripts/RightClickEvents.js:32,77 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:scorched_fuel_tank | item interaction | server_scripts/RightClickEvents.js:27 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:scorched_ingot_gauge | item interaction | server_scripts/RightClickEvents.js:92 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:scorched_ingot_tank | item interaction | server_scripts/RightClickEvents.js:42,67 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:scorched_lantern | item interaction | server_scripts/RightClickEvents.js:102 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:seared_fuel_gauge | item interaction | server_scripts/RightClickEvents.js:82 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:seared_ingot_gauge | item interaction | server_scripts/RightClickEvents.js:87 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:seared_ingot_tank | item interaction | server_scripts/RightClickEvents.js:22,72 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:seared_lantern | item interaction | server_scripts/RightClickEvents.js:97 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:sky_slime_sling | recipe removal/filter | server_scripts/RemoveRecipes.js:739 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:smeltery/casting//obsidian/chest | recipe removal/filter | server_scripts/RemoveRecipes.js:748 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:smeltery/casting/blaze/rod_gold_cast | recipe removal/filter | server_scripts/RemoveRecipes.js:749 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:smeltery/casting/blaze/rod_sand_cast | recipe removal/filter | server_scripts/RemoveRecipes.js:750 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:smeltery/entity_nelting/spider | recipe removal/filter | server_scripts/RemoveRecipes.js:751 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:smeltery/melting/amethyst/spyglass | recipe removal/filter | server_scripts/RemoveRecipes.js:737 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:smeltery/melting/metal/iron/anvil | recipe removal/filter | server_scripts/RemoveRecipes.js:747 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:smeltery/melting/metal/iron/bucket | recipe removal/filter | server_scripts/RemoveRecipes.js:746 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:smeltery/melting/metal/iron/crossbow | recipe removal/filter | server_scripts/RemoveRecipes.js:745 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:smeltery/melting/metal/iron/tripwire | recipe removal/filter | server_scripts/RemoveRecipes.js:744 | Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired. |
| tconstruct:tools/modifiers/ability/ambidextrous | recipe removal/filter | server_scripts/RemoveRecipes.js:754 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/bouncy | recipe removal/filter | server_scripts/RemoveRecipes.js:755 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/bucketing | recipe removal/filter | server_scripts/RemoveRecipes.js:757 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/exchanging | recipe removal/filter | server_scripts/RemoveRecipes.js:758 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/expanded | recipe removal/filter | server_scripts/RemoveRecipes.js:756 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/flamewake | recipe removal/filter | server_scripts/RemoveRecipes.js:759 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/luck_pants | recipe removal/filter | server_scripts/RemoveRecipes.js:765 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/path_maker | recipe removal/filter | server_scripts/RemoveRecipes.js:760 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/plowing | recipe removal/filter | server_scripts/RemoveRecipes.js:761 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/ability/snowdrift | recipe removal/filter | server_scripts/RemoveRecipes.js:762 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/slotless/harmonious | recipe removal/filter | server_scripts/RemoveRecipes.js:753 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/upgrade/soulbound | recipe removal/filter | server_scripts/RemoveRecipes.js:764 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:tools/modifiers/upgrade/tank | recipe removal/filter | server_scripts/RemoveRecipes.js:763 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| tconstruct:venom | fluid | server_scripts/RecipeAddition.js:174,185,299,302 | Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved. |
| thermal:apatite_dust | item/block ingredient or result | server_scripts/RecipeAddition.js:259 | Audit fertilizer/agriculture chain; IE fertilizer is a candidate, not an automatic replacement. |
| thermal:apatite_ore | mine block rule | server_scripts/CaveSystemBreaking.js:23 | Audit fertilizer/agriculture chain; IE fertilizer is a candidate, not an automatic replacement. |
| thermal:area_radius_augment | recipe removal/filter | server_scripts/RemoveRecipes.js:705 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:basalz | Hostile Networks data model, recipe serializer | data/hostilenetworks/data_models/thermal/basalz.json:8 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:basalz_rod | Hostile Networks data model, item/block ingredient or result | data/hostilenetworks/data_models/thermal/basalz.json:28 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:bitumen | data/tag reference | server_scripts/RecipeAddition.js:232,257 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:bitumen_block | data/tag reference | server_scripts/RecipeAddition.js:258 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:blitz | Hostile Networks data model, recipe serializer | data/hostilenetworks/data_models/thermal/blitz.json:8 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:blitz_rod | Hostile Networks data model, item/block ingredient or result | data/hostilenetworks/data_models/thermal/blitz.json:28 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:blizz | Hostile Networks data model, recipe serializer | data/hostilenetworks/data_models/thermal/blizz.json:8 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:blizz_rod | Hostile Networks data model, item/block ingredient or result | data/hostilenetworks/data_models/thermal/blizz.json:28 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:centrifuge | recipe serializer | server_scripts/RecipeAddition.js:263 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:charge_bench | item/block ingredient or result | server_scripts/RecipeAddition.js:274 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:chiller | recipe serializer | server_scripts/RecipeAddition.js:269,270,271 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:cinnabar_ore | mine block rule | server_scripts/CaveSystemBreaking.js:24 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:compat/create/pulverizer_create_raw_zinc | recipe removal/filter | server_scripts/RemoveRecipes.js:735 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:compat/tconstruct_ie/chiller_tconstruct_ie_iron_rod | recipe removal/filter | server_scripts/RemoveRecipes.js:701 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:copper_gear | item/block ingredient or result | server_scripts/RecipeAddition.js:261 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:crude_oil | fluid | server_scripts/RecipeAddition.js:257,258 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:crystallizer | recipe serializer | server_scripts/RecipeAddition.js:272,273 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:cured_rubber | item/block ingredient or result | server_scripts/RecipeAddition.js:262 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:deepslate_apatite_ore | mine block rule | server_scripts/CaveSystemBreaking.js:23 | Audit fertilizer/agriculture chain; IE fertilizer is a candidate, not an automatic replacement. |
| thermal:deepslate_cinnabar_ore | mine block rule | server_scripts/CaveSystemBreaking.js:24 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:deepslate_lead_ore | mine block rule | server_scripts/CaveSystemBreaking.js:28 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:deepslate_nickel_ore | mine block rule | server_scripts/CaveSystemBreaking.js:30 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:deepslate_niter_ore | mine block rule | server_scripts/CaveSystemBreaking.js:25 | Approved CrimeAdditions ores/resources; sulfur dust remains Mekanism, niter dust interoperates with saltpeter. |
| thermal:deepslate_silver_ore | mine block rule | server_scripts/CaveSystemBreaking.js:29 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:deepslate_sulfur_ore | mine block rule | server_scripts/CaveSystemBreaking.js:26 | Approved CrimeAdditions ores/resources; sulfur dust remains Mekanism, niter dust interoperates with saltpeter. |
| thermal:deepslate_tin_ore | mine block rule | server_scripts/CaveSystemBreaking.js:27 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:device_collector | recipe removal/filter | server_scripts/RemoveRecipes.js:719 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:device_composter | recipe removal/filter | server_scripts/RemoveRecipes.js:706 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:device_soil_infuser | recipe removal/filter | server_scripts/RemoveRecipes.js:721 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:device_tree_extractor | item/block ingredient or result | server_scripts/RecipeAddition.js:274 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_acacia | recipe removal/filter | server_scripts/RemoveRecipes.js:688 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_birch | recipe removal/filter | server_scripts/RemoveRecipes.js:691 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_dark_oak | recipe removal/filter | server_scripts/RemoveRecipes.js:684 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_jungle | recipe removal/filter | server_scripts/RemoveRecipes.js:693 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_oak | recipe removal/filter | server_scripts/RemoveRecipes.js:690 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_spruce | recipe removal/filter | server_scripts/RemoveRecipes.js:685 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_tconstruct_blood_slime | recipe removal/filter | server_scripts/RemoveRecipes.js:686 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_tconstruct_earth_slime | recipe removal/filter | server_scripts/RemoveRecipes.js:687 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_tconstruct_ender_slime | recipe removal/filter | server_scripts/RemoveRecipes.js:689 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:devices/tree_extractor/tree_extractor_tconstruct_sky_slime | recipe removal/filter | server_scripts/RemoveRecipes.js:692 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:dynamo_gourmand | item/block ingredient or result, recipe removal/filter | server_scripts/RecipeAddition.js:261; server_scripts/RemoveRecipes.js:724 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:dynamo_lapidary | item/block ingredient or result, recipe removal/filter | server_scripts/RecipeAddition.js:260; server_scripts/RemoveRecipes.js:725 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:earth_grenade | recipe removal/filter | server_scripts/RemoveRecipes.js:709 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:earth_tnt | recipe removal/filter | server_scripts/RemoveRecipes.js:715 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:eggplant | item/block ingredient or result | server_scripts/RecipeAddition.js:176,217,293 | Audit current crop/food ownership; rewrite conversions and consumers. |
| thermal:electrum_ingot | item/block ingredient or result | server_scripts/RecipeAddition.js:98,127 | Audit alloy availability/tags and crafting gate balance before choosing a replacement. |
| thermal:ender | fluid | server_scripts/RecipeAddition.js:146 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:ender_grenade | recipe removal/filter | server_scripts/RemoveRecipes.js:710 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:ender_tnt | recipe removal/filter | server_scripts/RemoveRecipes.js:716 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:enderium_gear | item/block ingredient or result | server_scripts/RecipeAddition.js:260,274 | Audit alloy availability/tags and crafting gate balance before choosing a replacement. |
| thermal:enderium_glass | item/block ingredient or result | server_scripts/RecipeAddition.js:274 | Audit alloy availability/tags and crafting gate balance before choosing a replacement. |
| thermal:fire_grenade | recipe removal/filter | server_scripts/RemoveRecipes.js:707 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:fire_tnt | recipe removal/filter | server_scripts/RemoveRecipes.js:713 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:fluid_reservoir | recipe removal/filter | server_scripts/RemoveRecipes.js:666 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:furnace_1290863471 | recipe removal/filter | server_scripts/RemoveRecipes.js:84 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:furnace_492354327 | recipe removal/filter | server_scripts/RemoveRecipes.js:696 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:furnace_540456873 | recipe removal/filter | server_scripts/RemoveRecipes.js:83 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:gunpowder_mushroom_spores | recipe removal/filter | server_scripts/RemoveRecipes.js:704 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:hazmat_fabric | item/block ingredient or result, recipe removal/filter | server_scripts/RecipeAddition.js:262; server_scripts/RemoveRecipes.js:703 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:heavy_oil | fluid | server_scripts/FluidTags.js:4; server_scripts/RecipeAddition.js:232 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:ice_charge/obsidian_from_lava_bucket | recipe removal/filter | server_scripts/RemoveRecipes.js:697 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:ice_grenade | recipe removal/filter | server_scripts/RemoveRecipes.js:708 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:ice_tnt | recipe removal/filter | server_scripts/RemoveRecipes.js:714 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:invar_ingot | item/block ingredient or result | server_scripts/RecipeAddition.js:180 | Audit alloy availability/tags and crafting gate balance before choosing a replacement. |
| thermal:invar_plate | item/block ingredient or result | server_scripts/RecipeAddition.js:180 | Audit alloy availability/tags and crafting gate balance before choosing a replacement. |
| thermal:latex | fluid | server_scripts/RecipeAddition.js:187,188,189,190,191,192,193,194,195,196,197,198,199,200,201,202,271,275,276,277,278,279,280,281,282,283,286,287,288,289,290,291,292 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:lead_ore | mine block rule | server_scripts/CaveSystemBreaking.js:28 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:light_oil | fluid | server_scripts/FluidTags.js:3; server_scripts/RecipeAddition.js:232 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:lumium_gear | item/block ingredient or result | server_scripts/RecipeAddition.js:274 | Audit alloy availability/tags and crafting gate balance before choosing a replacement. |
| thermal:machine_insolator | item/block ingredient or result, recipe removal/filter | server_scripts/RecipeAddition.js:274; server_scripts/RemoveRecipes.js:726 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/centrifuge/centrifuge_gunpowder_mushroom_spores | recipe removal/filter | server_scripts/RemoveRecipes.js:695 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/centrifuge/centrifuge_poppy | recipe removal/filter | server_scripts/RemoveRecipes.js:667 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/chiller/chiller_lava_to_obsidian | recipe removal/filter | server_scripts/RemoveRecipes.js:682 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/crucible/crucible_netherrack_to_lava | recipe removal/filter | server_scripts/RemoveRecipes.js:668 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/crystallizer/crystallizer_amethyst_cluster | recipe removal/filter | server_scripts/RemoveRecipes.js:683 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/crystallizer/crystallizer_sulfur | recipe removal/filter | server_scripts/RemoveRecipes.js:733 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/insolator/insolator_acacia_sapling | recipe removal/filter | server_scripts/RemoveRecipes.js:673 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/insolator/insolator_glowstone_mushroom | recipe removal/filter | server_scripts/RemoveRecipes.js:677 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/insolator/insolator_gunpowder_mushroom | recipe removal/filter | server_scripts/RemoveRecipes.js:678 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/insolator/insolator_poppy | recipe removal/filter | server_scripts/RemoveRecipes.js:674 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/insolator/insolator_redstone_mushroom | recipe removal/filter | server_scripts/RemoveRecipes.js:676 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/insolator/insolator_vine | recipe removal/filter | server_scripts/RemoveRecipes.js:675 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/press/press_dandelion_to_latex | recipe removal/filter | server_scripts/RemoveRecipes.js:680 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:machines/press/press_vine_to_latex | recipe removal/filter | server_scripts/RemoveRecipes.js:679 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:machines/pulverizer/pulverizer_blaze_rod | recipe removal/filter | server_scripts/RemoveRecipes.js:732 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:machines/pyrolyzer/pyrolyzer_bitumen | recipe removal/filter | server_scripts/RemoveRecipes.js:672 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:machines/refinery/refinery_crude_oil | recipe removal/filter | server_scripts/RemoveRecipes.js:671 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:machines/refinery/refinery_heavy_oil | recipe removal/filter | server_scripts/RemoveRecipes.js:670 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:machines/refinery/refinery_light_oil | recipe removal/filter | server_scripts/RemoveRecipes.js:669 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:machines/smelter/smelter_alloy_steel | recipe removal/filter | server_scripts/RemoveRecipes.js:681 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:mycelium_crafting | recipe removal/filter | server_scripts/RemoveRecipes.js:734 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:nickel_ore | mine block rule | server_scripts/CaveSystemBreaking.js:30 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:niter_dust | item/block ingredient or result | server_scripts/RecipeAddition.js:133,227 | Approved CrimeAdditions ores/resources; sulfur dust remains Mekanism, niter dust interoperates with saltpeter. |
| thermal:niter_ore | mine block rule | server_scripts/CaveSystemBreaking.js:25 | Approved CrimeAdditions ores/resources; sulfur dust remains Mekanism, niter dust interoperates with saltpeter. |
| thermal:oil_red_sand | mine block rule | server_scripts/CaveSystemBreaking.js:33 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:oil_sand | mine block rule | server_scripts/CaveSystemBreaking.js:33 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:phyto_grenade | recipe removal/filter | server_scripts/RemoveRecipes.js:712 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:phyto_tnt | recipe removal/filter | server_scripts/RemoveRecipes.js:718 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:phytogro | item/block ingredient or result | server_scripts/RecipeAddition.js:157,224,225,227,251,259,274 | Audit fertilizer/agriculture chain; IE fertilizer is a candidate, not an automatic replacement. |
| thermal:phytogro_2 | recipe removal/filter | server_scripts/RemoveRecipes.js:729 | Audit fertilizer/agriculture chain; IE fertilizer is a candidate, not an automatic replacement. |
| thermal:phytogro_4 | recipe removal/filter | server_scripts/RemoveRecipes.js:730 | Audit fertilizer/agriculture chain; IE fertilizer is a candidate, not an automatic replacement. |
| thermal:phytogro_8 | recipe removal/filter | server_scripts/RemoveRecipes.js:731 | Audit fertilizer/agriculture chain; IE fertilizer is a candidate, not an automatic replacement. |
| thermal:phytosoil | recipe removal/filter | server_scripts/RemoveRecipes.js:720 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:potion_infuser | recipe removal/filter | server_scripts/RemoveRecipes.js:728 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:press | recipe serializer | server_scripts/RecipeAddition.js:275,276,277,278,279,280,281,282,283,284,285,286,287,288,289,290,291,292 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:pulverizer | recipe serializer | server_scripts/RecipeAddition.js:264,265,266,267,268 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:redstone | fluid | server_scripts/RecipeAddition.js:297 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:redstone_grenade | recipe removal/filter | server_scripts/RemoveRecipes.js:711 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:redstone_tnt | recipe removal/filter | server_scripts/RemoveRecipes.js:717 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:refined_fuel | fluid | server_scripts/FluidTags.js:2; server_scripts/RecipeAddition.js:235 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:rf_coil | item/block ingredient or result | server_scripts/RecipeAddition.js:260,261,274 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:rose_gold_dust | item/block ingredient or result | server_scripts/RecipeAddition.js:164 | Audit alloy availability/tags and crafting gate balance before choosing a replacement. |
| thermal:rubber | item/block ingredient or result | server_scripts/RecipeAddition.js:254,271 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:rubber_3 | recipe removal/filter | server_scripts/RemoveRecipes.js:700 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:rubber_from_dandelion | recipe removal/filter | server_scripts/RemoveRecipes.js:699 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:rubber_from_vine | recipe removal/filter | server_scripts/RemoveRecipes.js:698 | Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided. |
| thermal:signalum_ingot | item/block ingredient or result | server_scripts/RecipeAddition.js:249 | Audit alloy availability/tags and crafting gate balance before choosing a replacement. |
| thermal:silver_ore | mine block rule | server_scripts/CaveSystemBreaking.js:29 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:smelting/gunpowder_from_spores_smelting | recipe removal/filter | server_scripts/RemoveRecipes.js:694 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:steel_ingot | recipe removal/filter | server_scripts/RemoveRecipes.js:723 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:sulfur | fluid, item/block ingredient or result | data/thermal/loot_tables/blocks/sulfur_ore.json:46; server_scripts/RecipeAddition.js:273 | Approved CrimeAdditions ores/resources; sulfur dust remains Mekanism, niter dust interoperates with saltpeter. |
| thermal:sulfur_dust | item/block ingredient or result | server_scripts/RecipeAddition.js:7,133,273 | Approved CrimeAdditions ores/resources; sulfur dust remains Mekanism, niter dust interoperates with saltpeter. |
| thermal:sulfur_ore | fluid, mine block rule | data/thermal/loot_tables/blocks/sulfur_ore.json:28; server_scripts/CaveSystemBreaking.js:26 | Approved CrimeAdditions ores/resources; sulfur dust remains Mekanism, niter dust interoperates with saltpeter. |
| thermal:tar | data/tag reference | server_scripts/ItemTags.js:4 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:tar_block | item/block ingredient or result | server_scripts/RecipeAddition.js:150 | Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved. |
| thermal:tea | item/block ingredient or result | server_scripts/RecipeAddition.js:132,219,220 | Audit current crop/food ownership; rewrite conversions and consumers. |
| thermal:tin_ore | mine block rule | server_scripts/CaveSystemBreaking.js:27 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:tools/guidebook | recipe removal/filter | server_scripts/RemoveRecipes.js:665 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:watering_can | recipe removal/filter | server_scripts/RemoveRecipes.js:722 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:wrench | recipe removal/filter | server_scripts/RemoveRecipes.js:702 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |
| thermal:xp_crystal | item/block ingredient or result, recipe removal/filter | server_scripts/RecipeAddition.js:253; server_scripts/RemoveRecipes.js:727 | Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved. |

## Non-literal API / mod-wide references

- `server_scripts/RecipeAddition.js:255`: `event.recipes.thermal.crucible(Fluid.of('tconstruct:molten_obsidian', 1000), 'minecraft:obsidian')`
- `server_scripts/RecipeAddition.js:256`: `event.recipes.thermal.crucible(Fluid.of('tconstruct:ender_slime', 250), 'tconstruct:ender_slime_ball')`
- `server_scripts/RecipeAddition.js:257`: `event.recipes.thermal.crucible(Fluid.of('thermal:crude_oil', 25), 'thermal:bitumen')`
- `server_scripts/RecipeAddition.js:258`: `event.recipes.thermal.crucible(Fluid.of('thermal:crude_oil', 225), 'thermal:bitumen_block').energy(32000)`

## Exported registry context

The exported snapshot contains **5096 distinct matching IDs**, mostly registry/tag/recipe exports rather than custom progression dependencies. `exported-context.csv` inventories all of them separately with file locations. Do not implement thousands of export-only records. The sewage world mapping is required by the user; the old world itself was not scanned.

Literal scans also cover comments and disabled lines, so references are evidence to review, not proof that every old recipe executed successfully. Dynamic `event.recipes.thermal.*` and mod-wide filters are recorded above. Source paths are relative to the supplied KubeJS root.
