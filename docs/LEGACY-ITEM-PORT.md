# Forge 1.18 item port

Reference: `C:/Users/Ashley/Desktop/Modding/Forge/1.18/AshleysCrimeAdditions`.

The NeoForge mod now registers ground up kush, rolling papers, thin blunt, blunt,
weed brownie, crushed psilocybin piece, opium resin, opium crystal, powdered opium,
ketamine hydrochloride, and the superheated opium bucket. Models use the existing
textures without changing their artwork. All items appear in the creative tab.

Blunts take two seconds to consume, use the bow animation, and apply High, Hunger,
and Haste II. Thin blunts give 80 seconds of High/Haste and 40 seconds of Hunger;
regular blunts give 240 seconds of High/Haste and 60 seconds of Hunger. The use and
High/Haste durations are configurable in `crimeadditions-drugs-server.toml`.
Effects and consumption are handled on the server. Creative players retain their
stack. High retains the vanilla invert shader and cannot be cured by milk or honey.
The client clears only the shader it owns and respects an existing post effect.

Brownies preserve nutrition 4, saturation modifier 2, and a 50% chance of ten
seconds of Hunger. Ketamine retains the Forge stack limit of 16. The other listed
materials are ordinary crafting ingredients, as in the reference.

`crimeadditions:superheated_opium` and `crimeadditions:flowing_superheated_opium`
form a placeable/pickupable fluid family with a standard bucket capability. The
fluid retains the reference's brown water textures, density 3000, viscosity 6000,
slope distance 2, and level decrease 2. Contact ignites non-immune entities for five
seconds and multiplies velocity by (0.3, 0.7, 0.3). Shallow fluid affects entities
only below its surface.

With Mekanism installed, `crimeadditions:murky_superheated_opium` and
`crimeadditions:purified_opium` register in its chemical registry, using the Forge
colors 0xA8580D and 0x4B0082. Optional loading remains guarded, so Mekanism is not
required. No production recipes were present in the reference mod resources;
production progression remains with the pack's KubeJS recipes.

The money models use `minecraft:item/generated` and reference their existing
`textures/item/*.png` artwork directly in every view. No GUI texture folder or
separate-transform models are required.

Validation: `LegacyItemTests` checks effects, consumption, creative behavior,
brownie values, ketamine stacks, opium contact/pickup, and optional chemicals.
`tools/check_legacy_items.py` checks packaged assets and money item texture routes.

Verified on 2026-10-03: release build succeeded; all 55 GameTests passed both with
Mekanism and with `-PwithoutMekanism`; the packaged legacy asset audit passed.
Logs are in `build/legacy-port-gametest.log` and `build/legacy-port-no-mekanism.log`.
The older permanent-content audit stops on a pre-existing change to
`venom_bucket.png` relative to its 1.0.1 snapshot. The High shader compiles but
has not been checked in an interactive client session.
