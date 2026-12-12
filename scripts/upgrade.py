from pathlib import Path
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
root=Path('app/src/main/res/font')
for name,weight in [('regular',400),('medium',500),('semibold',600),('bold',700)]:
 f=TTFont(root/'lora_variable.ttf'); instantiateVariableFont(f,{'wght':weight},inplace=True).save(root/f'lora_{name}.ttf')
(root/'lora.xml').write_text('''<font-family xmlns:android="http://schemas.android.com/apk/res/android" xmlns:app="http://schemas.android.com/apk/res-auto">'''+''.join(f'<font android:font="@font/lora_{n}" android:fontWeight="{w}" android:fontStyle="normal" app:font="@font/lora_{n}" app:fontWeight="{w}" app:fontStyle="normal" />' for n,w in [('regular',400),('medium',500),('semibold',600),('bold',700)])+'</font-family>')
for p in list(Path('app/src/main/res').rglob('*.xml'))+list(Path('app/src/main/java').rglob('*.java')):
 s=p.read_text(encoding='utf-8'); n=s.replace('be_vietnam_pro','lora');
 if n!=s: p.write_text(n,encoding='utf-8')
(root/'lora_variable.ttf').unlink()
