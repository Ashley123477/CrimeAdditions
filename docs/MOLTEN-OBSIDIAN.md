# Molten obsidian

`crimeadditions:molten_obsidian` and `crimeadditions:flowing_molten_obsidian` are standard NeoForge source/flowing fluids with a placeable liquid block. `crimeadditions:molten_obsidian_bucket` is available in the CrimeAdditions creative tab and supports normal bucket pickup, placement, dispenser behavior, and machine fluid capabilities (1000 mB).

The consistency is a gameplay approximation of a silica-rich melt. [USGS describes obsidian as glass formed from highly viscous rhyolite lava](https://www.usgs.gov/observatories/yvo/news/yellowstones-tool-making-lava-flows). Temperature and composition strongly affect real melt viscosity; the registered values are representative gameplay settings, not laboratory measurements.

- Thick, sluggish flow: 40 ticks per fluid update and a decrease of two levels per horizontal block. A source on a flat solid floor reaches three blocks sideways. Falling cascades can extend the footprint farther at lower elevations, following normal Minecraft fluid rules.
- Heavy resistance: living entities retain 35% of their existing horizontal velocity before normal fluid movement runs. This makes it feel sticky, without immobilizing the player. Vertical escape and swimming remain available; deep pools can drown entities.
- No solid collision: you can wade through shallow flows, but touching the melt causes vanilla lava damage and ignition. Fire immunity and fire resistance follow vanilla damage handling. Heat only applies below the actual fluid surface.
- Opaque animated melt using Minecraft obsidian's actual black and muted-purple pixels, gently rippling for the still texture and scrolling downward for the flowing texture. The bucket uses the same five-color obsidian palette. Both the fluid type and placed block emit light level 10.
- Density 2400, viscosity 100000000, temperature 1400 K, and motion scale 0.002. Fluid metadata is separate from the explicit entity drag and flow timing.
- No infinite sources, extinguishing, crop hydration, or automatic cooling/solidification.
- The bucket is fire resistant, stacks to one, returns an empty bucket when drained, and is included in `c:buckets`. Both fluid variants are included in `c:molten_obsidian`.

Textures can be rebuilt with `tools/export_molten_obsidian.cjs` using the bundled Node runtime and Sharp. Development GameTests cover bucket/machine round trips, empty collision, heavy drag with vertical escape, slow flat spread, falling flow, finite sources, and contact burning. The larger `molten_obsidian_test` structure keeps the flow arena inside its test boundary.

Validation on 2026-10-03: the build passed and all 52 required GameTests passed, including the four molten obsidian tests. The built `crimeadditions-1.0.5.jar` contains the fluid block class and all new models, textures, animation metadata, and the fluid tag. The bucket sprite was visually inspected; in-world client rendering was not separately verified.
