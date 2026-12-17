package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

/** A floating pane. Children, including editable text, stay on the native foreground layer. */
public class LiquidGlassLayout extends FrameLayout {
    private final GlassBackdrop backdrop = new GlassBackdrop(this);
    private final RectF bounds = new RectF();
    private final float density = getResources().getDisplayMetrics().density;
    private GlassBackdrop.Material material = GlassBackdrop.Material.FIELD;
    private float contact;
    private final androidx.dynamicanimation.animation.SpringAnimation gleam =
            new androidx.dynamicanimation.animation.SpringAnimation(new androidx.dynamicanimation.animation.FloatValueHolder())
                    .setMinimumVisibleChange(.004f)
                    .setSpring(new androidx.dynamicanimation.animation.SpringForce(0).setStiffness(520).setDampingRatio(.8f));
    private float radius = Float.MAX_VALUE, focus, lightX = .27f, lightY = .12f;

    public LiquidGlassLayout(Context context) { this(context, null); }
    public LiquidGlassLayout(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        gleam.addUpdateListener((a, value, velocity) -> { contact = value; invalidate(); });
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, getWidth(), getHeight(), corner());
                outline.setAlpha(.28f);
            }
        });
    }

    void setMaterial(GlassBackdrop.Material material) {
        this.material = material;
        invalidate();
    }

    public void setCornerRadiusDp(float dp) {
        radius = Math.max(0, dp * density);
        invalidateOutline();
        invalidate();
    }

    public void setFocusAmount(float amount) {
        focus = Math.min(1, Math.max(0, amount));
        invalidate();
    }

    private float corner() { return Math.min(radius, Math.min(getWidth(), getHeight()) * .5f); }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN || event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            lightX = event.getX() / Math.max(1, getWidth());
            lightY = event.getY() / Math.max(1, getHeight());
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN && FoodyMotion.enabled(getContext())) {
                gleam.animateToFinalPosition(1);
            }
            invalidate();
        }
        boolean handled = super.dispatchTouchEvent(event);
        if (!handled || event.getActionMasked() == MotionEvent.ACTION_UP || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            if (gleam.isRunning() || contact != 0) gleam.animateToFinalPosition(0);
        }
        return handled;
    }

    @Override public void draw(Canvas canvas) {
        if (!GlassBackdrop.capturing) super.draw(canvas);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        bounds.set(0, 0, getWidth(), getHeight());
        backdrop.draw(canvas, bounds, corner(), material, lightX, lightY, isPressed() ? 1 : Math.max(contact, focus));
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); backdrop.attach(); }
    @Override protected void onDetachedFromWindow() { gleam.cancel(); contact = 0; gleam.setStartValue(0); backdrop.detach(); super.onDetachedFromWindow(); }
}
