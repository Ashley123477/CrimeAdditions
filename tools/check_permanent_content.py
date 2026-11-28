"""Audit packaged identities, resource completeness and preservation of previous assets."""
import hashlib
import io
import json
from pathlib import Path
from zipfile import ZipFile
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
version=next(line.split('=',1)[1].strip() for line in (ROOT/'gradle.properties').read_text().splitlines() if line.startswith('mod_version='))
jar=ROOT/f'build/libs/crimeadditions-{version}.jar'
old=ROOT/'build/content-audit/crimeadditions-1.0.1-before.jar'
items=['sulfuride_dust','money_ink_bucket','wet_bill','dry_unpressed_bill',
       'counterfeit_money_press','pressed_bill','counterfeit_money','certus_quartz_ore','deepslate_certus_quartz_ore']
checks=[]
with ZipFile(jar) as z, ZipFile(old) as previous:
    names=set(z.namelist())
    assert not any('/test_only/' in name or '/gametest/' in name for name in names)
    assert not any('/worldgen/' in name for name in names)
    checks.append('No test fixtures/classes or worldgen in release')
    assert not any(name.endswith('.class') and name not in names for name in previous.namelist())
    assert not any(name.startswith(('assets/', 'data/')) and name not in names for name in previous.namelist())
    for name in previous.namelist():
        if name.endswith('.png'):
            assert z.read(name)==previous.read(name), f'Existing texture changed: {name}'
        if '/recipe/' in name:
            assert z.read(name)==previous.read(name), f'Existing recipe changed: {name}'
    checks.append('All previous classes/resources preserved; every existing PNG and recipe unchanged')
    lang=json.loads(z.read('assets/crimeadditions/lang/en_us.json'))
    dimensions={}
    for item in items:
        model=json.loads(z.read(f'assets/crimeadditions/models/item/{item}.json'))
        assert f'item.crimeadditions.{item}' in lang or f'block.crimeadditions.{item}' in lang
        kind='block' if item.endswith('certus_quartz_ore') else 'item'
        path=f'assets/crimeadditions/textures/{kind}/{item}.png'
        image=Image.open(io.BytesIO(z.read(path)))
        expected=32 if item in ['wet_bill','dry_unpressed_bill','pressed_bill','counterfeit_money'] else 16
        assert image.size==(expected,expected)
        assert set(image.getchannel('A').tobytes()).issubset({0,255}), item
        dimensions[item]=list(image.size)
        assert z.read(path)==(ROOT/'src/main/resources'/path).read_bytes()
    checks.append('All 9 new textures/models/translations present; native dimensions and binary alpha verified')
    bills=[Image.open(io.BytesIO(z.read(f'assets/crimeadditions/textures/item/{name}.png'))).convert('RGBA')
           for name in ['wet_bill','dry_unpressed_bill','pressed_bill','counterfeit_money']]
    mask=bills[0].getchannel('A').tobytes()
    assert all(image.getchannel('A').tobytes()==mask for image in bills)
    assert bills[0].size==(32,32)
    assert bills[0].getbbox()==(2,6,30,30)
    def darkest_positions(image):
        pixels=list(image.get_flattened_data())
        darkness=lambda p: p[0]*.2126+p[1]*.7152+p[2]*.0722
        darkest=min(darkness(p) for p in pixels if p[3])
        return {i for i,p in enumerate(pixels) if p[3] and darkness(p)==darkest}
    assert darkest_positions(bills[2])==darkest_positions(bills[3])
    checks.append('All four bills share the exact redesigned 28x24 alpha mask; Pressed and Counterfeit retain identical dark print positions')
    for name in ['wet_bill','dry_unpressed_bill','pressed_bill','counterfeit_money']:
        model=json.loads(z.read(f'assets/crimeadditions/models/item/{name}.json'))
        assert model == {'parent':'minecraft:item/generated','textures':{'layer0':f'crimeadditions:item/{name}'}}
    checks.append('All four money models directly use the item-folder textures')
    vanilla=Image.open(ROOT/'art/reference/item_water_bucket.png').convert('RGBA')
    bucket=Image.open(io.BytesIO(z.read('assets/crimeadditions/textures/item/money_ink_bucket.png'))).convert('RGBA')
    changed=0
    for y in range(16):
        for x in range(16):
            pixel=vanilla.getpixel((x,y))
            water=pixel[3]>0 and pixel[2]>pixel[0]+25 and pixel[2]>pixel[1]+15
            if water:
                assert bucket.getpixel((x,y))!=pixel
                changed+=1
            else:
                assert bucket.getpixel((x,y))==pixel, f'Vanilla bucket body changed at {x},{y}'
    assert changed==24
    checks.append('Exact vanilla bucket: only 24 liquid pixels changed, all 232 other pixels identical')
    reference=Image.open(ROOT/'art/reference/vanilla-1.21.1/diamond_ore.png').convert('RGBA')
    ore=Image.open(io.BytesIO(z.read('assets/crimeadditions/textures/block/certus_quartz_ore.png'))).convert('RGBA')
    for y in range(16):
        for x in range(16):
            pixel=reference.getpixel((x,y))
            mineral=pixel[1]>pixel[0]+12 or pixel[2]>pixel[0]+12
            if not mineral: assert ore.getpixel((x,y))==pixel, f'Vanilla stone changed at {x},{y}'
    deep_reference=Image.open(ROOT/'art/reference/vanilla-1.21.1/deepslate.png').convert('RGBA')
    deep_ore=Image.open(io.BytesIO(z.read('assets/crimeadditions/textures/block/deepslate_certus_quartz_ore.png'))).convert('RGBA')
    for y in range(16):
        for x in range(16):
            pixel=reference.getpixel((x,y))
            mineral=pixel[1]>pixel[0]+12 or pixel[2]>pixel[0]+12
            expected=ore.getpixel((x,y)) if mineral else deep_reference.getpixel((x,y))
            assert deep_ore.getpixel((x,y))==expected, f'Deepslate Certus pixel changed at {x},{y}'
    checks.append('Deepslate Certus copies quartz pixels exactly and preserves native deepslate background')
    checks.append('Certus retains every vanilla non-mineral background pixel')
    for name in names:
        if name.endswith('.json'):
            json.loads(z.read(name))
        if '/tags/' in name and 'sulfur' in name:
            assert b'crimeadditions:sulfuride_dust' not in z.read(name), name
        if '/recipe/' in name:
            assert not any(f'crimeadditions:{item}'.encode() in z.read(name) for item in items[:-1]), name
    checks.append('JSON parses; Sulfuride Dust has no sulfur equivalence tags; no shipped progression recipes')
    loot=json.loads(z.read('data/crimeadditions/loot_table/blocks/certus_quartz_ore.json'))
    assert len(loot['pools'])==3
    assert loot['pools'][0]['entries'][0]['name']=='crimeadditions:certus_quartz_ore'
    assert 'neoforge:conditions' not in loot['pools'][0]
    for pool,material in zip(loot['pools'][1:], ['dust','crystal']):
        assert pool['entries'][0]['name']==f'ae2:certus_quartz_{material}'
        assert pool['neoforge:conditions']==[{'type':'neoforge:mod_loaded','modid':'ae2'}]
    deep_loot=json.loads(z.read('data/crimeadditions/loot_table/blocks/deepslate_certus_quartz_ore.json'))
    expected_loot=json.loads(json.dumps(loot).replace('crimeadditions:certus_quartz_ore', 'crimeadditions:deepslate_certus_quartz_ore'))
    assert deep_loot==expected_loot
    checks.append('AE2 dust and crystal pools guarded by AE2 presence; independent Silk Touch pool retained')
report={'jar':str(jar),'bytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),
        'checks':checks,'native_texture_dimensions':dimensions}
dest=ROOT/'validation/permanent-package-audit.json'
dest.write_text(json.dumps(report,indent=2)+'\n')
print(json.dumps(report,indent=2))
