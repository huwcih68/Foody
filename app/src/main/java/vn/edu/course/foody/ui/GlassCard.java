package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.LinearLayout;
import vn.edu.course.foody.R;

/** A content column with a single sampled pane behind the text. */
public final class GlassCard extends LinearLayout {
    private final GlassBackdrop glass = new GlassBackdrop(this);
    private final RectF bounds = new RectF();
    private final float radius = getResources().getDimension(R.dimen.foody_radius_large);

    public GlassCard(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                outline.setAlpha(GlassBackdrop.SHADOW_ALPHA);
            }
        });
        setElevation(getResources().getDisplayMetrics().density * GlassBackdrop.SHADOW_DP);
    }
    @Override public void draw(Canvas canvas) {
        if (!GlassBackdrop.capturing) super.draw(canvas);
    }
    @Override protected void onDraw(Canvas canvas) {
        bounds.set(0, 0, getWidth(), getHeight());
        glass.draw(canvas, bounds, radius, GlassBackdrop.Material.CARD, .28f, .1f, 0);
    }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); glass.attach(); }
    @Override protected void onDetachedFromWindow() { glass.detach(); super.onDetachedFromWindow(); }
}
