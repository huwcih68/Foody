from PIL import Image, ImageDraw, ImageFont, ImageFilter
from pathlib import Path
A=Path('design/category-refresh/assets'); OUT=Path('design/category-refresh');
font='/Windows/Fonts/Arial.ttf'; bold='/Windows/Fonts/Arialbd.ttf'
def f(p,s):
 try:return ImageFont.truetype(p,s)
 except:return ImageFont.load_default()
items=['breakfast','local','drink','fast','lunch','dinner']
colors=['#fff8f3','#fff4e8','#f4f7e9']
# A: orbit / carousel
im=Image.new('RGB',(900,1200),colors[0]); d=ImageDraw.Draw(im); d.text((62,55),'Danh mục',font=f(bold,46),fill='#111111'); d.text((62,120),'Chạm để chọn • vòng xoay món thật',font=f(font,24),fill='#75645c')
for i,n in enumerate(items):
 x=60+i*155; y=int(330+abs(i-2.5)*24); pic=Image.open(A/(n+'.png')).resize((180,180)); im.paste(pic,(x,y),pic); d.rounded_rectangle((x-4,y-4,x+184,y+184),22,outline='#c44832',width=3 if i==2 else 1)
d.ellipse((300,265,600,565),outline='#c44832',width=5); d.text((345,620),'Bữa sáng',font=f(bold,32),fill='#111111'); d.text((75,1060),'A  •  Vòng xoay món ăn tách nền',font=f(bold,26),fill='#c44832'); im.save(OUT/'direction-a-carousel.png')
# B hero
im=Image.new('RGB',(900,1200),colors[1]); d=ImageDraw.Draw(im); d.text((62,55),'Danh mục hôm nay',font=f(bold,46),fill='#111111'); d.text((62,120),'Mỗi lựa chọn có một món đại diện',font=f(font,24),fill='#75645c')
for j,n in enumerate(['breakfast','drink','dinner']):
 x=70+j*270; y=270; d.rounded_rectangle((x,y,x+240,y+540),28,fill='#ffffff',outline='#f0d6c8',width=2); pic=Image.open(A/(n+'.png')).resize((225,225)); im.paste(pic,(x+8,y+35),pic); d.text((x+24,y+300),['Bữa sáng','Đồ uống','Bữa tối'][j],font=f(bold,27),fill='#111111'); d.text((x+24,y+350),'Xem quán gần bạn',font=f(font,19),fill='#75645c'); d.ellipse((x+24,y+425,x+64,y+465),fill='#c44832')
d.text((62,1060),'B  •  Thẻ món chính lớn',font=f(bold,26),fill='#c44832'); im.save(OUT/'direction-b-cards.png')
# C grid
im=Image.new('RGB',(900,1200),colors[2]); d=ImageDraw.Draw(im); d.text((62,55),'Khám phá theo vị',font=f(bold,46),fill='#111111'); d.text((62,120),'Lưới món gọn, xem nhanh danh mục',font=f(font,24),fill='#75645c')
for i,n in enumerate(items):
 x=70+(i%2)*390; y=250+(i//2)*240; d.rounded_rectangle((x,y,x+350,y+200),24,fill='#ffffff'); pic=Image.open(A/(n+'.png')).resize((170,170)); im.paste(pic,(x+12,y+15),pic); d.text((x+195,y+65),['Bữa sáng','Món Việt','Đồ uống','Ăn nhanh','Bữa trưa','Bữa tối'][i],font=f(bold,26),fill='#111111'); d.text((x+195,y+105),'Xoay để xem thêm',font=f(font,18),fill='#75645c')
d.text((62,1060),'C  •  Lưới danh mục nhẹ và rõ',font=f(bold,26),fill='#3f6653'); im.save(OUT/'direction-c-grid.png')
