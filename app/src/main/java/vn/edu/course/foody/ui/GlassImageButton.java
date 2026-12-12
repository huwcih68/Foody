package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.MotionEvent;
import androidx.appcompat.widget.AppCompatImageButton;
import androidx.dynamicanimation.animation.*;
import vn.edu.course.foody.R;

/** Shared glass control: live optics behind sharp content, directional light and spring release. */
public class GlassImageButton extends AppCompatImageButton {
    private final GlassBackdrop backdrop = new GlassBackdrop(this);
    private final Paint paint = new Paint(3);
    private final Path clip = new Path();
    private final SpringAnimation xSpring = new SpringAnimation(this, SpringAnimation.SCALE_X)
            .setSpring(new SpringForce(1).setStiffness(650).setDampingRatio(.65f));
    private final SpringAnimation ySpring = new SpringAnimation(this, SpringAnimation.SCALE_Y)
            .setSpring(new SpringForce(1).setStiffness(650).setDampingRatio(.65f));
    private float lightX = .3f, lightY = .15f;
    private RadialGradient reflection;
    private final Matrix lightMatrix = new Matrix();
    public GlassImageButton(Context c, AttributeSet a) {
        super(c, a); setBackground(null); setScaleType(ScaleType.CENTER_INSIDE);
        int padding = Math.round(12 * getResources().getDisplayMetrics().density);
        setPadding(padding,padding,padding,padding);
    }
    @Override public void draw(Canvas c) {
        if (GlassBackdrop.capturing) return;
        float w=getWidth(), h=getHeight(), r=Math.min(w,h)/2f;
        clip.rewind(); clip.addRoundRect(0,0,w,h,r,r,Path.Direction.CW);
        c.save(); c.clipPath(clip); backdrop.draw(c);
        paint.setColor(getContext().getColor(R.color.foody_surface)); paint.setAlpha(105); c.drawPath(clip,paint);
        if (reflection == null) reflection = new RadialGradient(0,0,Math.max(w,h),0x90ffffff,0x00ffffff,Shader.TileMode.CLAMP);
        lightMatrix.setTranslate(w*lightX,h*lightY);reflection.setLocalMatrix(lightMatrix);paint.setShader(reflection);
        c.drawPath(clip,paint); paint.setShader(null); c.restore();
        paint.setColor(0x90ffffff); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(getResources().getDisplayMetrics().density);
        c.drawRoundRect(1,1,w-1,h-1,r,r,paint); paint.setStyle(Paint.Style.FILL);
        super.draw(c);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        lightX=Math.max(0,Math.min(1,e.getX()/getWidth())); lightY=Math.max(0,Math.min(1,e.getY()/getHeight()));
        if (FoodyMotion.enabled(getContext())) {
            boolean pressed=e.getActionMasked()==MotionEvent.ACTION_DOWN || e.getActionMasked()==MotionEvent.ACTION_MOVE;
            xSpring.animateToFinalPosition(pressed?.93f:1); ySpring.animateToFinalPosition(pressed?.91f:1);
        }
        invalidate(); return super.onTouchEvent(e);
    }
    @Override public boolean performClick() { return super.performClick(); }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);reflection=null;}
    @Override protected void onAttachedToWindow() {super.onAttachedToWindow();backdrop.attach();}
    @Override protected void onDetachedFromWindow() {backdrop.detach();xSpring.cancel();ySpring.cancel();super.onDetachedFromWindow();}
}
