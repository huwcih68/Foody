package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import vn.edu.course.foody.R;

/** Same outline geometry for both states; filling is continuous even if a write triggers rebinding. */
public final class FavoriteGlassButton extends GlassImageButton {
    private final Paint ink = new Paint(3);
    private final Path heart = new Path();
    private final Matrix matrix = new Matrix();
    private ValueAnimator fillAnimator;
    private float fill;
    private boolean bound, saved;
    public FavoriteGlassButton(Context c, AttributeSet a) { super(c,a); setImageDrawable(null); }
    public void setSaved(boolean value) {
        if (bound && saved==value) return;
        saved=value;
        if (fillAnimator!=null) fillAnimator.cancel();
        if (!bound || !FoodyMotion.enabled(getContext())) {fill=value?1:0;invalidate();}
        else {
            fillAnimator=ValueAnimator.ofFloat(fill,value?1:0);fillAnimator.setDuration(value?230:160);
            fillAnimator.addUpdateListener(v->{fill=(float)v.getAnimatedValue();invalidate();});fillAnimator.start();
        }
        bound=true;setSelected(value);
    }
    @Override protected void onDraw(Canvas c) {
        float d=getResources().getDisplayMetrics().density;
        heart.rewind();heart.moveTo(12,20);heart.cubicTo(10,18.5f,3,13.8f,3,8.5f);
        heart.cubicTo(3,3.8f,9,2.8f,12,6.5f);heart.cubicTo(15,2.8f,21,3.8f,21,8.5f);
        heart.cubicTo(21,13.8f,14,18.5f,12,20);heart.close();
        float size=24*d*(1+.1f*(float)Math.sin(fill*Math.PI));
        matrix.reset();matrix.setScale(size/24,size/24);matrix.postTranslate((getWidth()-size)/2,(getHeight()-size)/2);heart.transform(matrix);
        ink.setColor(getContext().getColor(R.color.foody_accent));ink.setStyle(Paint.Style.FILL);ink.setAlpha(Math.round(255*fill));c.drawPath(heart,ink);
        ink.setAlpha(255);ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(1.8f*d);ink.setStrokeJoin(Paint.Join.ROUND);c.drawPath(heart,ink);
    }
    @Override protected void onDetachedFromWindow(){if(fillAnimator!=null)fillAnimator.cancel();super.onDetachedFromWindow();}
}
