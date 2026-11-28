"""Grower data generator; leaves Phase 1 and independently supplied assets intact."""
from pathlib import Path
import json
R=Path(__file__).resolve().parents[1]/'src/main/resources';A=R/'assets/crimeadditions';D=R/'data'
def write(p,v):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(v,indent=2)+'\n')
def recipe(n,v,mods=()):
 if mods:v['neoforge:conditions']=[{'type':'neoforge:mod_loaded','modid':m} for m in mods]
 write(D/'crimeadditions/recipe'/f'{n}.json',v)
def tag(kind,n,values):
 ns,path=n.split(':');p=D/ns/'tags'/kind/(path+'.json');v=json.loads(p.read_text()) if p.exists() else {'replace':False,'values':[]}
 v['values']=list(dict.fromkeys(v['values']+values));write(p,v)
for n in ['apatite_dust','phytogro']:write(A/'models/item'/f'{n}.json',{'parent':'minecraft:item/generated','textures':{'layer0':'crimeadditions:item/'+n}})
for lit in [False,True]:
 n='industrial_grower'+('_active' if lit else '')
 write(A/'models/block'/f'{n}.json',{'parent':'minecraft:block/cube','textures':{'particle':'crimeadditions:block/grower_side','north':'crimeadditions:block/grower_front'+('_active' if lit else ''),'south':'crimeadditions:block/grower_bottom','east':'crimeadditions:block/grower_side','west':'crimeadditions:block/grower_side','up':'crimeadditions:block/grower_top','down':'crimeadditions:block/grower_bottom'}})
write(A/'blockstates/industrial_grower.json',{'variants':{f'facing={f},lit={str(lit).lower()}':{'model':'crimeadditions:block/industrial_grower'+('_active' if lit else ''),'y':angle} for f,angle in [('north',0),('east',90),('south',180),('west',270)] for lit in [False,True]}})
write(A/'models/item/industrial_grower.json',{'parent':'crimeadditions:block/industrial_grower'})
write(D/'crimeadditions/loot_table/blocks/industrial_grower.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'crimeadditions:industrial_grower'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
for n in ['minecraft:mineable/pickaxe','minecraft:needs_stone_tool']:tag('block',n,['crimeadditions:industrial_grower'])
tag('item','c:dusts/apatite',['crimeadditions:apatite_dust']);tag('item','c:dusts',['crimeadditions:apatite_dust'])
tag('item','crimeadditions:fertilizers',['crimeadditions:phytogro'])
recipe('apatite_dust',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':'crimeadditions:apatite'}],'result':{'id':'crimeadditions:apatite_dust','count':1}})
recipe('phytogro',{'type':'minecraft:crafting_shapeless','ingredients':[{'tag':'c:dusts/apatite'},{'tag':'c:dusts/apatite'},{'tag':'c:sands'},{'item':'minecraft:charcoal'}],'result':{'id':'crimeadditions:phytogro','count':8}})
recipe('compat/mekanism/crushing_apatite',{'type':'mekanism:crushing','input':{'count':1,'item':'crimeadditions:apatite'},'output':{'id':'crimeadditions:apatite_dust','count':1}},['mekanism'])
recipe('compat/create/milling_apatite',{'type':'create:milling','ingredients':[{'item':'crimeadditions:apatite'}],'results':[{'id':'crimeadditions:apatite_dust','count':1}],'processing_time':150},['create'])
# Preserve all input costs in data, with seed and optional substrate retained by default.
def growing(name,plant,out,lo=2,hi=4,energy=32000,water=500,duration=400,phyto=1,secondary=None,soil=None):
 v={'type':'crimeadditions:industrial_growing','plant':{'item':'minecraft:'+plant},'consume_plant':False,'water':water,'phytogro':phyto,'energy':energy,'duration':duration,'outputs':[{'item':{'id':'minecraft:'+out},'min':lo,'max':hi,'chance':1.0}]}
 if secondary:
  item,chance=secondary;v['outputs'].append({'item':{'id':'minecraft:'+item},'min':1,'max':1,'chance':chance})
 if soil:v['substrate']={'item':'minecraft:'+soil}
 recipe('growing/'+name,v)
growing('wheat','wheat_seeds','wheat',secondary=('wheat_seeds',.25))
growing('beetroot','beetroot_seeds','beetroot',secondary=('beetroot_seeds',.25))
growing('carrot','carrot','carrot',3,5,48000,750,480)
growing('potato','potato','potato',3,5,48000,750,480,secondary=('poisonous_potato',.02))
growing('melon','melon_seeds','melon_slice',4,6,48000,750,480,secondary=('melon_seeds',.2))
growing('pumpkin','pumpkin_seeds','pumpkin',1,2,48000,750,480,secondary=('pumpkin_seeds',.2))
growing('sugar_cane','sugar_cane','sugar_cane',2,3)
growing('bamboo','bamboo','bamboo',3,5)
growing('cactus','cactus','cactus',2,3,soil='sand')
growing('cocoa','cocoa_beans','cocoa_beans',2,4,soil='jungle_log')
growing('nether_wart','nether_wart','nether_wart',2,4,64000,1000,600,2,soil='soul_sand')
growing('sweet_berries','sweet_berries','sweet_berries',2,4)
growing('glow_berries','glow_berries','glow_berries',2,3,48000,750,480)
for color in ['red','brown']:growing(color+'_mushroom',color+'_mushroom',color+'_mushroom',2,3,48000,750,480,soil='mycelium')
key={'H':'immersiveengineering:heavy_engineering','C':'mekanism:ultimate_control_circuit','G':'ae2:quartz_vibrant_glass','P':'create:precision_mechanism','E':'immersiveengineering:ethanol_bucket','V':'create:sturdy_sheet','F':'crimeadditions:phytogro','M':'mekanism:ultimate_energy_cube','S':'mekanism:steel_casing','B':'ae2:engineering_processor'}
recipe('compat/create/industrial_grower',{'type':'create:mechanical_crafting','accept_mirrored':False,'category':'misc','pattern':['HCGCH','CPEPC','VFMFV','SPBPS','HCGCH'],'key':{k:{'item':v} for k,v in key.items()},'result':{'id':'crimeadditions:industrial_grower','count':1}},['create','mekanism','immersiveengineering','ae2'])
p=A/'lang/en_us.json';v=json.loads(p.read_text());v.update({'block.crimeadditions.industrial_grower':'Industrial Grower','item.crimeadditions.apatite_dust':'Apatite Dust','item.crimeadditions.phytogro':'Phyto-Gro'});write(p,v)
print('Generated Industrial Grower, processing and 15 crop recipes.')

