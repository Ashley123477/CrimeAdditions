# Old Ashley's Crime Additions dependency inventory

Read-only audit of `C:\Users\Ashley\Desktop\Modding\C&KOrganizedCrime Workspace\Server Files 1.18.2\kubejs`. **22 distinct IDs** referenced across all supplied text scripts/data/exports. The matching `kubejs.zip` is checked separately below. Old types are corroborated by the old mod's language/registry definitions and the recipe item/fluid/gas fields, not guessed from the new mod.

Every proposed ID below is provisional. None is registered or aliased by Phase 1. “Recreate” means a future supporting ingredient, not approval to copy its old recipe. “Redesign” requires ownership/progression review. No referenced ID is silently retired. CalemiCrime remains an external mod.

Only `blank_keycard` is referenced by these scripts: colored, prison, police and donor keycards exist in the old jar but are **not** supplied KubeJS dependencies. The requested new uniform IDs are a separate Phase 1 design; no old clothing aliases are installed.

| Old ID | Old type | KubeJS uses (file:line) | Likely new ID | Decision | Reason |
|---|---|---|---|---|---|
| ashleyscrimeadditions:blank_keycard | item | server_scripts/RecipeAddition.js:102 | crimeadditions:blank_keycard | Redesign | Keep supporting ingredient; define access-control ownership before recreating functional cards. |
| ashleyscrimeadditions:blunt | item | server_scripts/RecipeAddition.js:101 | crimeadditions:blunt | Redesign | Coordinate consumable effects with external CalemiCrime. |
| ashleyscrimeadditions:counterfeit_money | item | server_scripts/RecipeAddition.js:245 | crimeadditions:counterfeit_money | Redesign | Coordinate validation, value and redemption with economy system. |
| ashleyscrimeadditions:counterfeit_money_press | item (IE press mold) | server_scripts/RecipeAddition.js:229 | crimeadditions:counterfeit_money_press | Recreate | Supporting mold; preserve distinct identity after auditing current IE metal press format. |
| ashleyscrimeadditions:crushed_psilocybin_piece | item | server_scripts/RecipeAddition.js:135,169 | crimeadditions:crushed_psilocybin_piece | Recreate | Supporting intermediate for CalemiCrime; no independent drug system. |
| ashleyscrimeadditions:dry_unpressed_bill | item | server_scripts/RecipeAddition.js:229 | crimeadditions:dry_unpressed_bill | Recreate | Counterfeit process intermediate; check missing drying stage. |
| ashleyscrimeadditions:ground_up_kush | item | server_scripts/RecipeAddition.js:100,101,103,163 | crimeadditions:ground_up_kush | Recreate | Supporting processing ingredient; CalemiCrime retains crop/gameplay ownership. |
| ashleyscrimeadditions:hydrochloric_acid | Mekanism gas (old chemical registry) | server_scripts/RecipeAddition.js:239,241 | crimeadditions:hydrochloric_acid | Redesign | Audit overlap with Mekanism hydrogen chloride; proposed ID is reserved only if distinct chemistry is justified. |
| ashleyscrimeadditions:hydrochloric_acid_fluid | fluid | server_scripts/RecipeAddition.js:150,239 | crimeadditions:hydrochloric_acid | Redesign | Evaluate Mekanism fluid/chemical equivalence before retaining a custom acid. |
| ashleyscrimeadditions:ketamine_hydrochloride | item | server_scripts/RecipeAddition.js:140,141 | crimeadditions:ketamine_hydrochloride | Recreate | Supporting CalemiCrime ketamine intermediate. |
| ashleyscrimeadditions:money_ink_fluid | fluid | server_scripts/RecipeAddition.js:104,131 | crimeadditions:money_ink | Recreate | Permanent counterfeit-ink ingredient; add source/flow/bucket only in a later phase. |
| ashleyscrimeadditions:murky_superheated_opium | Mekanism gas (old chemical registry) | server_scripts/RecipeAddition.js:240,242 | crimeadditions:murky_superheated_opium | Redesign | Old rotary/chemical-infusing chain requires current unified chemical API review. |
| ashleyscrimeadditions:opium_crystal | item | server_scripts/RecipeAddition.js:170,243,244,268 | crimeadditions:opium_crystal | Redesign | Retain intermediate only after revising old chemical crystallization chain. |
| ashleyscrimeadditions:opium_resin | item | server_scripts/RecipeAddition.js:154,263 | crimeadditions:opium_resin | Redesign | Old Thermal centrifuge extraction needs a new processing route. |
| ashleyscrimeadditions:powdered_opium | item | server_scripts/RecipeAddition.js:155,170,243,268 | crimeadditions:powdered_opium | Recreate | Common crushing output feeding external CalemiCrime recipes. |
| ashleyscrimeadditions:pressed_bill | item | server_scripts/RecipeAddition.js:229,245 | crimeadditions:pressed_bill | Recreate | IE press output feeding Mekanism pigment painting. |
| ashleyscrimeadditions:purified_opium | Mekanism gas (old chemical registry) | server_scripts/RecipeAddition.js:242,244 | crimeadditions:purified_opium | Redesign | Review chemical identity, amounts and crystallization together. |
| ashleyscrimeadditions:rolling_papers | item | server_scripts/RecipeAddition.js:100,101,205 | crimeadditions:rolling_papers | Recreate | Supporting paper ingredient; audit Create Addition rolling input. |
| ashleyscrimeadditions:superheated_opium_fluid | fluid | server_scripts/RecipeAddition.js:154,240 | crimeadditions:superheated_opium | Redesign | Coordinate fluid/gas conversion with current Mekanism. |
| ashleyscrimeadditions:thin_blunt | item | server_scripts/RecipeAddition.js:100 | crimeadditions:thin_blunt | Redesign | Keep separate small-consumption tier only if progression still needs it. |
| ashleyscrimeadditions:weed_brownie | item (food) | server_scripts/RecipeAddition.js:103 | crimeadditions:weed_brownie | Redesign | Coordinate food effects with CalemiCrime instead of absorbing its system. |
| ashleyscrimeadditions:wet_bill | item | server_scripts/RecipeAddition.js:104 | crimeadditions:wet_bill | Recreate | Ink-filling output; supplied scripts do not provide the complete drying chain. |

## Workflow dependencies to resolve later

- Counterfeiting: money ink → wet bill; dry unpressed bill → IE mold/press → pressed bill → Mekanism green pigment → counterfeit money. Wet-to-dry stage is not established by these supplied custom recipes; inspect old mod recipes before choosing its replacement.
- Cannabis: CalemiCrime kush → ground material → thin/full blunts or confectionery brownie; keep CalemiCrime gameplay separate.
- Ketamine and mushrooms: supporting intermediates feed CalemiCrime ketamine and ergotamine.
- Opium: old Thermal centrifuge, Create heated mixing, Mekanism rotary/chemical infusing/crystallization, and three alternative crushing machines form one chain requiring coordinated redesign.
- Acid: old custom acid combines Mekanism hydrogen chloride and sulfuric acid. Do not assume a namespace replacement is chemically or mechanically equivalent.

Complete source snippets are in `references.json`; CSV is provided for migration planning. This inventory concerns game recipes only.
