#!/usr/bin/env python3
"""Extract supported HUD glyph advances from the exact local Minecraft client."""
import hashlib,io,json,sys,zipfile
from pathlib import Path
from PIL import Image
source=Path(sys.argv[1]); z=zipfile.ZipFile(source)
advances={' ':4}
for p in json.loads(z.read('assets/minecraft/font/include/default.json'))['providers']:
 if p['type']!='bitmap': continue
 image=Image.open(io.BytesIO(z.read('assets/minecraft/textures/'+p['file'].split(':')[1]))).convert('RGBA')
 rows=p['chars']; cellw=image.width//len(rows[0]); cellh=image.height//len(rows); scale=p.get('height',8)/cellh
 for y,row in enumerate(rows):
  for x,char in enumerate(row):
   if not (32<=ord(char)<=0x024f or 0x2013<=ord(char)<=0x201f or ord(char)==0x2022) or char=='§': continue
   cell=image.crop((x*cellw,y*cellh,(x+1)*cellw,(y+1)*cellh)); box=cell.getchannel('A').getbbox()
   if box: advances.setdefault(char,int(box[2]*scale+0.5)+1)
data={'schemaVersion':1,'source':{'clientSha256':hashlib.sha256(source.read_bytes()).hexdigest(),'minecraft':'26.3','font':'minecraft:default','uniform':False},'layout':{'maxWidth':400,'padding':3,'cap':2,'runGap':8,'pillGap':8,'maxPerGroup':2,'rotationMillis':10000},'colors':{'text':0xF3F0EA,'address':0xE7B84B,'background':0x181D20},'advances':dict(sorted(advances.items()))}
Path('hud/contract/metrics-v1.json').write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
print('Extracted',len(advances),'native glyph advances; ä/ü:',advances.get('ä'),advances.get('ü'))
