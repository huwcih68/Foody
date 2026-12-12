from PIL import Image,ImageDraw,ImageFilter,ImageOps
from pathlib import Path
import numpy as np
# Trace the visible front pizza's irregular crust, following the photographed silhouette.
p=Path('artifacts/category-candidates/dinner.png');im=Image.open(p).convert('RGBA');w,h=im.size
pts=np.array([(250,247),(306,251),(360,278),(399,316),(423,356),(448,399),(474,428),(471,447),(456,466),(451,512),(427,560),(391,603),(343,629),(283,641),(225,627),(165,608),(107,581),(58,544),(30,495),(24,446),(40,393),(63,350),(101,305),(148,279),(201,261)],float)/[490,650]*[w,h]
curve=[]
for i in range(len(pts)):
 p0,p1,p2,p3=[pts[j%len(pts)] for j in [i-1,i,i+1,i+2]]
 for t in np.linspace(0,1,12,endpoint=False):curve.append(tuple((.5*((2*p1)+(-p0+p2)*t+(2*p0-5*p1+4*p2-p3)*t*t+(-p0+3*p1-3*p2+p3)*t*t*t)).tolist()))
mask=Image.new('L',im.size);ImageDraw.Draw(mask).polygon(curve,fill=255);im.putalpha(mask.filter(ImageFilter.GaussianBlur(.6)));im.save(p)
# Generate a complete coffee filter and glass, rather than accepting the cropped straw source.
from rembg import new_session,remove
s=new_session('birefnet-general-lite');photo=ImageOps.exif_transpose(Image.open('artifacts/category-originals/Vietnamese iced coffee - Jan 31, 2018.jpg'));photo.thumbnail((1000,1000));remove(photo,session=s).save('artifacts/category-candidates/drink.png')
for key in ['dinner','drink']:
 im=Image.open('artifacts/category-candidates/'+key+'.png').convert('RGBA');im=im.crop(im.getchannel('A').getbbox());im=ImageOps.contain(im,(432,432),Image.Resampling.LANCZOS);canvas=Image.new('RGBA',(512,512));canvas.alpha_composite(im,((512-im.width)//2,(512-im.height)//2));root=Path('app/src/main/res/drawable-nodpi');canvas.save(root/('category_cutout_'+key+'.webp'),quality=94,method=6);canvas.filter(ImageFilter.GaussianBlur(5)).save(root/('category_cutout_'+key+'_depth.webp'),quality=90,method=6)
print('installed final two',flush=True)
