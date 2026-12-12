from pathlib import Path
import urllib.request,json,urllib.parse,html,re
from PIL import Image,ImageDraw
metadata=json.loads(Path('artifacts/photo-metadata.json').read_text())['query']['pages']
root=Path('artifacts/category-originals');root.mkdir(exist_ok=True)
rows=[]
for p in metadata.values():
 info=p['imageinfo'][0]; name=p['title'][5:]; url=info['url']; dest=root/name
 if not dest.exists():
  try: dest.write_bytes(urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'FoodyAssets/1.1'}),timeout=30).read())
  except Exception as e: print(name,e,flush=True); continue
 rows.append(dest);print(name,flush=True)
out=Image.new('RGB',(900,((len(rows)+2)//3)*320),'#bbbbbb');d=ImageDraw.Draw(out)
for i,p in enumerate(rows):
 im=Image.open(p);im.thumbnail((300,280));out.paste(im,(i%3*300,i//3*320));d.text((i%3*300,i//3*320+280),p.name[:30],fill='black')
out.save('artifacts/category-originals.jpg')
