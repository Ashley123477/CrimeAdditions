# CrimeAdditions Phase 1

Clean NeoForge **1.21.1 / 21.1.252**, Java 21 implementation. Mod name **CrimeAdditions**, mod ID **crimeadditions**, version **1.0.0**. This replaces the old mod as a new content layer; it is not a namespace alias patch.

## Complete registered content

| Registry | IDs |
|---|---|
| Blocks (5) | `crimeadditions:sewage`, `crimeadditions:sulfur_ore`, `crimeadditions:deepslate_sulfur_ore`, `crimeadditions:niter_ore`, `crimeadditions:deepslate_niter_ore` |
| Block items (4) | `crimeadditions:sulfur_ore`, `crimeadditions:deepslate_sulfur_ore`, `crimeadditions:niter_ore`, `crimeadditions:deepslate_niter_ore` |
| Resource items (3) | `crimeadditions:sulfur`, `crimeadditions:niter`, `crimeadditions:niter_dust` |
| Bucket item (1) | `crimeadditions:sewage_bucket` |
| Equipment items (3) | `crimeadditions:prison_jumpsuit`, `crimeadditions:orange_jumpsuit_pants`, `crimeadditions:orange_jumpsuit_boots` |
| Fluids (2) | `crimeadditions:sewage` (source), `crimeadditions:flowing_sewage` (flowing) |
| NeoForge fluid type (1) | `crimeadditions:sewage` |
| Armor material (1) | `crimeadditions:prison_uniform` |
| Creative tab (1) | `crimeadditions:crimeadditions` |

There is no sewage block item: place it using its bucket or commands. No chemicals, aliases, worldgen features, biome modifiers, or old-mod registry entries are registered.

## Sewage

Uses NeoForge `BaseFlowingFluid.Source` / `.Flowing`, standard Minecraft `LiquidBlock`, and `BucketItem`. Both fluids belong to the same fluid type. The bucket contains 1,000 mB via normal NeoForge bucket support, stacks to one, and returns an empty bucket normally. Fluid placement, source pickup and flowing physics use the platform implementation.

The fluid is an animated olive green/brown, drawn translucently with alpha `0xDF` (about 87.5% opacity). It supports swimming, drowning, pushing and extinguishing; it does not hydrate crops. Density is 1,100, viscosity 1,200. Flow uses water-like five-tick updates, slope search distance four and level decrease one. No spontaneous conversion of adjacent flows into source blocks is allowed. No infection/damage effects or fluid mixing chemistry are added.

### Persistent migration contract

The **world block ID is `crimeadditions:sewage` for every level**. `crimeadditions:flowing_sewage` is a fluid registry ID, not a block ID.

| Block state | Resulting fluid state |
|---|---|
| `sewage[level=0]` | Source fluid, amount 8, falling=false |
| `sewage[level=1]` … `sewage[level=7]` | Flowing fluid, amount `8 - level`, falling=false |
| `sewage[level=8]` … `sewage[level=15]` | Flowing fluid, amount 8, falling=true |

`LiquidBlock.LEVEL` accepts all sixteen values. Flowing fluid states additionally expose `level=1..8` and `falling`; the source state exposes `falling`. **Block LEVEL and fluid LEVEL are different encodings.** Vanilla liquid blocks canonicalize any falling block level 8–15 to level 8 when converting through a fluid state. Direct block-state assignment retains its supplied value until ordinary physics changes it.

For the later BlockMigrator change, map `tconstruct:earth_slime_fluid[level=N]` to `crimeadditions:sewage[level=N]` only after validating the old block's serialized property. Never replace every state with the default state, and never infer that a missing/unrecognized level means source. Missing properties should be logged for review. The mapping implementation, old-world inspection, migration scheduling, neighboring fluid behavior, backups and production-world trial are outside this task. Physics may legitimately settle flows after migration; no mod can guarantee arbitrary old fluid geometry remains static once ticked.

CrimeAdditions has no dependency on BlockMigrator or TConstruct. It has no worldgen or infinite-source rule.

## Controlled-mine resources

| Property | Sulfur | Niter |
|---|---|---|
| Base drop | 3–5 `crimeadditions:sulfur` | 2–4 `crimeadditions:niter` |
| Silk Touch | The exact mined ore variant | The exact mined ore variant |
| Fortune | Vanilla `ore_drops` multiplier | Vanilla `ore_drops` multiplier |
| Tool | Stone-tier pickaxe or better | Stone-tier pickaxe or better |
| Stone/deepslate hardness | 3.0 / 4.5 | 3.0 / 4.5 |
| Blast resistance | 3.0 | 3.0 |
| Experience | 0 | 0 |

Fortune III can multiply a roll by up to four: at most 20 sulfur or 16 niter. Explosion decay applies to mineral drops. Pickaxe/tool-tier behavior is enforced by block properties and current Minecraft tool tags. Zero XP avoids creating a repeatable XP source in the regenerating mine. The 3–5 sulfur base roll comes directly from the supplied old KubeJS loot override; that old override did not have a Fortune bonus. Niter's 2–4 base roll is a new Phase 1 balance choice.

No furnace/blasting recipes, ore duplication recipes or natural generation are added. Ores are available in the creative tab/commands for mine configuration.

## Processing and interoperability

Verified directly against installed jars:

- `Mekanism-1.21.1-10.7.19.85.jar`: sulfur item **`mekanism:dust_sulfur`**, tag **`c:dusts/sulfur`**, current crushing recipe fields `input: {count, item}` and `output: {id, count}`.
- `ImmersiveEngineering-1.21.1-12.4.2-194.jar`: **`immersiveengineering:dust_saltpeter`**, tag **`c:dusts/saltpeter`**. IE also supplies sulfur dust in `c:dusts/sulfur`.
- `MoreMekanismProcessing-1.21.1-6.8.jar`: **`moremekanismprocessing:gem_niter`**, **`moremekanismprocessing:dust_niter`**, `c:gems/niter`, `c:dusts/niter`, and ore-processing tags. Its recipe chains are controlled by its own processing-level conditions.

