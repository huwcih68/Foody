from pathlib import Path
from rembg import new_session, remove
from PIL import Image,ImageDraw
s=new_session('birefnet-general-lite')
source={'breakfast':'foody_pho_sang_real','lunch':'foody_com_co_ba_real','dinner':'foody_pizza_real','drink':'foody_coffee_hy_vong_real','fast':'foody_burger_real'}
out=Path('artifacts/category-candidates');out.mkdir(exist_ok=True)
for key,name in source.items():
 im=Image.open('app/src/main/res/drawable-nodpi/'+name+'.webp'); result=remove(im,session=s);result.save(out/(key+'.png'));print(key,flush=True)
sheet=Image.new('RGB',(900,600),'#ccc');d=ImageDraw.Draw(sheet)
for i,p in enumerate(out.glob('*.png')):
 im=Image.open(p);im.thumbnail((280,260));sheet.paste(im,(i%3*300,i//3*300),im.getchannel('A'));d.text((i%3*300,i//3*300+265),p.stem,fill='black')
sheet.save('artifacts/candidates.jpg')
