import urllib.request,urllib.parse,json
from pathlib import Path
names=['Pizza Margherita01.jpg','Vietnamese Phở.jpg','Ly pặc xỉu sữa đá ở Q1 ng18th8n2022.jpg']
q=urllib.parse.urlencode({'action':'query','format':'json','prop':'imageinfo','iiprop':'url|extmetadata','titles':'|'.join('File:'+n for n in names)})
data=json.load(urllib.request.urlopen(urllib.request.Request('https://commons.wikimedia.org/w/api.php?'+q,headers={'User-Agent':'FoodyAssetAudit/1.1'}),timeout=20));Path('artifacts/extra-photo-metadata.json').write_text(json.dumps(data),encoding='utf8')
from PIL import Image,ImageDraw
out=Image.new('RGB',(900,400),'#aaa')
for i,p in enumerate(data['query']['pages'].values()):
 if 'imageinfo' not in p:continue
 u=p['imageinfo'][0]['url']+'?download=1';b=urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'Mozilla/5.0 Foody'}),timeout=30).read();dest=Path('artifacts/category-originals')/p['title'][5:];dest.write_bytes(b);print(p['title'],flush=True)
 im=Image.open(dest);im.thumbnail((300,370));out.paste(im,(i*300,0))
out.save('artifacts/extra-originals.jpg')
