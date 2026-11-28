"""Read-only region scan: never opens any world file for writing."""
from pathlib import Path
import struct,zlib,gzip,json,hashlib,time
ROOT=Path(r'C:\Users\Ashley\Desktop\Modding\C&KOrganizedCrime Workspace\Server Files 1.18.2\world')
OUT=Path('docs/migration/industrial-grower');OUT.mkdir(parents=True,exist_ok=True)
class NBT:
 def __init__(self,b):self.b=b;self.i=0
 def take(self,n):v=self.b[self.i:self.i+n];self.i+=n;return v
 def num(self,f):return struct.unpack('>'+f,self.take(struct.calcsize('>'+f)))[0]
 def string(self):return self.take(self.num('H')).decode('utf-8','replace')
 def tag(self,t):
  if t in [1,2,3,4,5,6]:return self.num({1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}[t])
  if t==7:return list(self.take(self.num('i')))
  if t==8:return self.string()
  if t==9:
   k=self.num('B');return [self.tag(k) for _ in range(self.num('i'))]
  if t==10:
   d={}
   while True:
    k=self.num('B')
    if not k:return d
    n=self.string();d[n]=self.tag(k)
  if t in [11,12]:return [self.num('i' if t==11 else 'q') for _ in range(self.num('i'))]
  raise ValueError(t)
 def root(self):t=self.num('B');self.string();return self.tag(t)
found=[];palettes=[];errors=[];manifest=[];chunks=0
for p in sorted(ROOT.rglob('*.mca')):
 if p.parent.name!='region':continue
 before=p.stat();raw=p.read_bytes();manifest.append({'file':str(p.relative_to(ROOT)),'sha256':hashlib.sha256(raw).hexdigest(),'size':len(raw)})
 for i in range(1024):
  location=int.from_bytes(raw[i*4:i*4+3],'big')*4096
  if not location:continue
  try:
   length=int.from_bytes(raw[location:location+4],'big');kind=raw[location+4];payload=raw[location+5:location+4+length]
   if kind&128:
    # External oversized chunks are separate .mcc files.
    rx,rz=map(int,p.stem.split('.')[1:]);payload=(p.parent/f'c.{rx*32+i%32}.{rz*32+i//32}.mcc').read_bytes();kind&=127
   data=zlib.decompress(payload) if kind==2 else gzip.decompress(payload) if kind==1 else payload if kind==3 else b''
   if not data:raise ValueError('Unsupported compression '+str(kind))
   chunks+=1
   if b'thermal:machine_insolator' not in data:continue
   n=NBT(data).root();level=n.get('Level',n)
   for be in level.get('block_entities',level.get('TileEntities',[])):
    if be.get('id')=='thermal:machine_insolator':found.append({'region':str(p.relative_to(ROOT)),'nbt':be})
   for sec in level.get('sections',level.get('Sections',[])):
    bs=sec.get('block_states',{});pal=bs.get('palette',sec.get('Palette',[]));ids=[j for j,x in enumerate(pal) if x.get('Name')=='thermal:machine_insolator']
    if not ids:continue
    bits=max(4,(len(pal)-1).bit_length());per=64//bits;arr=bs.get('data',sec.get('BlockStates',[]));cx=level.get('xPos',0);cz=level.get('zPos',0)
    for j in range(4096):
     pi=0 if len(pal)==1 else ((arr[j//per]&((1<<64)-1))>>((j%per)*bits))&((1<<bits)-1)
     if pi in ids:palettes.append({'x':cx*16+j%16,'y':sec['Y']*16+j//256,'z':cz*16+(j//16)%16,'state':pal[pi]})
  except Exception as e:errors.append({'file':str(p),'slot':i,'error':str(e)})
 if p.stat().st_mtime_ns!=before.st_mtime_ns:errors.append({'file':str(p),'error':'File changed during scan'})
print('Regions',len(manifest),'chunks',chunks,'placed blocks',len(palettes),'block entities',len(found),'errors',len(errors))
(OUT/'old-insolators.json').write_text(json.dumps({'root':str(ROOT),'chunks':chunks,'blocks':palettes,'instances':found,'errors':errors},indent=2))
(OUT/'read-only-region-manifest.json').write_text(json.dumps(manifest,indent=2))
