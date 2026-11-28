"""Generate only the new permanent identity resources; no production progression recipes."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'

def write(path, value):
    target = RES / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')

names = {'sulfuride_dust': 'Sulfuride Dust', 'money_ink_bucket': 'Money Ink Bucket',
         'wet_bill': 'Wet Bill', 'dry_unpressed_bill': 'Dry Unpressed Bill',
         'counterfeit_money_press': 'Counterfeit Money Press', 'pressed_bill': 'Pressed Bill',
         'counterfeit_money': 'Counterfeit Money'}
for name in names:
    model = {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'crimeadditions:item/{name}'}}
    write(f'assets/crimeadditions/models/item/{name}.json', model)
ore_names = ['certus_quartz_ore', 'deepslate_certus_quartz_ore']
for ore in ore_names:
    write(f'assets/crimeadditions/blockstates/{ore}.json', {'variants': {'': {'model': f'crimeadditions:block/{ore}'}}})
    write(f'assets/crimeadditions/models/block/{ore}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'crimeadditions:block/{ore}'}})
    write(f'assets/crimeadditions/models/item/{ore}.json', {'parent': f'crimeadditions:block/{ore}'})
write('assets/crimeadditions/blockstates/money_ink.json', {'variants': {'': {'model': 'crimeadditions:block/money_ink'}}})
write('assets/crimeadditions/models/block/money_ink.json', {'textures': {'particle': 'minecraft:block/water_still', 'still': 'minecraft:block/water_still', 'flow': 'minecraft:block/water_flow'}})
write('data/crimeadditions/tags/fluid/money_ink.json', {'values': ['crimeadditions:money_ink', 'crimeadditions:flowing_money_ink']})
write('data/c/tags/item/buckets/money_ink.json', {'values': ['crimeadditions:money_ink_bucket']})
for path in ['data/c/tags/item/buckets.json']:
    data = json.loads((RES / path).read_text())
    if 'crimeadditions:money_ink_bucket' not in data['values']:
        data['values'].append('crimeadditions:money_ink_bucket')
    write(path, data)
for kind in ['block', 'item']:
    for tag, ores in [('ores', ore_names), ('ores_in_ground/stone', [ore_names[0]]),
                      ('ores_in_ground/deepslate', [ore_names[1]])]:
        path = f'data/c/tags/{kind}/{tag}.json'
        data = json.loads((RES / path).read_text())
        for ore in ores:
            if f'crimeadditions:{ore}' not in data['values']:
                data['values'].append(f'crimeadditions:{ore}')
        write(path, data)
    write(f'data/c/tags/{kind}/ores/certus_quartz.json', {'values': [f'crimeadditions:{ore}' for ore in ore_names]})
for tag in ['mineable/pickaxe', 'needs_stone_tool']:
    path = f'data/minecraft/tags/block/{tag}.json'
    data = json.loads((RES / path).read_text())
    for ore in ore_names:
        if f'crimeadditions:{ore}' not in data['values']:
            data['values'].append(f'crimeadditions:{ore}')
    write(path, data)
# NeoForge supports load conditions on individual loot pools. Keep Silk Touch without AE2.
silk = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
not_silk = {'condition': 'minecraft:inverted', 'term': silk}
ae2_loaded = [{'type': 'neoforge:mod_loaded', 'modid': 'ae2'}]

def certus_material(item, minimum, maximum):
    return {'type': 'minecraft:item', 'name': f'ae2:certus_quartz_{item}', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': minimum, 'max': maximum}, 'add': False},
        {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:uniform_bonus_count', 'parameters': {'bonusMultiplier': 1}},
        {'function': 'minecraft:explosion_decay'}]}

for ore in ore_names:
    write(f'data/crimeadditions/loot_table/blocks/{ore}.json', {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'conditions': [silk], 'entries': [{'type': 'minecraft:item', 'name': f'crimeadditions:{ore}'}]},
        {'rolls': 1, 'neoforge:conditions': ae2_loaded, 'conditions': [not_silk], 'entries': [certus_material('dust', 2, 5)]},
        {'rolls': 1, 'neoforge:conditions': ae2_loaded, 'conditions': [not_silk,
            {'condition': 'minecraft:table_bonus', 'enchantment': 'minecraft:fortune', 'chances': [0.05, 0.1, 0.15, 0.2]}],
         'entries': [certus_material('crystal', 1, 4)]}]})
lang_path = 'assets/crimeadditions/lang/en_us.json'
lang = json.loads((RES / lang_path).read_text())
lang.update({f'item.crimeadditions.{key}': value for key, value in names.items()})
lang.update({'block.crimeadditions.certus_quartz_ore': 'Certus Quartz Ore',
             'block.crimeadditions.deepslate_certus_quartz_ore': 'Deepslate Certus Quartz Ore',
             'block.crimeadditions.money_ink': 'Money Ink', 'fluid.crimeadditions.money_ink': 'Money Ink',
             'tooltip.crimeadditions.counterfeit_mold.description': 'A specialized mold for pressing counterfeit bills.',
             'tooltip.crimeadditions.counterfeit_mold.machine': 'Machine: %s', 'tooltip.crimeadditions.metal_press': 'Metal Press'})
write(lang_path, lang)
