package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;

import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.google.android.material.chip.ChipGroup;

import vn.edu.course.foody.R;

/** A single optical track, with the selected chip riding a second, faster lens. */
public final class LiquidFilterIndicator extends FrameLayout {
    private final RectF track = new RectF(), pill = new RectF();
    private final GlassBackdrop backdrop = new GlassBackdrop(this);
    private final SpringAnimation leftEdge = edge(true), rightEdge = edge(false);
    private float left, right;
    private boolean initialized;
    private HorizontalScrollView scroll;

    public LiquidFilterIndicator(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, getWidth(), getHeight(), getHeight() / 2f);
            }
        });
        setClipToOutline(true);
    }

    private SpringAnimation edge(boolean start) {
        SpringAnimation spring = new SpringAnimation(new FloatValueHolder())
                .setSpring(new SpringForce().setDampingRatio(.8f));
        spring.addUpdateListener((animation, value, velocity) -> {
            if (start) left = value;
            else right = value;
            invalidate();
        });
        return spring;
    }

    void select(ChipGroup chips, HorizontalScrollView viewport, boolean animate) {
        scroll = viewport;
        View selected = chips.findViewById(chips.getCheckedChipId());
        if (selected == null || selected.getWidth() == 0) return;
        float x = viewport.getLeft() + chips.getLeft() + selected.getLeft();
        float end = x + selected.getWidth();
        if (animate && initialized && FoodyMotion.enabled(getContext())) {
            // Keep the current velocities when the next chip is picked mid-flight.
            boolean forward = x + end > left + right;
            leftEdge.getSpring().setStiffness(forward ? 285 : 520);
            rightEdge.getSpring().setStiffness(forward ? 520 : 285);
            if (!leftEdge.isRunning()) leftEdge.setStartValue(left);
            if (!rightEdge.isRunning()) rightEdge.setStartValue(right);
            leftEdge.animateToFinalPosition(x);
            rightEdge.animateToFinalPosition(end);
        } else if (!leftEdge.isRunning() && !rightEdge.isRunning()) {
            left = x;
            right = end;
            initialized = true;
        }
        invalidate();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        ChipGroup filters = findViewById(R.id.filters);
        if (filters == null) filters = findViewById(R.id.mapCategories);
        select(filters, findViewById(R.id.filterScroll), false);
    }

    @Override public void draw(Canvas canvas) {
        // Exclude the labels too, otherwise a filtered ghost appears under sharp glyphs.
        if (!GlassBackdrop.capturing) super.draw(canvas);
    }

    @Override protected void onDraw(Canvas canvas) {
        track.set(0, 0, getWidth(), getHeight());
        backdrop.draw(canvas, track, getHeight() / 2f, GlassBackdrop.Material.BAR, .3f, .15f, 0);
        if (!initialized) return;
        float offset = scroll.getScrollX();
        float inset = Math.max(0, (getHeight() - scroll.getHeight()) * .5f);
        pill.set(left - offset, inset, right - offset, getHeight() - inset);
        if (!RectF.intersects(track, pill)) return;
        boolean moving = leftEdge.isRunning() || rightEdge.isRunning();
        backdrop.draw(canvas, pill, pill.height() / 2, GlassBackdrop.Material.CHIP,
                pill.centerX() / getWidth(), .15f, moving ? .8f : .15f);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        backdrop.attach();
    }

    @Override protected void onDetachedFromWindow() {
        backdrop.detach();
        leftEdge.cancel();
        rightEdge.cancel();
        initialized = false;
        super.onDetachedFromWindow();
    }
}
