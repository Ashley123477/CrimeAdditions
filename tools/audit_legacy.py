"""Read-only legacy KubeJS audit; writes reports only inside this project."""
from pathlib import Path
from collections import defaultdict
import argparse, csv, hashlib, json, re, zipfile

parser = argparse.ArgumentParser()
parser.add_argument('kubejs', type=Path)
args = parser.parse_args()
root = args.kubejs.resolve()
out = Path(__file__).resolve().parents[1] / 'docs/migration'
out.mkdir(parents=True, exist_ok=True)
pattern = re.compile(r'(?:ashleyscrimeadditions|thermal[a-z_]*|tconstruct):[a-z0-9_./-]+')
active, exported = defaultdict(list), defaultdict(set)
manifest = []
api_calls = []
for path in sorted(root.rglob('*')):
    if not path.is_file(): continue
    rel = path.relative_to(root).as_posix()
    blob = path.read_bytes()
    manifest.append({'path': rel, 'sha256': hashlib.sha256(blob).hexdigest(), 'bytes': len(blob)})
    if path.suffix.lower() not in ('.js','.json','.txt','.snbt','.json5','.toml','.cfg','.properties'): continue
    text = blob.decode('utf-8-sig', errors='replace')
    if rel.startswith('exported/'):
        for match in pattern.finditer(text): exported[match[0]].add(rel)
        continue
    for line_no, line in enumerate(text.splitlines(), 1):
        if re.search(r'event\.recipes\.thermal\.|mod\s*:\s*[\'"](?:thermal|tconstruct)', line):
            api_calls.append({'file': rel, 'line': line_no, 'text': line.strip()})
        for id in sorted(set(pattern.findall(line))):
            active[id].append({'file': rel, 'line': line_no, 'text': line.strip()})

def write_csv(name, fields, rows):
    with (out/name).open('w', newline='', encoding='utf-8') as f:
        writer=csv.DictWriter(f,fieldnames=fields); writer.writeheader(); writer.writerows(rows)

def refs(id):
    grouped=defaultdict(list)
    for r in active[id]: grouped[r['file']].append(str(r['line']))
    return '; '.join(f'{f}:{",".join(lines)}' for f,lines in sorted(grouped.items()))

decisions = {
 'blank_keycard': ('item','blank_keycard','Redesign','Keep supporting ingredient; define access-control ownership before recreating functional cards.'),
 'blunt': ('item','blunt','Redesign','Coordinate consumable effects with external CalemiCrime.'),
 'thin_blunt': ('item','thin_blunt','Redesign','Keep separate small-consumption tier only if progression still needs it.'),
 'counterfeit_money': ('item','counterfeit_money','Redesign','Coordinate validation, value and redemption with economy system.'),
 'counterfeit_money_press': ('item (IE press mold)','counterfeit_money_press','Recreate','Supporting mold; preserve distinct identity after auditing current IE metal press format.'),
 'crushed_psilocybin_piece': ('item','crushed_psilocybin_piece','Recreate','Supporting intermediate for CalemiCrime; no independent drug system.'),
 'dry_unpressed_bill': ('item','dry_unpressed_bill','Recreate','Counterfeit process intermediate; check missing drying stage.'),
 'ground_up_kush': ('item','ground_up_kush','Recreate','Supporting processing ingredient; CalemiCrime retains crop/gameplay ownership.'),
 'hydrochloric_acid': ('Mekanism gas (old chemical registry)','hydrochloric_acid','Redesign','Audit overlap with Mekanism hydrogen chloride; proposed ID is reserved only if distinct chemistry is justified.'),
 'hydrochloric_acid_fluid': ('fluid','hydrochloric_acid','Redesign','Evaluate Mekanism fluid/chemical equivalence before retaining a custom acid.'),
 'ketamine_hydrochloride': ('item','ketamine_hydrochloride','Recreate','Supporting CalemiCrime ketamine intermediate.'),
 'money_ink_fluid': ('fluid','money_ink','Recreate','Permanent counterfeit-ink ingredient; add source/flow/bucket only in a later phase.'),
 'murky_superheated_opium': ('Mekanism gas (old chemical registry)','murky_superheated_opium','Redesign','Old rotary/chemical-infusing chain requires current unified chemical API review.'),
 'opium_crystal': ('item','opium_crystal','Redesign','Retain intermediate only after revising old chemical crystallization chain.'),
 'opium_resin': ('item','opium_resin','Redesign','Old Thermal centrifuge extraction needs a new processing route.'),
 'powdered_opium': ('item','powdered_opium','Recreate','Common crushing output feeding external CalemiCrime recipes.'),
 'pressed_bill': ('item','pressed_bill','Recreate','IE press output feeding Mekanism pigment painting.'),
 'purified_opium': ('Mekanism gas (old chemical registry)','purified_opium','Redesign','Review chemical identity, amounts and crystallization together.'),
 'rolling_papers': ('item','rolling_papers','Recreate','Supporting paper ingredient; audit Create Addition rolling input.'),
 'superheated_opium_fluid': ('fluid','superheated_opium','Redesign','Coordinate fluid/gas conversion with current Mekanism.'),
 'weed_brownie': ('item (food)','weed_brownie','Redesign','Coordinate food effects with CalemiCrime instead of absorbing its system.'),
 'wet_bill': ('item','wet_bill','Recreate','Ink-filling output; supplied scripts do not provide the complete drying chain.'),
}
old_ids=sorted(id for id in active.keys() | exported.keys() if id.startswith('ashleyscrimeadditions:'))
rows=[]
for id in old_ids:
    name=id.split(':')[1]
    kind,new,decision,note=decisions.get(name,('Unresolved',''+name,'Redesign','Requires direct registry inspection.'))
    rows.append({'old_id':id,'old_type':kind,'kubejs_uses':refs(id) or 'Export only: '+ '; '.join(sorted(exported[id])),
                 'likely_new_id':'crimeadditions:'+new,'decision':decision,'notes':note})
