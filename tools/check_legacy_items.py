"""Check packaged legacy item models, translations, and money item texture references."""
import json
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
import io

root = Path(__file__).resolve().parents[1]
version = next(line.split('=', 1)[1].strip() for line in (root / 'gradle.properties').read_text().splitlines() if line.startswith('mod_version='))
items = ['ground_up_kush', 'rolling_papers', 'thin_blunt', 'blunt', 'weed_brownie',
         'crushed_psilocybin_piece', 'opium_resin', 'opium_crystal', 'powdered_opium',
         'ketamine_hydrochloride', 'superheated_opium_bucket']
bills = ['wet_bill', 'dry_unpressed_bill', 'pressed_bill', 'counterfeit_money']
with ZipFile(root / f'build/libs/crimeadditions-{version}.jar') as jar:
    lang = json.loads(jar.read('assets/crimeadditions/lang/en_us.json'))
    for item in items:
        model = json.loads(jar.read(f'assets/crimeadditions/models/item/{item}.json'))
        texture = model['textures']['layer0'].split(':')[1]
        image = Image.open(io.BytesIO(jar.read(f'assets/crimeadditions/textures/{texture}.png')))
        image.verify()
        assert f'item.crimeadditions.{item}' in lang
    for name in bills:
        model = json.loads(jar.read(f'assets/crimeadditions/models/item/{name}.json'))
        assert model == {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'crimeadditions:item/{name}'}}
        image = Image.open(io.BytesIO(jar.read(f'assets/crimeadditions/textures/item/{name}.png')))
        image.verify()
    assert not any(name.startswith('assets/crimeadditions/textures/item/gui/') for name in jar.namelist())
    for chemical, name in {'hydrochloric_acid': 'Hydrochloric Acid',
                           'murky_superheated_opium': 'Murky Superheated Opium',
                           'purified_opium': 'Purified Opium'}.items():
        assert lang.get(f'chemical.crimeadditions.{chemical}') == name
    assert 'effect.crimeadditions.high' in lang
    assert not any('/gametest/' in name for name in jar.namelist())
print('PASS: 11 legacy item models and textures, 4 direct money texture routes, translations, and release packaging')
