package vn.edu.course.foody.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import vn.edu.course.foody.R;

/** One shared optical layer for the carousel. Its virtual pills never change card layout. */
final class GlassCategoryChip {
    private final View owner;
    private final GlassBackdrop glass;
    private final float density;
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint focus = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF from = new RectF(), lens = new RectF();
    private final SpringAnimation travel = spring(FoodyMotion.STIFFNESS);
    private final SpringAnimation pressure = spring(900f);
    private float progress = 1, contact, lightX, lightY;
    private int touched = -1, selected = -1;

    GlassCategoryChip(View owner) {
        this.owner = owner;
        glass = new GlassBackdrop(owner);
        density = owner.getResources().getDisplayMetrics().density;
        int ink = owner.getContext().getColor(R.color.foody_ink);
        shadow.setColor(ink);
        shadow.setAlpha(20);
        shadow.setShadowLayer(3 * density, 0, 1.5f * density, 0x31000000);
        focus.setColor(ink);
        focus.setStyle(Paint.Style.STROKE);
        focus.setStrokeWidth(2 * density);
        travel.addUpdateListener((animation, value, velocity) -> {
            progress = value;
            owner.invalidate();
        });
        pressure.addUpdateListener((animation, value, velocity) -> {
            contact = value;
            // The food silhouette moves too, so refresh the pixels beneath the lens.
            glass.contentChanged();
            owner.invalidate();
        });
    }

    private static SpringAnimation spring(float stiffness) {
        return new SpringAnimation(new FloatValueHolder()).setMinimumVisibleChange(.004f)
                .setSpring(new SpringForce(0).setDampingRatio(FoodyMotion.DAMPING).setStiffness(stiffness));
    }

    void attach() { glass.attach(); }
    void detach() { reset(-1); glass.detach(); }
    void contentChanged() { glass.contentChanged(); }
    int selected() { return selected; }
    float contact(int index) { return index == touched ? contact : 0; }

    void touch(int index, float x, float y) {
        if (index < 0 || !FoodyMotion.enabled(owner.getContext())) return;
        touched = index;
        lightX = x;
        lightY = y;
        pressure.animateToFinalPosition(1);
    }

    void release() {
        if (pressure.isRunning() || contact != 0) pressure.animateToFinalPosition(0);
    }

    void reset(int index) {
        travel.cancel();
        pressure.cancel();
        pressure.setStartValue(0);
        progress = 1;
        contact = 0;
        touched = -1;
        if (index != selected || index < 0) lens.setEmpty();
        selected = index;
        owner.invalidate();
    }

    void select(int index, boolean animate) {
        if (index == selected) return;
        if (index < 0 || !animate) {
            reset(index);
            return;
        }
        // Retarget from the visible lens, even if the previous tap was interrupted.
        from.set(lens);
        selected = index;
        travel.cancel();
        progress = 0;
        travel.setStartValue(0);
        travel.animateToFinalPosition(1);
    }

    void drawBase(Canvas canvas, RectF box, int index, float visibility) {
        if (visibility <= 0) return;
        int save = fadeAtEdge(canvas, box, visibility);
        float radius = box.height() * .5f;
        canvas.drawRoundRect(box, radius, radius, shadow);
        if (index != selected || travel.isRunning()) {
            drawGlass(canvas, box, index, GlassBackdrop.Material.FIELD, 0);
        }
        canvas.restoreToCount(save);
    }

    void drawSelection(Canvas canvas, RectF target, float visibility) {
        if (visibility <= 0) {
            lens.setEmpty();
            return;
        }
        float phase = Math.min(1, Math.max(0, progress));
        float stretch = 4 * phase * (1 - phase);
        if (from.isEmpty() || !travel.isRunning()) {
            lens.set(target);
            lens.inset(target.width() * .18f * (1 - progress), target.height() * .1f * (1 - progress));
        } else {
            float extra = Math.min(9 * density, Math.abs(target.centerX() - from.centerX()) * .15f) * stretch;
            lens.set(from.left + (target.left - from.left) * progress - extra,
                    from.top + (target.top - from.top) * progress,
                    from.right + (target.right - from.right) * progress + extra,
                    from.bottom + (target.bottom - from.bottom) * progress);
        }
        int save = fadeAtEdge(canvas, lens, visibility);
        drawGlass(canvas, lens, selected, GlassBackdrop.Material.CHIP, stretch);
        canvas.restoreToCount(save);
    }

    private void drawGlass(Canvas canvas, RectF box, int index, GlassBackdrop.Material material, float motion) {
        float press = contact(index);
        float x = .27f + (lightX - .27f) * press;
        float y = .12f + (lightY - .12f) * press;
        glass.draw(canvas, box, box.height() * .5f, material, x, y, Math.max(press, motion));
    }

    void drawFocus(Canvas canvas, RectF box) {
        canvas.drawRoundRect(box, box.height() * .5f, box.height() * .5f, focus);
    }

    private int fadeAtEdge(Canvas canvas, RectF box, float visibility) {
        if (visibility >= 1) return canvas.save();
        float pad = 5 * density;
        return canvas.saveLayerAlpha(box.left - pad, box.top - pad, box.right + pad, box.bottom + pad,
                Math.round(255 * visibility));
    }

    void deform(RectF box, int index) {
        float amount = contact(index);
        if (amount == 0) return;
        box.inset(-box.width() * .018f * amount, box.height() * .035f * amount);
        box.offset((lightX - .5f) * 6 * density * amount, (lightY - .5f) * 4 * density * amount);
    }
}
