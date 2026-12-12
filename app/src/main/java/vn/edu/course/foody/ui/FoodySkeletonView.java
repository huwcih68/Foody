package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;
import vn.edu.course.foody.R;

/** Lightweight loading surface, with no work scheduled when hidden or detached. */
public final class FoodySkeletonView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator shimmer;
    private float phase;
    private LinearGradient gradient;
    private final Matrix shimmerMatrix = new Matrix();
    public FoodySkeletonView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setContentDescription(context.getString(R.string.loading_content));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float d = getResources().getDisplayMetrics().density;
        paint.setShader(null); paint.setColor(getContext().getColor(R.color.foody_surface));
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        paint.setColor(getContext().getColor(R.color.foody_line));
        if (shimmer != null) {
            float x = (phase * 2 - .5f) * getWidth();
            shimmerMatrix.setTranslate(x,0); gradient.setLocalMatrix(shimmerMatrix);paint.setShader(gradient);
        }
        for (float y = 12*d; y < getHeight(); y += 300*d) {
            canvas.drawRoundRect(0, y, getWidth(), y + 190*d, 24*d, 24*d, paint);
            canvas.drawRoundRect(12*d, y + 208*d, getWidth()*.72f, y + 230*d, 6*d, 6*d, paint);
            canvas.drawRoundRect(12*d, y + 244*d, getWidth()*.5f, y + 258*d, 6*d, 6*d, paint);
        }
        paint.setShader(null);
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh) {
        super.onSizeChanged(w,h,ow,oh);
        gradient=new LinearGradient(-w/2f,0,w/2f,0,new int[]{getContext().getColor(R.color.foody_line),getContext().getColor(R.color.foody_background),getContext().getColor(R.color.foody_line)},null,Shader.TileMode.CLAMP);
    }
    private void sync() {
        boolean active = isAttachedToWindow() && isShown() && getWindowVisibility() == VISIBLE && FoodyMotion.enabled(getContext());
        if (!active && shimmer != null) { shimmer.cancel(); shimmer = null; invalidate(); }
        if (active && shimmer == null) {
            shimmer = ValueAnimator.ofFloat(0, 1); shimmer.setDuration(1200); shimmer.setRepeatCount(ValueAnimator.INFINITE);
            shimmer.addUpdateListener(a -> { phase = (float) a.getAnimatedValue(); invalidate(); }); shimmer.start();
        }
    }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); sync(); }
    @Override protected void onDetachedFromWindow() { if (shimmer != null) { shimmer.cancel(); shimmer = null; } super.onDetachedFromWindow(); }
    @Override protected void onVisibilityChanged(View changed, int visibility) { super.onVisibilityChanged(changed, visibility); sync(); }
    @Override protected void onWindowVisibilityChanged(int visibility) { super.onWindowVisibilityChanged(visibility); sync(); }
}