write_csv('ashleyscrimeadditions.csv', list(rows[0]), rows)
header = f'''# Old Ashley's Crime Additions dependency inventory

Read-only audit of `{root}`. **{len(old_ids)} distinct IDs** referenced across all supplied text scripts/data/exports. The matching `kubejs.zip` is checked separately below. Old types are corroborated by the old mod's language/registry definitions and the recipe item/fluid/gas fields, not guessed from the new mod.

Every proposed ID below is provisional. None is registered or aliased by Phase 1. “Recreate” means a future supporting ingredient, not approval to copy its old recipe. “Redesign” requires ownership/progression review. No referenced ID is silently retired. CalemiCrime remains an external mod.

Only `blank_keycard` is referenced by these scripts: colored, prison, police and donor keycards exist in the old jar but are **not** supplied KubeJS dependencies. The requested new uniform IDs are a separate Phase 1 design; no old clothing aliases are installed.

| Old ID | Old type | KubeJS uses (file:line) | Likely new ID | Decision | Reason |
|---|---|---|---|---|---|
'''
for r in rows:
    header+='| '+' | '.join(r[k] for k in rows[0])+' |\n'
header+='''
## Workflow dependencies to resolve later

- Counterfeiting: money ink → wet bill; dry unpressed bill → IE mold/press → pressed bill → Mekanism green pigment → counterfeit money. Wet-to-dry stage is not established by these supplied custom recipes; inspect old mod recipes before choosing its replacement.
- Cannabis: CalemiCrime kush → ground material → thin/full blunts or confectionery brownie; keep CalemiCrime gameplay separate.
- Ketamine and mushrooms: supporting intermediates feed CalemiCrime ketamine and ergotamine.
- Opium: old Thermal centrifuge, Create heated mixing, Mekanism rotary/chemical infusing/crystallization, and three alternative crushing machines form one chain requiring coordinated redesign.
- Acid: old custom acid combines Mekanism hydrogen chloride and sulfuric acid. Do not assume a namespace replacement is chemically or mechanically equivalent.

Complete source snippets are in `references.json`; CSV is provided for migration planning. This inventory concerns game recipes only.
'''
(out/'ASHLEYSCRIMEADDITIONS.md').write_text(header,encoding='utf-8')

def classification(id):
    records=active[id]
    roles=set()
    for r in records:
        s=r['text']
        if re.search(r'[\'"]?type[\'"]?\s*:\s*[\'"]'+re.escape(id)+r'[\'"]',s): roles.add('recipe serializer')
        if 'event.remove' in s: roles.add('recipe removal/filter')
        if re.search(r'[\'"](?:fluid|name)[\'"]\s*:\s*[\'"]'+re.escape(id),s) or 'Fluid.of(\''+id in s or r['file'].endswith('FluidTags.js'): roles.add('fluid')
        if re.search(r'[\'"]item[\'"]\s*:\s*[\'"]'+re.escape(id),s) or 'event.shapeless' in s or 'MechanicalCrafting' in s or 'event.shaped' in s: roles.add('item/block ingredient or result')
        if 'RightClickEvents' in r['file']: roles.add('item interaction')
        if 'CaveSystemBreaking' in r['file']: roles.add('mine block rule')
        if '/data_models/' in r['file']: roles.add('Hostile Networks data model')
        if 'darkauction' in r['file']: roles.add('auction data')
    return ', '.join(sorted(roles)) or 'data/tag reference'

