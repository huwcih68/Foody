from pathlib import Path
import urllib.request,json,urllib.parse
names={'local':'Com-Tam-2008.jpg','fast':'A Homemade Cheeseburger.jpg','drink':'Vietnamese iced coffee - Jan 31, 2018.jpg','breakfast':'Pho in Saigon.jpg','lunch':'Cơm Tấm Bì Sườn Chả.jpg','dinner':'Margarita Pizza.jpg'}
q=urllib.parse.urlencode({'action':'query','format':'json','prop':'imageinfo','iiprop':'url|extmetadata','titles':'|'.join('File:'+x for x in names.values())})
r=urllib.request.urlopen(urllib.request.Request('https://commons.wikimedia.org/w/api.php?'+q,headers={'User-Agent':'FoodyAssetAudit/1.1'}),timeout=25)
Path('artifacts/photo-metadata.json').write_bytes(r.read())
print('metadata saved')
