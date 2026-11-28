"""Deterministic 1.21.1 data generator."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/crimeadditions'
DATA = RES / 'data'

def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')

def tag(registry, name, values):
    namespace, name = name.split(':', 1)
    write(DATA / namespace / 'tags' / registry / (name + '.json'), {'replace': False, 'values': values})

def texture(name, img):
    path = ASSETS / 'textures' / (name + '.png')
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)

def recipe(name, value, mod=None):
    if mod:
        value['neoforge:conditions'] = [{'type': 'neoforge:mod_loaded', 'modid': mod}]
    write(DATA / 'crimeadditions/recipe' / (name + '.json'), value)

def shapeless(name, ingredient, output, mod=None):
    recipe(name, {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                 'ingredients': [ingredient], 'result': {'id': output, 'count': 1}}, mod)

ores = [prefix + material + '_ore' for material in ('sulfur', 'niter', 'apatite') for prefix in ('', 'deepslate_')]
ids = ['crimeadditions:' + name for name in ores]
for name in ores:
    material = name.removeprefix('deepslate_').removesuffix('_ore')
    write(ASSETS / 'blockstates' / (name + '.json'), {'variants': {'': {'model': 'crimeadditions:block/' + name}}})
    write(ASSETS / 'models/block' / (name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'crimeadditions:block/' + name}})
    write(ASSETS / 'models/item' / (name + '.json'), {'parent': 'crimeadditions:block/' + name})
    # Modern component predicate, replacing the pre-1.20.5 enchantments predicate.
    silk = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
        {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
    write(DATA / 'crimeadditions/loot_table/blocks' / (name + '.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': 'crimeadditions:' + name, 'conditions': [silk]},
            {'type': 'minecraft:item', 'name': 'crimeadditions:' + material, 'functions': [
                {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': {'sulfur': 3, 'niter': 2, 'apatite': 4}[material], 'max': {'sulfur': 5, 'niter': 4, 'apatite': 9}[material]}},
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                {'function': 'minecraft:explosion_decay'}]}]}]}]})

tag('block', 'minecraft:mineable/pickaxe', ids)
tag('block', 'minecraft:needs_stone_tool', ids)
for registry in ('item', 'block'):
    tag(registry, 'c:ores', ['#c:ores/sulfur', '#c:ores/niter', '#c:ores/apatite'])
    for material in ('sulfur', 'niter', 'apatite'):
        tag(registry, 'c:ores/' + material, ['crimeadditions:' + material + '_ore', 'crimeadditions:deepslate_' + material + '_ore'])
    for substrate in ('stone', 'deepslate'):
        tag(registry, 'c:ores_in_ground/' + substrate, [x for x in ids if ('deepslate' in x) == (substrate == 'deepslate')])
# Crystals/lumps are deliberately not dust, so chemistry still requires processing.
tag('item', 'c:gems/sulfur', ['crimeadditions:sulfur'])
tag('item', 'c:gems/niter', ['crimeadditions:niter'])
tag('item', 'c:gems/apatite', ['crimeadditions:apatite'])
tag('item', 'c:gems', ['#c:gems/sulfur', '#c:gems/niter', '#c:gems/apatite'])
tag('item', 'c:dusts/niter', ['crimeadditions:niter_dust'])
tag('item', 'c:dusts/saltpeter', ['crimeadditions:niter_dust'])
tag('item', 'c:dusts', ['crimeadditions:niter_dust'])
tag('fluid', 'crimeadditions:sewage', ['crimeadditions:sewage', 'crimeadditions:flowing_sewage'])
tag('item', 'c:buckets', ['crimeadditions:sewage_bucket', 'crimeadditions:venom_bucket', 'crimeadditions:money_ink_bucket', 'crimeadditions:latex_bucket'])
tag('item', 'c:buckets/latex', ['crimeadditions:latex_bucket'])
tag('fluid', 'crimeadditions:latex', ['crimeadditions:latex', 'crimeadditions:flowing_latex'])
tag('fluid', 'c:latex', ['crimeadditions:latex', 'crimeadditions:flowing_latex'])
tag('item', 'c:buckets/venom', ['crimeadditions:venom_bucket'])
tag('fluid', 'crimeadditions:venom', ['crimeadditions:venom', 'crimeadditions:flowing_venom'])
tag('item', 'c:buckets/sewage', ['crimeadditions:sewage_bucket'])
for slot, item in [('chest', 'prison_jumpsuit'), ('leg', 'orange_jumpsuit_pants'), ('foot', 'orange_jumpsuit_boots')]:
    tag('item', 'minecraft:' + slot + '_armor', ['crimeadditions:' + item])
tag('item', 'crimeadditions:prison_uniform', ['crimeadditions:' + n for n in ('prison_jumpsuit', 'orange_jumpsuit_pants', 'orange_jumpsuit_boots')])
shapeless('niter_dust', {'item': 'crimeadditions:niter'}, 'crimeadditions:niter_dust')
shapeless('compat/mekanism/sulfur_dust', {'item': 'crimeadditions:sulfur'}, 'mekanism:dust_sulfur', 'mekanism')
for mineral, output in [('sulfur', 'mekanism:dust_sulfur'), ('niter', 'crimeadditions:niter_dust')]:
    recipe('compat/mekanism/crushing_' + mineral, {'type': 'mekanism:crushing',
        'input': {'count': 1, 'item': 'crimeadditions:' + mineral}, 'output': {'id': output, 'count': 1}}, 'mekanism')
    if mineral == 'niter':
        # MMP already registers crushing c:gems/niter; avoid two competing machine outputs.
        path = DATA / 'crimeadditions/recipe/compat/mekanism/crushing_niter.json'
        value = json.loads(path.read_text())
        value['neoforge:conditions'].append({'type': 'neoforge:not', 'value': {'type': 'neoforge:mod_loaded', 'modid': 'moremekanismprocessing'}})
        write(path, value)
# Explicit normalization recipes for consumers that hard-code an item instead of accepting the shared tag.
shapeless('compat/immersiveengineering/saltpeter', {'item': 'crimeadditions:niter_dust'}, 'immersiveengineering:dust_saltpeter', 'immersiveengineering')
shapeless('niter_dust_from_saltpeter', {'type': 'neoforge:difference', 'base': {'tag': 'c:dusts/saltpeter'}, 'subtracted': {'item': 'crimeadditions:niter_dust'}}, 'crimeadditions:niter_dust')
shapeless('niter_dust_from_common_dust', {'type': 'neoforge:difference', 'base': {'tag': 'c:dusts/niter'}, 'subtracted': {'item': 'crimeadditions:niter_dust'}}, 'crimeadditions:niter_dust')

items = ['apatite', 'sulfur', 'niter', 'niter_dust', 'sewage_bucket', 'venom_bucket', 'latex_bucket', 'prison_jumpsuit', 'orange_jumpsuit_pants', 'orange_jumpsuit_boots']
for name in items:
    model = {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'crimeadditions:item/' + name}}
    if name in ('orange_jumpsuit_pants', 'orange_jumpsuit_boots'):
        # Explicit identity GUI transform prevents 3D tooltip renderers from
        # falling back to the ground-item transform. Ordinary icons stay unchanged.
        model['display'] = {'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}}
    write(ASSETS / 'models/item' / (name + '.json'), model)
# Fluid sprites must be referenced by a model so the block atlas stitches them.
write(ASSETS / 'blockstates/sewage.json', {'variants': {'': {'model': 'crimeadditions:block/sewage'}}})
write(ASSETS / 'models/block/sewage.json', {'textures': {'particle': 'crimeadditions:block/sewage_still', 'still': 'crimeadditions:block/sewage_still', 'flow': 'crimeadditions:block/sewage_flow'}})
write(ASSETS / 'blockstates/venom.json', {'variants': {'': {'model': 'crimeadditions:block/venom'}}})
write(ASSETS / 'blockstates/latex.json', {'variants': {'': {'model': 'crimeadditions:block/latex'}}})
write(ASSETS / 'models/block/latex.json', {'textures': {'particle': 'minecraft:block/water_still', 'still': 'minecraft:block/water_still', 'flow': 'minecraft:block/water_flow'}})
write(ASSETS / 'models/block/venom.json', {'textures': {'particle': 'minecraft:block/water_still', 'still': 'minecraft:block/water_still', 'flow': 'minecraft:block/water_flow'}})
write(RES / 'pack.mcmeta', {'pack': {'pack_format': 34, 'description': 'CrimeAdditions city resources'}})
language_path = ASSETS / 'lang/en_us.json'
write(language_path, {
    **(json.loads(language_path.read_text(encoding='utf-8')) if language_path.exists() else {}),
    'chemical.crimeadditions.hydrochloric_acid': 'Hydrochloric Acid',
    'chemical.crimeadditions.murky_superheated_opium': 'Murky Superheated Opium',
    'chemical.crimeadditions.purified_opium': 'Purified Opium',
    'itemGroup.crimeadditions': 'CrimeAdditions', 'fluid.crimeadditions.sewage': 'Sewage', 'block.crimeadditions.sewage': 'Sewage',
    'fluid.crimeadditions.venom': 'Venom', 'block.crimeadditions.venom': 'Venom', 'item.crimeadditions.venom_bucket': 'Venom Bucket',
    'fluid.crimeadditions.latex': 'Latex', 'block.crimeadditions.latex': 'Latex', 'item.crimeadditions.latex_bucket': 'Latex Bucket',
    **{'block.crimeadditions.' + n: n.replace('_', ' ').title() for n in ores},
    'item.crimeadditions.apatite': 'Apatite', 'item.crimeadditions.sulfur': 'Sulfur', 'item.crimeadditions.niter': 'Niter', 'item.crimeadditions.niter_dust': 'Niter Dust',
    'item.crimeadditions.sewage_bucket': 'Sewage Bucket', 'item.crimeadditions.prison_jumpsuit': 'Orange Jumpsuit',
    'item.crimeadditions.orange_jumpsuit_pants': 'Orange Jumpsuit Pants', 'item.crimeadditions.orange_jumpsuit_boots': 'Orange Jumpsuit Shoes',
    'tooltip.crimeadditions.prison_uniform': 'Prison uniform Â· Clothing Â· No armor protection'})

print("Generated CrimeAdditions data and model resources; artwork preserved.")

# Keep later feature tags and language entries when regenerating the complete mod.
import runpy
runpy.run_path(str(ROOT / "tools/generate_grower_resources.py"))
import subprocess
subprocess.run(['node', str(ROOT / 'tools/generate_acid_resources.cjs')], check=True)
