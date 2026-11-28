"""Import the requested Thermal 1.18.2 crates, cakes and soil without a runtime dependency.

Usage: python tools/import_thermal_agriculture.py --mods-dir <legacy mods directory>
Only selected assets and their model/texture dependencies are copied. Pixel data is unchanged.
"""
import argparse
import hashlib
import json
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
CROPS = 'amaranth barley bell_pepper coffee corn eggplant flax green_bean hops onion peanut radish rice sadiroot spinach strawberry tea tomato'.split()
VANILLA = 'apple bamboo beetroot carrot potato sugar_cane'.split()
CAKES = 'carrot_cake chocolate_cake spice_cake potion_cake'.split()
# Thermal has eighteen cultivation crates and six foundation crates (24 total).

def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--mods-dir', type=Path, required=True)
    args = parser.parse_args()
    sources = {}
    manifest = {}
    for prefix in ('thermal_foundation', 'thermal_cultivation', 'cofh_core'):
        jar = next(args.mods_dir.glob(prefix + '-1.18.2-*.jar'))
        with zipfile.ZipFile(jar) as archive:
            for name in archive.namelist():
                if not name.endswith('/'):
                    sources[name] = archive.read(name)
                    manifest[name] = jar.name

    copied = {}
    def remap(value):
        if isinstance(value, dict): return {k: remap(v) for k, v in value.items()}
        if isinstance(value, list): return [remap(v) for v in value]
        if isinstance(value, str):
            if value.startswith('thermal:'): return value.replace('thermal:', 'crimeadditions:', 1)
            if value.startswith('forge:'): return value.replace('forge:', 'c:', 1)
        return value

    def asset(name):
        if name in copied: return
        data = sources[name]
        target = name.replace('assets/thermal/', 'assets/crimeadditions/').replace('assets/cofh_core/', 'assets/crimeadditions/')
        copied[name] = {'source_jar': manifest[name], 'target': target, 'sha256_source': hashlib.sha256(data).hexdigest()}
        if name.endswith('.json'):
            obj = json.loads(data)
            def walk(v):
                if isinstance(v, dict):
                    for x in v.values(): walk(x)
                elif isinstance(v, list):
                    for x in v: walk(x)
                elif isinstance(v, str) and v.startswith('thermal:'):
                    path = v.split(':', 1)[1]
                    for folder, extension in [('models', '.json'), ('textures', '.png')]:
                        dependency = f'assets/thermal/{folder}/{path}{extension}'
                        if dependency in sources: asset(dependency)
            walk(obj)
            write(RES / target, remap(obj))
        else:
            (RES / target).parent.mkdir(parents=True, exist_ok=True)
            (RES / target).write_bytes(data)
            if name + '.mcmeta' in sources: asset(name + '.mcmeta')

    crates = [c + '_block' for c in CROPS + VANILLA]
    blocks = crates + CAKES + ['phytosoil', 'phytosoil_tilled']
    for block in blocks:
        asset(f'assets/thermal/blockstates/{block}.json')
        item = f'assets/thermal/models/item/{block}.json'
        if item in sources and block != 'phytosoil_tilled': asset(item)
        loot = f'data/thermal/loot_tables/blocks/{block}.json'
        obj = remap(json.loads(sources[loot]))
        write(RES / f'data/crimeadditions/loot_table/blocks/{block}.json', obj)
    asset('assets/cofh_core/textures/mob_effect/panacea.png')

    for crop in VANILLA:
        for recipe in [crop + '_block', crop + '_from_block']:
            obj = remap(json.loads(sources[f'data/thermal/recipes/storage/{recipe}.json']))
            obj['result']['id'] = obj['result'].pop('item')
            write(RES / f'data/crimeadditions/recipe/storage/{recipe}.json', obj)
    for recipe in CAKES + ['phytosoil']:
        if recipe == 'potion_cake':
            obj = {'type': 'crimeadditions:potion_cake', 'category': 'food'}
        else:
            obj = remap(json.loads(sources[f'data/thermal/recipes/{recipe}.json']))
            obj['result']['id'] = obj['result'].pop('item')
            if recipe == 'chocolate_cake':
                obj['key']['D'] = {'item': 'minecraft:sweet_berries'}
            elif recipe == 'spice_cake':
                obj['key']['C'] = {'item': 'minecraft:wheat'}
                obj['key']['D'] = {'item': 'minecraft:beetroot'}
        write(RES / f'data/crimeadditions/recipe/{recipe}.json', obj)

    def tag(kind, name, entries):
        path = RES / f'data/{name.split(":")[0]}/tags/{kind}/{name.split(":")[1]}.json'
        existing = json.loads(path.read_text()) if path.exists() else {'replace': False, 'values': []}
        existing['values'] = list(dict.fromkeys(existing['values'] + entries))
        write(path, existing)
    for crop in CROPS + VANILLA:
        if crop in VANILLA:
            tag('item', f'c:crops/{crop}', ['minecraft:' + crop])
        for kind in ['item', 'block']:
            tag(kind, f'c:storage_blocks/{crop}', [f'crimeadditions:{crop}_block'])
            tag(kind, 'c:storage_blocks', [f'crimeadditions:{crop}_block'])
    tag('block', 'minecraft:mineable/axe', [f'crimeadditions:{b}' for b in crates])
    tag('block', 'minecraft:mineable/shovel', ['crimeadditions:phytosoil', 'crimeadditions:phytosoil_tilled'])
    tag('block', 'minecraft:dirt', ['crimeadditions:phytosoil'])
    for kind in ['item', 'block']: tag(kind, 'minecraft:cakes', [f'crimeadditions:{c}' for c in CAKES])

    lang_path = RES / 'assets/crimeadditions/lang/en_us.json'
    lang = json.loads(lang_path.read_text())
    source_lang = json.loads(sources['assets/thermal/lang/en_us.json'])
    for name in blocks:
        for kind in ['block', 'item']:
            old = f'{kind}.thermal.{name}'
            if old in source_lang: lang[old.replace('.thermal.', '.crimeadditions.')] = source_lang[old]
    lang['effect.crimeadditions.panacea'] = 'Panacea'
    write(lang_path, lang)
    write(ROOT / 'art/reference/thermal-agriculture-import.json', copied)
    print(f'Imported {len(crates)} crates, {len(CAKES)} cakes and Phytosoil; {len(copied)} assets. No standalone produce items.')

if __name__ == '__main__': main()
