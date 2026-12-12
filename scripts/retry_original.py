import json,urllib.request
from pathlib import Path
for p in json.loads(Path('artifacts/photo-metadata.json').read_text())['query']['pages'].values():
 if 'Margarita' not in p['title'] and 'Vietnamese iced' not in p['title']:continue
 url=p['imageinfo'][0]['url']+'?download=1'
 try:
  b=urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'Mozilla/5.0 Foody'}),timeout=20).read();dest=Path('artifacts/category-originals')/p['title'][5:];dest.write_bytes(b);print(dest,len(b))
 except Exception as e: print(e)
