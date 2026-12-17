package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.animation.PathInterpolator;
import androidx.core.graphics.ColorUtils;
import vn.edu.course.foody.R;

/** The holder identity, not its position, determines whether a change should animate. */
public final class FavoriteGlassButton extends GlassImageButton {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path heart = new Path();
    private final ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
    private final int outline, fillColor;
    private long restaurantId;
    private float fill, pulse, initial;
    private boolean bound, saved;

    public FavoriteGlassButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImageDrawable(null);
        outline = context.getColor(R.color.foody_ink);
        fillColor = context.getColor(R.color.foody_accent);
        ink.setStrokeWidth(1.85f);
        ink.setStrokeJoin(Paint.Join.ROUND);
        heart.moveTo(12, 20.5f);
        heart.cubicTo(10, 19, 2.5f, 14, 2.5f, 8.5f);
        heart.cubicTo(2.5f, 3.3f, 9, 2.5f, 12, 6.3f);
        heart.cubicTo(15, 2.5f, 21.5f, 3.3f, 21.5f, 8.5f);
        heart.cubicTo(21.5f, 14, 14, 19, 12, 20.5f);
        heart.close();
        animator.setInterpolator(new PathInterpolator(.3f, 0, .2f, 1f));
        animator.addUpdateListener(a -> {
            float progress = a.getAnimatedFraction();
            fill = initial + ((saved ? 1f : 0f) - initial) * progress;
            pulse = (float) Math.sin(progress * Math.PI);
            invalidate();
        });
    }

    public void bind(long id, boolean value) {
        boolean same = bound && restaurantId == id;
        if (same && saved == value) return;
        animator.cancel();
        restaurantId = id;
        bound = true;
        saved = value;
        setSelected(value);
        setContentDescription(getContext().getString(value ? R.string.remove_favorite : R.string.save_favorite));
        if (same && isShown() && FoodyMotion.enabled(getContext())) {
            initial = fill;
            animator.setDuration(saved ? 285 : 205);
            animator.start();
        } else {
            resetPress();
            settle();
        }
    }

    @Override public boolean performClick() {
        if (isEnabled()) FoodyMotion.confirm(this);
        return super.performClick();
    }

    @Override float pulse() { return pulse; }

    @Override protected void onDraw(Canvas canvas) {
        float scale = getResources().getDisplayMetrics().density * (1f + (saved ? .18f : -.09f) * pulse);
        canvas.save();
        canvas.translate(getWidth() * .5f, getHeight() * .5f);
        canvas.scale(scale, scale);
        canvas.translate(-12f, -12f);
        ink.setColor(fillColor);
        ink.setStyle(Paint.Style.FILL);
        ink.setAlpha(Math.round(255 * fill));
        canvas.drawPath(heart, ink);
        ink.setColor(ColorUtils.blendARGB(outline, fillColor, .3f * fill));
        ink.setStyle(Paint.Style.STROKE);
        canvas.drawPath(heart, ink);
        canvas.restore();
    }

    private void settle() {
        fill = saved ? 1f : 0f;
        pulse = 0;
        invalidate();
    }

    @Override protected void onDetachedFromWindow() {
        animator.cancel();
        settle();
        super.onDetachedFromWindow();
    }
}
