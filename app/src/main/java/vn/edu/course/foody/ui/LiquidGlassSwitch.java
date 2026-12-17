package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.google.android.material.materialswitch.MaterialSwitch;

import vn.edu.course.foody.R;

/** Keep native SwitchCompat touch, fling, accessibility and checked-state semantics. */
public final class LiquidGlassSwitch extends MaterialSwitch {
    private final GlassBackdrop backdrop = new GlassBackdrop(this);
    private final RectF track = new RectF();
    private final RectF lens = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density = getResources().getDisplayMetrics().density;
    private final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
    private final int off = ColorUtils.blendARGB(getContext().getColor(R.color.foody_background),
            getContext().getColor(R.color.foody_ink), .48f);
    private final int on = getContext().getColor(R.color.foody_accent);
    private final int onThumb = getContext().getColor(R.color.foody_on_primary);
    private final SpringAnimation travel = spring(270f, .72f);
    private final SpringAnimation swell = spring(485f, .77f);
    private float position, pressure, downX, lightX = .3f;
    private boolean tracking, dragging;

    public LiquidGlassSwitch(Context context, AttributeSet attrs) {
        super(context, attrs);
        // Transparent native drawables still supply layout, thumb bounds and the drag range.
        setTrackDecorationDrawable(null);
        setThumbIconDrawable(null);
        setThumbTintList(null);
        setTrackTintList(null);
        setTrackDrawable(spacer(64, 30));
        setThumbDrawable(spacer(32, 24));
        setSwitchPadding(Math.round(12 * density));
        setPaddingRelative(getPaddingStart(), getPaddingTop(), Math.round(5 * density), getPaddingBottom());
        setTextColor(context.getColor(R.color.foody_ink));
        travel.addUpdateListener((a, value, velocity) -> {
            position = value;
            backdrop.contentChanged();
            invalidate();
        });
        swell.addUpdateListener((a, value, velocity) -> {
            pressure = value;
            invalidate();
        });
        position = isChecked() ? 1 : 0;
    }

    private static SpringAnimation spring(float stiffness, float damping) {
        return new SpringAnimation(new FloatValueHolder()).setMinimumVisibleChange(.002f)
                .setSpring(new SpringForce().setStiffness(stiffness).setDampingRatio(damping));
    }

    private GradientDrawable spacer(int width, int height) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.TRANSPARENT);
        drawable.setSize(Math.round(width * density), Math.round(height * density));
        return drawable;
    }

    @Override public void setChecked(boolean checked) {
        super.setChecked(checked);
        // CompoundButton calls setChecked from its constructor, before our springs exist.
        if (travel != null && !dragging) settle();
    }

    private void settle() {
        float target = isChecked() ? 1 : 0;
        if (isLaidOut() && isShown() && FoodyMotion.enabled(getContext())) {
            if (!travel.isRunning()) travel.setStartValue(position);
            if (position != target || travel.isRunning()) travel.animateToFinalPosition(target);
        } else {
            travel.cancel();
            position = target;
            backdrop.contentChanged();
            invalidate();
        }
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (!isEnabled()) return super.dispatchTouchEvent(event);
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = event.getX();
            tracking = track.contains(downX, event.getY());
            if (FoodyMotion.enabled(getContext())) {
                if (!swell.isRunning()) swell.setStartValue(pressure);
                swell.animateToFinalPosition(1);
            }
        } else if (action == MotionEvent.ACTION_MOVE && tracking && Math.abs(event.getX() - downX) > slop) {
            dragging = true;
            backdrop.contentChanged();
            travel.cancel();
        }
        if (tracking) lightX = clamp((event.getX() - track.left) / track.width());
        // SwitchCompat retains control of drag thresholds, flings and performClick().
        boolean handled = super.dispatchTouchEvent(event);
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
            tracking = dragging = false;
            settle();
            if (FoodyMotion.enabled(getContext())) swell.animateToFinalPosition(0);
            else { swell.cancel(); pressure = 0; }
        }
        invalidate();
        return handled;
    }

    @Override public boolean performClick() {
        if (isEnabled()) FoodyMotion.confirm(this);
        return super.performClick();
    }

    @Override public void draw(Canvas canvas) {
        super.draw(canvas);
        Rect bounds = getTrackDrawable().getBounds();
        if (bounds.isEmpty()) return;
        track.set(bounds);
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        if (dragging && !GlassBackdrop.capturing) {
            Rect thumb = getThumbDrawable().getBounds();
            float fraction = clamp((thumb.left - track.left) / Math.max(1, track.width() - thumb.width()));
            position = rtl ? 1 - fraction : fraction;
        }
        float p = clamp(position);
        float energy = Math.max(clamp(pressure), 4 * p * (1 - p));
        float railRadius = track.height() * .5f;
        if (!GlassBackdrop.capturing) {
            backdrop.draw(canvas, track, railRadius, GlassBackdrop.Material.BUTTON, lightX, .2f, energy);
        }
        paint.setColor(ColorUtils.blendARGB(off, on, p));
        paint.setAlpha(isEnabled() ? 192 : 105);
        canvas.drawRoundRect(track, railRadius, railRadius, paint);
        // Include only the rail in the scene. The knob refracts its actual colour and ends.
        if (GlassBackdrop.capturing) return;
        float radius = track.height() * (.42f + .14f * energy);
        float half = track.width() * (.27f + .065f * energy);
        float travelX = track.width() * .39f;
        float cx = track.centerX() + (rtl ? -1 : 1) * travelX * (position - .5f);
        float cy = track.centerY();
        lens.set(cx - half, cy - radius, cx + half, cy + radius);
        // The moving lens sheds most of its frost. Leave a transparent band around the centre
        // so a stationary switch keeps the same curved edge and specular response as a button.
        backdrop.draw(canvas, lens, radius, GlassBackdrop.Material.BUTTON, lightX, .18f, energy);
        lens.inset(1.65f * density, 1.65f * density);
        paint.setColor(ColorUtils.blendARGB(Color.WHITE, onThumb, p));
        paint.setAlpha(Math.round((isEnabled() ? 167 : 98) * (1 - .78f * energy)));
        canvas.drawRoundRect(lens, radius, radius, paint);
    }

    private static float clamp(float value) { return Math.max(0, Math.min(1, value)); }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        backdrop.attach();
    }

    @Override protected void onDetachedFromWindow() {
        travel.cancel();
        swell.cancel();
        tracking = dragging = false;
        position = isChecked() ? 1 : 0;
        pressure = 0;
        backdrop.detach();
        super.onDetachedFromWindow();
    }
}
