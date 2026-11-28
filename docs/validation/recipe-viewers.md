# Optional recipe viewers and refined items

JEI 19.57.0.450 loads by default in development. EMI 1.1.24+1.21.1+neoforge is compiled against only and loads in development with `-PwithEmi`. Neither viewer is a required production dependency or bundled in the release jar.

Successful client smoke configurations:

- Default JEI: `runClient -PgrowerVisualSmoke=true`
- EMI only: `runClient -PgrowerVisualSmoke=true -PwithEmi -PwithoutJei`
- Both: `runClient -PgrowerVisualSmoke=true -PwithEmi`
- Neither: `runClient -PgrowerVisualSmoke=true -PwithoutJei`

The development-only EMI fixture exercises plugin registration against a recipe manager containing returned and consumed plant recipes. It checks catalysts, Water and Phyto-Gro amounts, harvest counts/probabilities, variable-yield recipe-tree handling and widget construction. These smoke checks run without opening a world; they do not exercise live recipe searching or transfer in a saved game.

Release archive inspection confirms both optional adapters are included, with no viewer/Mekanism classes, nested libraries, test helpers or required viewer dependency metadata.

`refined-item-sprites.png` enlarges the actual native 16×16 exports using nearest-neighbor sampling for inspection. Production PNGs have only alpha 0 or 255. Apatite uses a compact mineral-chunk silhouette; dust is a blue powder pile; Phyto-Gro is green fertilizer powder.

Thermal reference sprites were inspected from the official Thermal Core 1.20.x repository:
https://github.com/CoFH/ThermalCore/tree/1.20.x/src/main/resources/assets/thermal/textures/item

The reference images are under `art/reference/thermal-1.18.2/*-1.20.png` and displayed in `thermal-grower-item-reference.png`; the three production sprites are drawn independently in `tools/export_refined_items.cjs`.

