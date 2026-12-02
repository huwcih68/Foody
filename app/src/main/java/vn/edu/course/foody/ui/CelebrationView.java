package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** A small, non-interactive burst used for rating sparkles and review confirmation. */
public final class CelebrationView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] colors = {0xFFF6A15E, 0xFFE77378, 0xFFFFC47C, 0xFFF18C96};
    private ValueAnimator animator;
    private float centerX;
    private float centerY;
    private float progress = 1f;
    private boolean confetti;

    public CelebrationView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClickable(false);
    }

    public void burst(float x, float y, boolean confetti) {
        if (!FoodyMotion.enabled(getContext())) return;
        if (animator != null) animator.cancel();
        centerX = x;
        centerY = y;
        this.confetti = confetti;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(confetti ? 650 : 420);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(value -> {
            progress = (float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (progress >= 1f) return;
        int count = confetti ? 18 : 8;
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count - Math.PI / 2;
            float distance = (confetti ? 19 : 7) * density
                    + progress * (confetti ? 105 : 23) * density;
            float x = centerX + (float) Math.cos(angle) * distance;
            float y = centerY + (float) Math.sin(angle) * distance
                    + (confetti ? progress * progress * 20 * density : 0);
            paint.setColor(colors[i % colors.length]);
            paint.setAlpha(Math.round(255 * (1f - progress)));
            if (confetti) {
                canvas.save();
                canvas.rotate(i * 29f + progress * 125f, x, y);
                float width = (i % 3 == 0 ? 5 : 3) * density;
                canvas.drawRoundRect(x - width, y - 2 * density,
                        x + width, y + 2 * density, density, density, paint);
                canvas.restore();
            } else {
                float radius = (i % 2 == 0 ? 2.8f : 1.8f) * density * (1f - .4f * progress);
                canvas.drawCircle(x, y, radius, paint);
            }
        }
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }
}
