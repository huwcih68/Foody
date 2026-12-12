from pathlib import Path
import cv2,numpy as np
from PIL import Image,ImageDraw,ImageFilter,ImageOps
root=Path('artifacts/category-originals'); out=Path('artifacts/category-candidates');out.mkdir(exist_ok=True)
# Full plate boundary traced from real source, unlike a circular display mask.
spec={'local':('Com-Tam-2008.jpg',[(.50,.032),(.29,.04),(.12,.16),(.073,.35),(.073,.58),(.17,.78),(.38,.93),(.63,.94),(.82,.82),(.92,.62),(.94,.38),(.85,.15),(.67,.05)]),'lunch':('Cơm Tấm Bì Sườn Chả.jpg',None),'breakfast':('Pho in Saigon.jpg',None)}
for key,(name,pts) in spec.items():
 im=Image.open(root/name).convert('RGB'); w,h=im.size
 if pts:
  # GrabCut foreground includes the plate; the polygon initializes a semantic object boundary.
  a=np.array(im); mask=np.zeros((h,w),np.uint8);poly=np.array([(int(x*w),int(y*h)) for x,y in pts],np.int32);cv2.fillPoly(mask,[poly],cv2.GC_PR_FGD)
  inner=cv2.erode((mask==cv2.GC_PR_FGD).astype(np.uint8),np.ones((15,15),np.uint8));mask[inner==1]=cv2.GC_FGD
  cv2.grabCut(a,mask,None,np.zeros((1,65),np.float64),np.zeros((1,65),np.float64),3,cv2.GC_INIT_WITH_MASK)
  alpha=Image.fromarray(np.where((mask==1)|(mask==3),255,0).astype(np.uint8)).filter(ImageFilter.GaussianBlur(.65))
  result=im.convert('RGBA');result.putalpha(alpha);result.save(out/(key+'.png'))
print('candidate ready')
