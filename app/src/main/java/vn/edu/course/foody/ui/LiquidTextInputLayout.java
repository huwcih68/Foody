package vn.edu.course.foody.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;

import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.google.android.material.textfield.TextInputLayout;

import vn.edu.course.foody.R;

/** An active field borrows the shared scene. Labels, errors, cursor and menus stay native. */
public final class LiquidTextInputLayout extends TextInputLayout {
    private final Rect editBounds = new Rect();
    private final RectF surface = new RectF();
    private final Paint paper = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GlassBackdrop glass = new GlassBackdrop(this);
    private final SpringAnimation focus = new SpringAnimation(new FloatValueHolder())
            .setMinimumVisibleChange(.005f)
            .setSpring(new SpringForce().setDampingRatio(.82f).setStiffness(485f));
    private float amount, lightX = .3f;

    public LiquidTextInputLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        int accent = context.getColor(R.color.foody_primary);
        float dp = getResources().getDisplayMetrics().density;
        paper.setColor(context.getColor(R.color.foody_surface));
        setBoxBackgroundColor(Color.TRANSPARENT);
        setBoxStrokeWidth(Math.round(dp));
        setBoxStrokeWidthFocused(Math.round(2 * dp));
        setBoxStrokeColorStateList(new ColorStateList(new int[][]{
                {-android.R.attr.state_enabled}, {android.R.attr.state_focused},
                {android.R.attr.state_hovered}, {}},
                new int[]{context.getColor(R.color.foody_line), accent, accent,
                        context.getColor(R.color.foody_muted)}));
        setHintTextColor(ColorStateList.valueOf(accent));
        setHintAnimationEnabled(FoodyMotion.enabled(context));
        focus.addUpdateListener((animation, value, velocity) -> {
            amount = Math.max(0, Math.min(1, value));
            invalidate();
        });
        focus.addEndListener((animation, canceled, value, velocity) -> {
            if (!canceled && !hasFocus()) glass.detach();
        });
    }

    @Override public void requestChildFocus(View child, View focused) {
        super.requestChildFocus(child, focused);
        changeFocus(true);
    }

    @Override public void clearChildFocus(View child) {
        super.clearChildFocus(child);
        changeFocus(false);
    }

    private void changeFocus(boolean focused) {
        if (glass == null || !isAttachedToWindow()) return;
        if (focused) glass.attach();
        float target = focused ? 1 : 0;
        if (FoodyMotion.enabled(getContext()) && isLaidOut()) {
            if (!focus.isRunning()) focus.setStartValue(amount);
            focus.animateToFinalPosition(target);
        } else {
            focus.cancel();
            amount = target;
            if (!focused) glass.detach();
            invalidate();
        }
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            lightX = Math.max(0, Math.min(1, event.getX() / Math.max(1, getWidth())));
            invalidate();
        }
        return super.dispatchTouchEvent(event);
    }

    @Override public void draw(Canvas canvas) {
        if (GlassBackdrop.capturing && (amount > 0 || hasFocus())) return;
        EditText editor = getEditText();
        if (editor != null) {
            editor.getDrawingRect(editBounds);
            offsetDescendantRectToMyCoords(editor, editBounds);
            surface.set(editBounds);
            float radius = getBoxCornerRadiusTopStart();
            if (amount > 0) {
                glass.draw(canvas, surface, radius, GlassBackdrop.Material.FIELD, lightX, .16f, amount);
            }
            paper.setAlpha(Math.round(255 * (1 - amount)));
            canvas.drawRoundRect(surface, radius, radius, paper);
        }
        super.draw(canvas);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (hasFocus()) changeFocus(true);
    }

    @Override protected void onDetachedFromWindow() {
        focus.cancel();
        amount = 0;
        glass.detach();
        super.onDetachedFromWindow();
    }
}
