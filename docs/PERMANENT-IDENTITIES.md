# CrimeAdditions permanent identities — 1.0.2

Implemented on 2 October 2026 against Minecraft 1.21.1 / NeoForge 21.1.252. The existing project and built 1.0.1 jar were inspected before implementation. None of the new IDs existed in source or the old jar. The old jar is preserved at `build/content-audit/crimeadditions-1.0.1-before.jar`. No existing functionality was removed. Package auditing confirms all previous classes/resources remain, every previous PNG and recipe is byte-for-byte unchanged, and all existing GameTests pass.

## Registry IDs

All IDs below have the `crimeadditions:` namespace.

| ID | Registry |
|---|---|
| `sulfuride_dust` | Item |
| `money_ink` | Fluid, FluidType, liquid Block |
| `flowing_money_ink` | Fluid |
| `money_ink_bucket` | Item |
| `wet_bill` | Item |
| `dry_unpressed_bill` | Item |
| `counterfeit_money_press` | Item only |
| `pressed_bill` | Item |
| `counterfeit_money` | Item |
| `certus_quartz_ore` | Block and BlockItem |
| `deepslate_certus_quartz_ore` | Block and BlockItem |

Names and models are provided in English. Sulfuride Dust follows sulfur in the creative tab; Certus Ore sits with the ore resources; the six counterfeiting items remain adjacent in their requested order.

## Sulfuride Dust

An ordinary stackable item with an independent pale yellow powder texture. It has no common sulfur-dust tags or sulfur conversion recipe. Existing Mekanism sulfur crushing still produces `mekanism:dust_sulfur`. Sulfuride Dust remains a distinct fictional reagent; the gated production recipe belongs to the later KubeJS port.

## Money Ink

Uses the same DeferredRegister / BaseFlowingFluid architecture as sewage and venom: FluidType, source, flowing variant, ordinary LiquidBlock, and BucketItem with a vanilla bucket remainder and maximum stack size one. Suppliers defer the interdependent item/block registrations.

Density 1100, viscosity 1200, five-tick flow updates, four-block slope search, and one level of decay per block. Standard finite sources, no hydration, no custom contact effect, and zero light emission. The client uses Minecraft's animated water sprites tinted near-black green (`0xF017241E`). Its bucket has a separately drawn native texture. `crimeadditions:money_ink` fluid tag includes source and flowing states; the bucket has the common bucket tags.

No special container behavior: ordinary NeoForge fluid handlers can store and drain 250 mB. Tests cover tank NBT, bucket capability drain/refill, source placement/pickup, Create generic bucket filling, and decoding a native Create filling recipe requiring exactly 250 mB. The Create recipe is development-only.

## Bill stages

`wet_bill` → `dry_unpressed_bill` → `pressed_bill` → `counterfeit_money` are separate plain stackable items. Wet ink appears dark, dry paper is pale with incomplete printing, pressing makes the engraving sharper, and the final counterfeit is green with a small registration imperfection. A fictional central tower seal and abstract currency lines avoid reproducing a real banknote.

The four items have no right-click action, wallet credit, hidden conversion, or custom drying logic. CalemiCrime will supply drying (6,000 ticks); the later scripts will supply filling, pressing and green painting (legacy 512 units). Default tooltips only show the item names.

## Counterfeit Money Press and exact installed IE behavior

Inspected installed **ImmersiveEngineering-1.21.1-12.4.2-194.jar** (SHA-256 `45942985a4a4aebf265b8e22a0c54a96208637471f36f2532ff5d4911322debc`). Bytecode evidence is retained in `build/content-audit` for `IEItems$Molds`, `MetalPressRecipe`, `MetalPressRecipeSerializer`, `MetalPressLogic`, its State, `MetalPressRenderer`, and the JEI Metal Press category. The existing plate/gear mold textures were viewed only as references; they are not shipped.

* IE's native molds are simple items registered with stack size **one**. CrimeAdditions likewise registers a plain Item with `stacksTo(1)` and no durability.
* `MetalPressRecipe.mold` is an **Item**. Its serializer reads `mold` through `BuiltInRegistries.ITEM`, along with `input`, `result`, and `energy`. There is no required mold tag, interface, or IE subclass.
* `MetalPressRecipe.isValidMold(level, stack)` checks whether the loaded recipe index contains `stack.getItem()`. The index refreshes on recipe reload.
* `MetalPressLogic.click` uses that exact validation, installs one item in `State.mold`, and returns the previous mold. Shift-click removes it. The initial shrink of the held stack transfers it into the machine; it is not a per-process consumption.
* The native input capability and process queue consume the **bill input**. Installed `State.mold` remains separate. The renderer draws the installed item using its normal item model. JEI adds the recipe's mold as a **CATALYST** slot.
* The GameTest calls IE's real installation interaction, native recipe lookup and input capability, runs its real processor to produce two pressed bills, checks the installed mold after each completed process, verifies state serialization, and removes the same mold through shift-click. Wrong bill stages and using the mold as process input are rejected. A separate furnace test confirms no smelting shortcut consumes it.

