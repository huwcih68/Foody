from pathlib import Path
p=Path('app/src/main/java/vn/edu/course/foody/ui/GlassBackdrop.java')
s=p.read_text(); a=s.index('new RuntimeShader("""'); b=s.index('""");',a)+5
shader='uniform shader content; uniform float2 size; half4 main(float2 p) { float2 uv = p / size; float2 edge = pow(abs(uv - 0.5) * 2.0, float2(6.0)); float2 offset = (uv - 0.5) * edge * 5.0; return content.eval(clamp(p + offset, float2(0.0), size)); }'
s=s[:a]+'new RuntimeShader("'+shader+'")'+s[b:]; p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/LiquidBottomNavigationView.java'); s=p.read_text(); s=s.replace('super.onDraw(c);','super.onDraw(c);\n        if (GlassBackdrop.capturing) return;')
s=s.replace('c.save(); glassClip.rewind(); glassClip.addRoundRect(dp(1), dp(4), getWidth() - dp(1), getHeight() - dp(4), dp(42), dp(42), Path.Direction.CW);','buildSurface();\n        c.save();')
s=s.replace('205 : 245','88 : 220'); s=s.replace('c.drawRoundRect(dp(1), dp(4), getWidth() - dp(1), getHeight() - dp(4), dp(42), dp(42), surface);','c.drawPath(glassClip, surface);'); s=s.replace('c.drawRoundRect(dp(1), dp(4), getWidth() - dp(1), getHeight() - dp(4), dp(42), dp(42), edge);','edge.setAlpha(160); c.drawPath(glassClip, edge);'); s=s.replace('for (int i = 0; i < 4; i++) c.drawCircle(center(i), dp(39), dp(22), idle);','')
s=s.replace('    private float center(int i)', '''    // One continuous contour; the same head/tail coordinates drive droplet and Gaussian bulge.
    private void buildSurface() {
        float left = dp(1), right = getWidth() - dp(1), top = dp(10), bottom = getHeight() - dp(10);
        float radius = (bottom - top) / 2;
        float startX = left + radius, endX = right - radius;
        glassClip.rewind(); glassClip.moveTo(startX, top - bulge(startX));
        for (float x = startX + dp(3); x < endX; x += dp(3)) glassClip.lineTo(x, top - bulge(x));
        glassClip.lineTo(endX, top - bulge(endX));
        glassClip.cubicTo(right, top, right, bottom, endX, bottom + bulge(endX));
        for (float x = endX - dp(3); x > startX; x -= dp(3)) glassClip.lineTo(x, bottom + bulge(x));
        glassClip.lineTo(startX, bottom + bulge(startX));
        glassClip.cubicTo(left, bottom, left, top, startX, top - bulge(startX)); glassClip.close();
    }
    private float bulge(float x) {
        float distance = (x - headX) / dp(30);
        float speed = Math.min(1, Math.abs(headX - tailX) / dp(60));
        return dp(3 + 4 * speed) * (float) Math.exp(-.5f * distance * distance);
    }
    @Override public void draw(Canvas c) { if (!GlassBackdrop.capturing) super.draw(c); }
    private float center(int i)''')
p.write_text(s)
# Keep font/button metrics central. No offsets that conceal vector or inset problems.
p=Path('app/src/main/res/values/foody_styles.xml'); s=p.read_text();
for name in ['FoodyPrimaryButton','FoodySecondaryButton']:
 pos=s.index('>',s.index('<style name="'+name+'"'))+1
 s=s[:pos]+'''\n        <item name="android:gravity">center</item>
        <item name="android:includeFontPadding">true</item>
        <item name="android:letterSpacing">0</item>
        <item name="iconGravity">textStart</item>
        <item name="iconPadding">8dp</item>'''+s[pos:]
s=s.replace('<item name="chipMinHeight">36dp</item>','<item name="chipMinHeight">48dp</item>');p.write_text(s)
# A resource-backed icon must have symmetric optical bounds.
for name in ['ic_tab_saved','ic_tab_saved_filled']:
 p=Path('app/src/main/res/drawable/'+name+'.xml'); s=p.read_text(); import re
 s=re.sub(r'android:pathData="[^"]+"','android:pathData="M12,20 C10,18.5 3,13.8 3,8.5 C3,3.8 9,2.8 12,6.5 C15,2.8 21,3.8 21,8.5 C21,13.8 14,18.5 12,20 Z"',s);p.write_text(s)
