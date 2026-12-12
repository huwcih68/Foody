from pathlib import Path
from PIL import Image,ImageFilter,ImageDraw,ImageOps
import cv2,numpy as np,json,re,html
out=Path('app/src/main/res/drawable-nodpi')
candidates=Path('artifacts/category-candidates')
# Restore the complete red plate via its observed boundary, including its original food silhouette.
im=Image.open('artifacts/category-originals/Cơm Tấm Bì Sườn Chả.jpg').convert('RGB');a=np.array(im); hsv=cv2.cvtColor(a,cv2.COLOR_RGB2HSV)
m=(((hsv[:,:,0]<14)|(hsv[:,:,0]>165))&(hsv[:,:,1]>70)&(hsv[:,:,2]>40)).astype(np.uint8)*255
cs,_=cv2.findContours(m,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_SIMPLE);hull=cv2.convexHull(max(cs,key=cv2.contourArea));mask=np.zeros_like(m);cv2.fillConvexPoly(mask,hull,255)
fg=Image.open(candidates/'lunch.png').convert('RGBA').resize(im.size,Image.Resampling.LANCZOS);alpha=np.maximum(np.array(fg.getchannel('A')),mask);fg=im.convert('RGBA');fg.putalpha(Image.fromarray(alpha).filter(ImageFilter.GaussianBlur(.5)));fg.save(candidates/'lunch.png')
# Accept four repaired photographs. Coffee rim and pizza utensil still need better sources.
keys=['local','lunch','fast','breakfast']
for key in keys:
 im=Image.open(candidates/(key+'.png')).convert('RGBA');box=im.getchannel('A').getbbox();im=im.crop(box);im=ImageOps.contain(im,(432,432),Image.Resampling.LANCZOS);canvas=Image.new('RGBA',(512,512));canvas.alpha_composite(im,((512-im.width)//2,(512-im.height)//2));canvas.save(out/('category_cutout_'+key+'.webp'),format='WEBP',quality=94,method=6)
 canvas.filter(ImageFilter.GaussianBlur(5)).save(out/('category_cutout_'+key+'_depth.webp'),format='WEBP',quality=90,method=6)
# Review every asset, including those retained, against light/dark/checker backgrounds.
sheet=Image.new('RGB',(900,6*300),'white');draw=ImageDraw.Draw(sheet)
for i,key in enumerate(['local','fast','drink','breakfast','lunch','dinner']):
 im=Image.open(out/('category_cutout_'+key+'.webp')).convert('RGBA');im.thumbnail((260,260))
 for j,color in enumerate(['#f5f3f4','#211b20','#dddddd']):
  x=j*300;y=i*300;draw.rectangle((x,y,x+299,y+299),fill=color)
  if j==2:
   for yy in range(y,y+300,20):
    for xx in range(x,x+300,20):
     if ((xx-x)//20+(yy-y)//20)%2:draw.rectangle((xx,yy,xx+19,yy+19),fill='#aaaaaa')
  sheet.paste(im,(x+(300-im.width)//2,y+12),im.getchannel('A'));draw.text((x+10,y+275),key,fill='#888888')
sheet.save('artifacts/category-alpha-review.jpg')
# Attribution is bundled with the application, not just a development note.
metadata=json.loads(Path('artifacts/photo-metadata.json').read_text())['query']['pages'];lines=['# Food category photography','Background removed, cropped and resized for Foody. Source licenses remain applicable.']
for p in metadata.values():
 info=p['imageinfo'][0];meta=info.get('extmetadata',{});clean=lambda k:html.unescape(re.sub('<[^>]+>',' ',meta.get(k,{}).get('value','')))
 lines += ['',p['title'],info['descriptionurl'],clean('Artist'),clean('LicenseShortName')+' '+clean('LicenseUrl')]
Path('licenses/Category-photos.txt').write_text('\n'.join(lines),encoding='utf8');Path('app/src/main/assets').mkdir(exist_ok=True);Path('app/src/main/assets/photo_credits.txt').write_text('\n'.join(lines),encoding='utf8')