def future(id):
    name=id.split(':')[1]
    if id.startswith('tconstruct:'):
        if name in ('earth_slime_fluid','earth_slime','flowing_earth_slime'):
            return 'Sewage world replacement only where confirmed; map block LEVEL to crimeadditions:sewage. Do not recreate slime items.'
        if 'manyullyn' in name: return 'Redesign high-tier gate with current technology stack; no Manyullyn recreation.'
        if name in ('melting','casting_table','casting_basin') or name.startswith('smeltery/'):
            return 'Redesign machine recipe using Create/Mekanism/IE; obsolete removal entries may be retired.'
        return 'Retire TConstruct-only content/hooks; redesign any remaining progression consumer. No new content approved.'
    if re.search(r'(^|_)(sulfur|niter)(_|$)',name) and not '/' in name:
        return 'Approved CrimeAdditions ores/resources; sulfur dust remains Mekanism, niter dust interoperates with saltpeter.'
    if any(x in name for x in ('oil','fuel','bitumen','tar')): return 'Audit Immersive Petroleum refinery outputs and Create/Mekanism consumers; no duplicate fluid approved.'
    if any(x in name for x in ('latex','rubber','hazmat')): return 'Redesign polymer/cloth chain against installed mods; CrimeAdditions ownership undecided.'
    if any(x in name for x in ('apatite','phytogro')): return 'Audit fertilizer/agriculture chain; IE fertilizer is a candidate, not an automatic replacement.'
    if any(x in name for x in ('electrum','invar','signalum','lumium','enderium','rose_gold')): return 'Audit alloy availability/tags and crafting gate balance before choosing a replacement.'
    if any(x in name for x in ('tea','eggplant','seed','crop','food','stew','soup')): return 'Audit current crop/food ownership; rewrite conversions and consumers.'
    return 'Redesign remaining progression consumer or retire obsolete removal; no Thermal recreation approved.'

thermal_ids=sorted(id for id in active if not id.startswith('ashleyscrimeadditions:'))
trows=[{'old_id':id,'use_type':classification(id),'kubejs_uses':refs(id),'future_action':future(id)} for id in thermal_ids]
write_csv('thermal-tconstruct-active.csv',list(trows[0]),trows)
table='''# Thermal / TConstruct progression dependency inventory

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
'''
for r in trows: table+='| '+' | '.join(r.values())+' |\n'
table+='\n## Non-literal API / mod-wide references\n\n'
for r in api_calls: table+=f'- `{r["file"]}:{r["line"]}`: `{r["text"]}`\n'
table+=f'''
## Exported registry context

The exported snapshot contains **{len(exported)} distinct matching IDs**, mostly registry/tag/recipe exports rather than custom progression dependencies. `exported-context.csv` inventories all of them separately with file locations. Do not implement thousands of export-only records. The sewage world mapping is required by the user; the old world itself was not scanned.

Literal scans also cover comments and disabled lines, so references are evidence to review, not proof that every old recipe executed successfully. Dynamic `event.recipes.thermal.*` and mod-wide filters are recorded above. Source paths are relative to the supplied KubeJS root.
'''
(out/'THERMAL-TCONSTRUCT.md').write_text(table,encoding='utf-8')
write_csv('exported-context.csv',['old_id','export_files','custom_reference','decision'],[
    {'old_id':id,'export_files':'; '.join(sorted(files)),'custom_reference':id in active,
     'decision':'See active inventory' if id in active else 'Export context only; no recreation approved'} for id,files in sorted(exported.items())])
(out/'references.json').write_text(json.dumps(dict(sorted(active.items())),indent=2)+'\n',encoding='utf-8')
archive=root.parent/'kubejs.zip'
archive_status={}
if archive.exists():
    with zipfile.ZipFile(archive) as z:
        differences=[]; missing=[]
        for n in z.namelist():
            if n.endswith('/'): continue
            rel=n.removeprefix('kubejs/'); p=root/rel
            if not p.exists(): missing.append(rel)
            elif p.read_bytes()!=z.read(n): differences.append(rel)
    archive_status={'path':str(archive),'sha256':hashlib.sha256(archive.read_bytes()).hexdigest(),'different_files':differences,'archive_only_files':missing}
(out/'source-manifest.json').write_text(json.dumps({'root':str(root),'archive':archive_status,'files':manifest},indent=2)+'\n',encoding='utf-8')
print(f'Audited {len(manifest)} files: {len(old_ids)} Ashley IDs, {len(thermal_ids)} active Thermal/TConstruct IDs, {len(exported)} export IDs.')
