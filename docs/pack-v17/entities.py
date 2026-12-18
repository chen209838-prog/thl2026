from pathlib import Path
import zlib,struct,io,collections,json,sys
def read(fmt):return struct.unpack('>'+fmt,b.read(struct.calcsize('>'+fmt)))[0]
def string():return b.read(read('H')).decode('utf8','replace')
def val(t):
 if t<7:return read('0bhiqfd'[t])
 if t==8:return string()
 if t==9:
  k=read('B');return [val(k) for _ in range(read('i'))]
 if t==10:
  d={}
  while (k:=read('B')):
   name=string();d[name]=val(k)
  return d
 b.seek(read('i')*{7:1,11:4,12:8}[t],1)
out=[]
for region in Path(sys.argv[1]).glob('*/entities/*.mca'):
 r=region.read_bytes()
 for i in range(0,4096,4):
  p=int.from_bytes(r[i:i+3],'big')*4096
  if not p:continue
  l=int.from_bytes(r[p:p+4],'big')
  b=io.BytesIO(zlib.decompress(r[p+5:p+4+l]));assert read('B')==10;string()
  for e in val(10)['Entities']:
   n=e.get('KubeJSPersistentData',{})
   data={k:v for k,v in n.items() if k.startswith('tln_ci1_')}
   if data or e['id'] in ['minecraft:iron_golem','minecraft:snow_golem','minecraft:warden']:
    out.append([e['id'],e['Pos'],e.get('Health'),data])
print(len(out),collections.Counter(d.get('tln_ci1_role') for _,_,_,d in out))
json.dump(out,open(sys.argv[2],'w'),indent=1)
