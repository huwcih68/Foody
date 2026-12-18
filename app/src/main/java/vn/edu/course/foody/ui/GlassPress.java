package vn.edu.course.foody.ui;

import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import vn.edu.course.foody.R;

/** Deform the painted surface and its content together, leaving the hit area and layout fixed. */
final class GlassPress {
    private static final FloatPropertyCompat<GlassPress> PRESS =
            new FloatPropertyCompat<GlassPress>("glass pressure") {
        @Override public float getValue(GlassPress p) { return p.pressure; }
        @Override public void setValue(GlassPress p, float value) {
            p.pressure = value;
            p.view.invalidate();
        }
    };

    private final View view;
    private final GlassBackdrop backdrop;
    private final RectF bounds = new RectF();
    private final Paint accent = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SpringAnimation spring = new SpringAnimation(this, PRESS)
            .setMinimumVisibleChange(.003f)
            .setSpring(new SpringForce(0f).setStiffness(FoodyMotion.STIFFNESS).setDampingRatio(FoodyMotion.DAMPING));
    private final Runnable swell = () -> spring.animateToFinalPosition(.52f);
    private final float density;
    private final int inset;
    private float lightX = .28f, lightY = .18f, pressure, stretchX, stretchY;
    private float lastX, lastY;
    private long lastTime;
    private boolean held;

    GlassPress(View view) {
        this.view = view;
        density = view.getResources().getDisplayMetrics().density;
        inset = Math.round(1.5f * density);
        backdrop = new GlassBackdrop(view);
        int minimum = Math.round(48f * density);
        view.setMinimumWidth(Math.max(minimum, view.getMinimumWidth()));
        view.setMinimumHeight(Math.max(minimum, view.getMinimumHeight()));
        view.setStateListAnimator(null);
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View control, Outline outline) {
                int w = control.getWidth(), h = control.getHeight();
                if (w <= 2 * inset || h <= 2 * inset) return;
                outline.setRoundRect(inset, inset, w - inset, h - inset, Math.min(w, h) * .5f - inset);
                outline.setAlpha(GlassBackdrop.SHADOW_ALPHA);
            }
        });
        view.setElevation(GlassBackdrop.SHADOW_DP * density);
    }

    void touch(MotionEvent event) {
        int action = event.getActionMasked();
        if (!view.isEnabled()) {
            if (held) reset();
            return;
        }
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            float x = event.getX(), y = event.getY();
            lightX = unit(x / Math.max(1, view.getWidth()));
            lightY = unit(y / Math.max(1, view.getHeight()));
            if (action == MotionEvent.ACTION_DOWN) {
                held = true;
                stretchX = stretchY = 0;
                view.removeCallbacks(swell);
                if (FoodyMotion.enabled(view.getContext())) {
                    spring.animateToFinalPosition(-1f);
                    view.postDelayed(swell, FoodyMotion.PRESS);
                }
            } else {
                float frame = Math.max(8f, event.getEventTime() - lastTime) * density;
                stretchX = unit(Math.abs(x - lastX) / frame);
                stretchY = unit(Math.abs(y - lastY) / frame);
            }
            lastX = x;
            lastY = y;
            lastTime = event.getEventTime();
            view.invalidate();
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            held = false;
            view.removeCallbacks(swell);
            if (FoodyMotion.enabled(view.getContext())) spring.animateToFinalPosition(0);
            else reset();
            view.invalidate();
        }
    }

    void begin(Canvas canvas, boolean primary, float pulse) {
        boolean checked = view instanceof LiquidGlassButton
                && (view.isSelected() || ((LiquidGlassButton) view).isChecked());
        float w = view.getWidth(), h = view.getHeight();
        float stretch = (stretchX - stretchY) * Math.abs(pressure) * .024f;
        canvas.save();
        // A long label has less room to swell than a round control. Keep the rim inside the view.
        float roomX = 2.8f * density / Math.max(1, w);
        float roomY = 2.8f * density / Math.max(1, h);
        canvas.scale(1 + Math.max(-.06f, Math.min(roomX, .052f * pressure + stretch)),
                1 + Math.max(-.06f, Math.min(roomY, .061f * pressure - stretch)), w * .5f, h * .5f);
        bounds.set(inset, inset, w - inset, h - inset);
        float radius = Math.min(bounds.width(), bounds.height()) * .5f;
        float energy = unit(Math.max(held || view.isPressed() ? .85f : 0f,
                Math.max(Math.abs(pressure), pulse)));
        backdrop.draw(canvas, bounds, radius, GlassBackdrop.Material.BUTTON,
                .28f + (lightX - .28f) * energy, .18f + (lightY - .18f) * energy, energy);
        if (primary || view.isFocused() || pulse > 0 || checked) {
            accent.setColor(view.getContext().getColor(primary ? R.color.foody_primary : R.color.foody_accent));
            accent.setStyle(Paint.Style.FILL);
            accent.setAlpha(primary ? (int) (231 - 21 * energy)
                    : Math.round(60f * pulse + (checked ? 55f : 0)));
            bounds.inset(.8f * density, .8f * density);
            canvas.drawRoundRect(bounds, radius, radius, accent);
            if (view.isFocused()) {
                accent.setColor(view.getContext().getColor(R.color.foody_ink));
                accent.setStrokeWidth(2 * density);
                accent.setStyle(Paint.Style.STROKE);
                canvas.drawRoundRect(bounds, radius, radius, accent);
            }
        }
    }

    private static float unit(float value) { return Math.max(0f, Math.min(value, 1f)); }

    void reset() {
        view.removeCallbacks(swell);
        spring.cancel();
        held = false;
        pressure = stretchX = stretchY = 0;
    }

    void attach() { backdrop.attach(); }
    void detach() { reset(); backdrop.detach(); }
}
