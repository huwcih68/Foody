package vn.edu.course.foody.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.MotionEvent;
import com.google.android.material.button.MaterialButton;
import vn.edu.course.foody.R;

/** Material text, icon, state and accessibility on a shared optical surface. */
public final class LiquidGlassButton extends MaterialButton {
    private final GlassPress press = new GlassPress(this);
    private boolean primary;

    public LiquidGlassButton(Context context) { this(context, null); }

    public LiquidGlassButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        setStrokeWidth(0);
        setRippleColor(ColorStateList.valueOf(Color.TRANSPARENT));
        setCornerRadius(Math.round(40 * getResources().getDisplayMetrics().density));
        setPrimary(false);
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
        int color = getContext().getColor(primary ? R.color.foody_on_primary : R.color.foody_ink);
        setTextColor(color);
        setIconTint(ColorStateList.valueOf(color));
        invalidate();
    }

    @Override public void draw(Canvas canvas) {
        if (GlassBackdrop.capturing) return;
        if (!isEnabled()) canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), 142);
        press.begin(canvas, primary, 0);
        super.draw(canvas);
        canvas.restore();
        if (!isEnabled()) canvas.restore();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        press.touch(event);
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        press.attach();
    }

    @Override protected void onDetachedFromWindow() {
        press.detach();
        super.onDetachedFromWindow();
    }
}