**A loaded native pressing recipe is required before IE accepts the mold.** The production jar intentionally does not contain that progression recipe. This is normal IE behavior; the later KubeJS recipe enables installation automatically, with no Java patch or special integration registry. Until then use `/give crimeadditions:counterfeit_money_press` to inspect the item; opt into the development runtime to test the fixture.

Current schema, demonstrated by `src/gametest/resources/data/crimeadditions/recipe/test_only/counterfeit_press.json`:

```json
{
  "type": "immersiveengineering:metal_press",
  "energy": 2400,
  "input": {"item": "crimeadditions:dry_unpressed_bill"},
  "mold": "crimeadditions:counterfeit_money_press",
  "result": {"id": "crimeadditions:pressed_bill", "count": 1}
}
```

2400 FE is a test value matching the inspected legacy pressing recipe; it is not a shipped progression decision. Tests also exercise IE's serializer by loading this JSON through its recipe manager.

Shift adds a short description and `Machine: Metal Press`, using `block.immersiveengineering.metal_press` when IE is present and an English fallback otherwise. No raw registry IDs appear in normal tooltips.

**TODO — progression decision required** for mold acquisition. No survival crafting recipe was invented.

## Native visual artwork

The 1.0.5 texture correction on 3 October 2026 returns to the workflow used for the earlier refined resources. `tools/export_permanent_items.cjs` exports native pixel grids, preserves the exact vanilla bucket pixels outside its 24-pixel liquid mask, and preserves the vanilla ore stone background outside mineral deposits. The corrected banknote family is drawn from a shared original angled banknote mask; the earlier angled-paper concepts are superseded. `tools/draw_permanent_textures.py` now delegates to that exporter so it cannot restore the rejected artwork. Nearest-neighbor enlargement is used only for review images.

* 16×16: Sulfuride Dust, vanilla-exact Money Ink Bucket, vanilla-backed Certus Ore, and counterfeit mold matching IE's normal resolution.
* 32×32: all four bills share an original angled 25×14 silhouette, placed with 3/4-pixel side margins. Dark wet and pale dry blanks precede an oval portrait, two denomination 7 marks, decorative border and diamond seal. The finished note keeps the same print with eight region-specific green/paper/ink colours.
* Mold: compact steel slab with broad subdued highlights, a wide charcoal rectangular banknote die and a small central impression. The previous framed look was removed. General silhouette and material language follow IE molds; the artwork is independent, with no copied asset or logo.

Final PNGs are under `src/main/resources/assets/crimeadditions/textures/item` and `textures/block`. The native review is `art/permanent-content/native-texture-review.png`. Minecraft renderer screenshot: `run-visual/screenshots/permanent-content.png`. The package audit verifies each texture's final dimensions, binary alpha, and exact correspondence to its source PNG.

## Certus Quartz Ore

Inspected installed **appliedenergistics2-19.2.18.jar**. `AEItemIds.CERTUS_QUARTZ_CRYSTAL` registers `ae2:certus_quartz_crystal`, confirmed again against the live registry and drops in GameTests.

Stone pickaxe or better is required. The stone variant inherits coal-ore hardness/resistance; the deepslate variant uses deepslate coal ore. Both retain the 1.0.23 mining policy: ordinary mining drops 2–5 AE2 Certus Quartz Dust and has a 5% chance of an additional 1–4 AE2 Certus Quartz Crystals. Fortune I/II/III adds a uniform quantity bonus of 0–1/0–2/0–3 to each material and raises the crystal chance to 10%/15%/20%. Explosion decay applies to material drops. Silk Touch returns exactly the matching ore block, with no dust or crystals, and takes precedence over Fortune. Normal mining yields 2–5 XP; vanilla enchantment effects suppress XP with Silk Touch. Common ore/stone-host tags and correct pickaxe/tool tags are supplied.

AE2 owns the materials. Separate dust and crystal pools use NeoForge's per-pool `mod_loaded` condition so their item references are skipped before decoding when AE2 is absent. The independent Silk Touch pool always loads. Without AE2, ordinary/Fortune mining drops no substitute material; Silk Touch remains usable. Neither variant has configured features, placed features, biome modifiers or natural generation; both are for controlled mines.

## Future migration mappings

These are documentation only. BlockMigrator, saved legacy worlds, inventories and KubeJS scripts were not modified.

