# Banknote texture redraw — 1.0.5

The four bills were redrawn from scratch directly at **32×32**, independently of the rejected 16×16 sprites. Each uses the same **25×14 angled silhouette** at bounds `(3,8)-(28,22)`, with 3-pixel left and 4-pixel right transparent margins. A shallow upward angle, stepped edges, thin lower paper shadow, irregular highlights and turned corner give the banknote a physical item presentation. Individual native pixel clusters define the printing and material variation. No larger source, downscaling, antialiasing, blur or pixelisation filter is used.

| Texture | Native size | Material and production state |
|---|---|---|
| Wet Bill | 32×32 | Blank grey-green/black soaked substrate; connected dark damp patches and small bright hard reflections. No portrait, denomination or printed frame. |
| Dry Unpressed Bill | 32×32 | Identical note outline, pale off-white/cream paper, subtle dry creases and edge shading; no moisture reflections or currency artwork. |
| Pressed Bill | 32×32 | Same note with stepped decorative frame, seven-by-eight oval portrait containing head/neck/shoulders, two three-pixel-wide denomination 7 glyphs, diamond seal and short printed lines. Cream stock, dark grey ink and subdued grey-green accents. |
| Counterfeit Money | 32×32 | Exact same geometry and printed motif positions; eight region-specific colours distinguish pale paper highlights, medium/light green stock, dark green-black ink and seal accent. This is a palette redesign by region, not a uniform green tint. |

The mold remains a separate **16×16** IE-style steel slab; this request changes only the four bills. Its original rectangular bill recess and independently drawn metal bevels are preserved.

Source: `tools/export_permanent_items.cjs`. Production PNGs are under `src/main/resources/assets/crimeadditions/textures/item/`.

Review outputs are generated only from the final native PNGs:

- `art/permanent-content/banknote-native-review.png`: all four at actual 32×32.
- `art/permanent-content/banknote-stage-progression.png`: all four side by side, each enlarged to 512×512 with nearest neighbour, plus native-size copies.
- `art/permanent-content/{wet_bill,dry_unpressed_bill,pressed_bill,counterfeit_money}-512-preview.png`: separate transparent 512×512 examination previews.
- `run-visual/screenshots/permanent-content.png`: actual Minecraft item renderer.

The package audit checks native dimensions, binary alpha, exact shared silhouette, required occupancy and identical dark print positions between Pressed and Counterfeit. Gameplay and registry behavior remain unchanged.
