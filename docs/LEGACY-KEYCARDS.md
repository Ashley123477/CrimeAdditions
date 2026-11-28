# Legacy keycard successors (1.0.24)

The placard recovery request adds `crimeadditions:prison_keycard` and `crimeadditions:green_keycard`. Both are plain items in the CrimeAdditions creative tab, with ordinary custom-name/lore components and generated item models compatible with item displays/placards. There is no new access-control behavior.

Original `ItemInit` bytecode confirms Prison Keycard stacks to one, and Green Keycard uses the default limit (64). Original English names are retained.

The exact PNG bytes were extracted from `C:/Users/Ashley/curseforge/minecraft/Instances/Calemi & Kray's Organized Crime/mods/ashleyscrimeadditions-1.0.4-1.18.2.jar`:

| Item | Source texture entry | SHA-256 |
| --- | --- | --- |
| Prison | `assets/ashleyscrimeadditions/textures/items/prison_keycard.png` | `0fcf0153d3b1e1472878e66359c2761742c817a6426922bfe1e607923e7a4c60` |
| Green | `assets/ashleyscrimeadditions/textures/items/green_keycard.png` | `082dd6829181c602f013d35be3484fac0685ccc95660515b08c7bc0726a905d4` |

Original `item/generated` models are retained; only texture namespace/path changes to `crimeadditions:item/...`. BlockMigrator separately needs successor mappings and guarded recovery of the two cleared placard stacks from its recorded evidence. This build supplies the successor items and does not modify a world.
