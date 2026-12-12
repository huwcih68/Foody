from PIL import Image,ImageOps
from rembg import new_session,remove
from pathlib import Path
s=new_session('birefnet-general-lite')
for key,pattern in [('drink','Ly p*'),('dinner','Pizza Margherita01*')]:
 p=next(Path('artifacts/category-originals').glob(pattern));im=ImageOps.exif_transpose(Image.open(p)).convert('RGB');im.thumbnail((1200,1200));im.save('artifacts/'+key+'-full.jpg');remove(im,session=s).save('artifacts/category-candidates/'+key+'.png');print(key,flush=True)
