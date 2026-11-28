# Changelog

All releases of CrimeAdditions for Minecraft 1.21.1 (NeoForge). Newest first.

## 1.0.50
- Cave mine: an invalid bounds config no longer blocks block changes across the whole dimension.
- Cave mine: falling blocks can no longer duplicate mine blocks, a paused capture resumes where it left off, and captures save less often and no longer spam pause/save every tick.
- Optional mod dependencies now have tested version ranges, so an untested update of an optional mod is refused at startup instead of crashing the server.
- Structure-template requests and structure task submissions are rate limited per player.
- Vending machines: purchases now go through CEconomy's normal trade checks (live block, distance, same level).
- Repeatable quest rewards reset at the end of the tick, which fixes claim-all and party edge cases.
- Timer tasks restart correctly when a world moves between singleplayer and a dedicated server.
- Quest editor: a bad "incompatible" field value no longer crashes it.
- Dupe fixes: Immersive Engineering Workbench shift-click, stacked quivers, Supplementaries lunch baskets, and items in item frames and armour stands inside Create schematics.
- Industrial Grower menu no longer fails when the block entity is missing on the client.
- Quest statistics: movement tasks show distances in blocks, and money statistics show comma-separated RC.
- CEconomy and CPlots dependency ranges now use their CurseForge version numbers.

## 1.0.49
- Added CEconomy money statistics for quest tasks.

## 1.0.48
- Added CEconomy items bought and items sold statistics for quest tasks.

## 1.0.47
- Lowered the quest book's minimum zoom to 2.

## 1.0.46
- Real armour now shows over cosmetics inside CPlots PvP zones.

## 1.0.45
- Quest book minimum zoom set to 3.

## 1.0.43
- Long FTB Quests right-click menus are capped to the screen width, with an ellipsis and hover text.

## 1.0.42
- Fixed a Macaw's Doors garage door crash.

## 1.0.41
- Fixed a trash bin chunk-loading deadlock with C2ME and ScalableLux.

## 1.0.40
- Server performance improvements for the Industrial Grower and trash repair.

## 1.0.39
- Structure tasks respect `checkItem` and validate an empty hand.
- Structure previews are cached.
- Cave mine saves are faster, using the new `crimeadditions-cave-breaks.bin` file.

## 1.0.38
- Garbage barrels get a trash inventory.
- Dumpsters and garbage barrels get full-size hitboxes.

## 1.0.37
- The upper half of vending machines can be used inside CPlots protected areas.

## 1.0.36
- The NPC Freeze option now locks the NPC's facing direction.
- The look range updates when the NPC is saved.

## 1.0.35
- Fixed the jumpsuit pants and boots tooltip preview with Legendary Tooltips.

## 1.0.34
- Fixed five vending machine and trash bin crash and data issues.

## 1.0.33
- Nifty trash bins clear 5 minutes after the last viewer closes them.

## 1.0.32
- Fixed a crash: vending behaviour now applies only to the four vending machine blocks, not ATMs or decorations.

## 1.0.31
- More dupe fixes: Create, Immersive Engineering charging, Mekanism covers, Storage Drawers, pulleys, Slice & Dice and schematics.

## 1.0.30
- Dupe fixes: Immersive Engineering Workbench and Assembler, quivers, AE2 cardboard boxes and Chipped.

## 1.0.29
- CrimeQuestAddons is merged into CrimeAdditions.
- Certus ore loot works without AE2 installed.

## 1.0.28
- Added the cave mine, with four sections that reset at 70%.

## 1.0.27
- Vending machines play a sound when they dispense.

## 1.0.26
- New vending machine HUD and Prices editor layout.
- Only creative-mode admins can place vending machines.

## 1.0.25
- Nifty vending machines become multi-product CEconomy shops.

## 1.0.24
- Added the Prison and Green keycard items.

## 1.0.23
- Disabled budding certus growth.
- Restored the old certus ore drops.
- Completed the English language file.

## 1.0.22
- Added a fast-flight movement bypass for operators, creative players and a permission node.

## 1.0.16
- Added the legacy catwalk blocks.

## 1.0.13
- Built-in FlashNPC and CustomNPCs compatibility.

## 1.0.7
- The hanging sign renderer hooks and the rent_acceptor shim moved into CrimeAdditions.

## 1.0.6
- Added a city generation limit.

## 1.0.5
- Redrew the permanent item textures and banknotes.
- Added Deepslate Certus ore.
- Added molten obsidian.

## 1.0.2
- Added permanent progression items: dust, money ink, bills, the press mold and certus ore.

## 1.0.1
- Added apatite ores and apatite crystal.
- Added Industrial Grower augments.

## 1.0.0
- First release: the NeoForge 1.21.1 port.