| Old identity | New identity | Scope |
|---|---|---|
| `thermal:sulfur_dust` | `crimeadditions:sulfuride_dust` | **Only** stacks/recipes positively identified as legacy Sulfuride semantics. No blanket mapping. |
| `ashleyscrimeadditions:money_ink_fluid` | `crimeadditions:money_ink` | Fluid stacks: preserve amount and applicable data. |
| `ashleyscrimeadditions:money_ink_flowing` | `crimeadditions:flowing_money_ink` | Flowing fluid identity; confirmed in the legacy ModFluid registration. Preserve flow/falling data if migrating world fluid. |
| `ashleyscrimeadditions:money_ink` | `crimeadditions:money_ink` | Liquid block registry identity; confirmed in legacy ModFluid registration. Future world-fluid migration only. |
| `ashleyscrimeadditions:money_ink_bucket` | `crimeadditions:money_ink_bucket` | Bucket inventories; confirmed in legacy ItemInit registration. |
| `ashleyscrimeadditions:wet_bill` | `crimeadditions:wet_bill` | Item stacks. |
| `ashleyscrimeadditions:dry_unpressed_bill` | `crimeadditions:dry_unpressed_bill` | Item stacks. |
| `ashleyscrimeadditions:counterfeit_money_press` | `crimeadditions:counterfeit_money_press` | Item stacks **and installed IE mold state**. |
| `ashleyscrimeadditions:pressed_bill` | `crimeadditions:pressed_bill` | Item stacks. |
| `ashleyscrimeadditions:counterfeit_money` | `crimeadditions:counterfeit_money` | Physical items; preserve count/components, no wallet conversion. |
| `ae2:quartz_ore` | `crimeadditions:certus_quartz_ore` | Future controlled-mine block/refill configuration and ore BlockItem migration. The deepslate variant is available as `crimeadditions:deepslate_certus_quartz_ore`. |

The source, flowing and liquid-block names were confirmed in the actual legacy `com.ashley.ashleyscrimeadditions.fluid.ModFluid` bytecode. Exact serialized fluid/block-state data must still be audited before applying world-fluid mappings. Names alone are not enough to migrate levels or falling states safely.

## Intentionally deferred

All production recipes for Sulfuride, Money Ink mixing, paper filling, 6,000-tick drying, IE pressing, green chemical painting, and mold acquisition. All CEconomy redemption, balance/wallet credit, real-money crafting and right-click conversion. No counterfeit press block, GUI, FE machine, drying machine, AE2 material substitute, CalemiCrime drug content, or migration alias was added.

Only two development fixture recipes exist under `src/gametest/resources`: native IE pressing and native Create 250 mB filling. They are conditionally loaded when their mods are present and excluded from the release jar.

## Validation and artifact

* **42/42 GameTests pass** with the default development Mekanism runtime, retaining all 37 pre-existing tests.
* **42/42 pass** with installed IE 12.4.2, Create 6.0.10, AE2 19.2.18, Mekanism 10.7.19.85, More Mekanism Processing 6.8 and GuideME 21.1.19. These are opt-in development dependencies, not shipped libraries or mandatory production dependencies.
* Gradle **build** and **runData** succeed. As in the existing project, production JSON is checked in; native `runData` has no registered data providers. `tools/generate_permanent_content.py` deterministically regenerates the new content JSON, including current conditional loot syntax.
* Client smoke passes all item models/translations and still/flowing ink atlas sprites, with an actual renderer screenshot. No world is opened by this preview. In-world Create tank rendering and a full production modpack multiplayer session were not exercised.
* `tools/check_permanent_content.py` passes release exclusion, no worldgen/deepslate, resource preservation, recipe preservation, JSON validity, Sulfuride tag isolation, conditional AE2 loot, and native texture/model/localization checks.

Logs: `validation/permanent-standalone.log`, `permanent-compat.log`, `permanent-build-data-standalone.log`, `permanent-client.log`, and `permanent-package-audit.json`.

```powershell
$env:GRADLE_USER_HOME = "$PWD/.gradle-user"
./gradlew.bat build runData --offline --no-daemon -x createMinecraftArtifacts
./gradlew.bat runGameTestServer -PpermanentContentChecks --offline --no-daemon -x createMinecraftArtifacts
./gradlew.bat runGameTestServer -PpermanentContentChecks '-PcompatModsDir=C:/path/to/installed/mods' --offline --no-daemon -x createMinecraftArtifacts
./gradlew.bat runClient -PpermanentVisualSmoke=true --offline --no-daemon -x createMinecraftArtifacts -x downloadAssets
```

The exclusions reuse already-built Minecraft artifacts/assets; CrimeAdditions compilation, resources, tests and packaging still execute. This Windows environment required an unsandboxed Gradle process for Java to read cached archives. Dedicated baseline/compatibility GameTest directories avoid mixing optional-mod save attachments.

Current release jar: `build/libs/crimeadditions-1.0.5.jar`. Gameplay validations above are retained from 1.0.2; 1.0.5 changes artwork/export tooling and version metadata only. Its build and Minecraft renderer verification are recorded in `validation/permanent-texture-redo-client.log`. Package validation additionally checks every protected vanilla bucket and ore-background pixel. Exact size and SHA-256 are recorded in `validation/permanent-package-audit.json`.