Recipes implemented:

| Route | Availability |
|---|---|
| 1 CrimeAdditions sulfur → 1 Mekanism sulfur dust, Mekanism crusher | Mekanism installed |
| 1 CrimeAdditions niter → 1 CrimeAdditions niter dust, Mekanism crusher | Mekanism installed and MMP absent, avoiding its competing niter crusher recipe |
| 1 CrimeAdditions niter dust → 1 IE saltpeter dust, shapeless | IE installed |

No crafting recipe produces CrimeAdditions niter dust. The former common-dust normalization recipes were removed because their difference ingredients become empty when the tags contain only the owned dust, producing blank JEI entries. CrimeAdditions niter dust remains in both common dust tags and is directly usable in IE tag-based saltpeter recipes. The optional conversion from owned niter dust into IE saltpeter remains. Future chemistry can use `c:dusts/saltpeter`, `c:dusts/niter`, or the owned item deliberately.

Sulfur lumps use `c:gems/sulfur`, not `c:dusts/sulfur`: crushing/conversion remains a distinct step. Mekanism retains ownership of sulfur chemistry. No CrimeAdditions sulfur dust or sulfur chemical is introduced. Without Mekanism, sulfur remains a valid collected resource, but its Mekanism conversion recipes are omitted.

Ores are in `c:ores/<material>`, `c:ores`, and `c:ores_in_ground/stone` or `/deepslate` for both block and item registries. MMP can therefore recognize them automatically. MMP's default machine ore yields may be lower than the intentionally generous C&K mineral drops with Fortune; this mod does not override MMP's recipes or configuration.

The all-jar filename/resource scan also found Nifty sulfur, IP sulfur recovery/fuel, Create legacy-Thermal ore compatibility recipes, and AE2 sulfur ammunition. These are recorded in `compatibility/installed-resource-scan.json`. Nifty's existing sulfur worldgen is not changed; **CrimeAdditions adds none**. Substring search also matched Supplementaries `igniter`, which is unrelated to niter. No additional niter/saltpeter item model was found outside IE/MMP in the supplied jar scan.

The new 1:1 niter/saltpeter bridge is intentional interoperability; the old KubeJS recipe consumed Thermal niter dust plus phytogro. Those old chemistry recipes remain untouched and require explicit later progression work.

## Orange Jumpsuit

Three equipped pieces form one uniform: chest (`prison_jumpsuit`, displayed **Orange Jumpsuit**), legs (**Orange Jumpsuit Pants**) and feet (**Orange Jumpsuit Shoes**, stable ID `orange_jumpsuit_boots`). The material has **zero defense, zero toughness, zero knockback resistance** and zero enchantability. Books/enchantment application are also rejected by the normal support hook. The clothing has no durability component, so it does not wear out during ordinary prison/NPC use.

The client uses a custom close-fitting humanoid layer (0.15-pixel dilation rather than normal armor bulk), 128×64 texture maps over the standard 64×32 UV coordinates, orange cloth, front closure, collar, breast patch/pocket, back inmate marking, matching trousers and brown shoes. The head and hands stay uncovered. Each painted face is fitted individually to its exact UV island; collars and pockets are never copied onto shoulder caps. The torso in the trouser map is transparent to prevent overlapping shirt details. NeoForge copies the original posed model's state/visibility to the replacement model, supporting player and ordinary humanoid equipment rendering. Future uniforms can extend `UniformItem`, register their own material/layers and select their rendering in the client class. Arbitrary NPC mods with their own renderers require their normal equipment-rendering support.

No survival crafting recipes are added for the uniform or sewage bucket: these are server-controlled content available through the creative tab, `/give`, and ordinary empty-bucket sewage pickup. No old prison armor aliases are created.

## Architecture and scope

- `registry/ModBlocks`, `ModItems`, `ModFluids`, `ModEquipment`, `ModCreativeTabs` own separate registration responsibilities.
- `equipment/UniformItem` contains reusable clothing behavior.
- `client/CrimeAdditionsClient` contains only client registrations and rendering.
- `tools/generate_resources.py` reproducibly generates current 1.21.1 JSON models, language, loot, tags and optional recipes. Checked-in resources mean a normal build needs neither Python nor asset generation.
- `src/gametest` contains development-only game tests and an opt-in renderer preview; these files are excluded from the production jar.

No Thermal/TConstruct/CalemiCrime/BlockMigrator dependency. No old aliases. No KubeJS progression rewrite. No reads or writes to the old world were needed. No BlockMigrator files were changed.

## Migration inventories

- `migration/ASHLEYSCRIMEADDITIONS.md` and `.csv`: all **22** distinct referenced Ashley IDs, type, every source location, proposed new ID and recreate/redesign decision.
- `migration/THERMAL-TCONSTRUCT.md` and `thermal-tconstruct-active.csv`: **188** IDs in scripts/data, including item, fluid, recipe serializer, recipe removal and other uses.
- `migration/exported-context.csv`: all **5,096** matching exported IDs, separately identified so they are not mistaken for implementation requirements.
- `migration/references.json`: complete matching source-line snippets.
- `migration/source-manifest.json`: hashes of all **219** supplied KubeJS files and the archive. `kubejs.zip` contained no differing or archive-only files.

The inventories propose future work; none of those proposals silently adds content. CalemiCrime remains external.
