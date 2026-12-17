package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.transition.ChangeBounds;
import android.transition.ChangeImageTransform;
import android.transition.ChangeTransform;
import android.transition.TransitionSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.HapticFeedbackConstants;
import android.view.animation.PathInterpolator;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

final class FoodyMotion {
    static final long MICRO = 140L;
    static final long COMPONENT = 260L;
    static final long SCREEN = 340L;
    static final long HERO = 340L;
    private FoodyMotion() {}

    static boolean enabled(Context context) {
        if (Build.VERSION.SDK_INT >= 26) return ValueAnimator.areAnimatorsEnabled();
        return Settings.Global.getFloat(context.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f;
    }

    static void press(View view) {
        if (view instanceof GlassImageButton || view instanceof LiquidGlassButton
                || view.getTag(vn.edu.course.foody.R.id.foodyPressMotion) != null) return;
        PressMotion motion = new PressMotion(view);
        view.setTag(vn.edu.course.foody.R.id.foodyPressMotion, motion);
        view.setOnTouchListener(motion);
        view.addOnAttachStateChangeListener(motion);
    }

    // Independent from ViewPropertyAnimator, so press feedback cannot abort a list fade or slide.
    private static final class PressMotion implements View.OnTouchListener, View.OnAttachStateChangeListener {
        private final SpringAnimation horizontal, vertical;
        private boolean pressed;

        PressMotion(View view) {
            horizontal = new SpringAnimation(view, SpringAnimation.SCALE_X)
                    .setSpring(new SpringForce(1).setStiffness(550f).setDampingRatio(.74f));
            vertical = new SpringAnimation(view, SpringAnimation.SCALE_Y)
                    .setSpring(new SpringForce(1).setStiffness(490f).setDampingRatio(.7f));
        }

        // Observe pressure only. Always delegate click detection, keyboard and TalkBack to the view.
        @android.annotation.SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouch(View target, MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN && enabled(target.getContext())) {
                pressed = true;
                horizontal.animateToFinalPosition(.971f);
                vertical.animateToFinalPosition(.961f);
            } else if (pressed && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                    || (action == MotionEvent.ACTION_MOVE && (event.getX() < 0 || event.getX() > target.getWidth()
                    || event.getY() < 0 || event.getY() > target.getHeight())))) {
                pressed = false;
                horizontal.animateToFinalPosition(1f);
                vertical.animateToFinalPosition(1f);
            }
            return false;
        }
        @Override public void onViewAttachedToWindow(View view) { }
        @Override public void onViewDetachedFromWindow(View view) { reset(view); }
        void reset(View view) {
            pressed = false;
            horizontal.cancel();
            vertical.cancel();
            view.setScaleX(1);
            view.setScaleY(1);
        }
    }

    static void enter(View view, float fromDp, long delay) {
        if (!enabled(view.getContext())) return;
        view.animate().cancel();
        view.setAlpha(0f);
        view.setTranslationY(fromDp * view.getResources().getDisplayMetrics().density);
        view.animate().alpha(1f).translationY(0f).setStartDelay(delay)
                .setDuration(SCREEN).setInterpolator(new PathInterpolator(.2f, 0f, 0f, 1f)).start();
    }

    static void fade(View view) {
        view.animate().cancel();
        if (!enabled(view.getContext())) { view.setAlpha(1f); return; }
        view.setAlpha(.35f);
        view.animate().alpha(1f).setStartDelay(0).setDuration(COMPONENT).start();
    }

    static void confirm(View view) {
        view.performHapticFeedback(Build.VERSION.SDK_INT >= 30
                ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.KEYBOARD_TAP);
    }

    static void pop(View view) {
        if (!enabled(view.getContext())) return;
        view.animate().cancel();
        view.setScaleX(.95f);
        view.setScaleY(.95f);
        view.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(COMPONENT)
                .setInterpolator(new PathInterpolator(.2f, 0f, 0f, 1f)).start();
    }

    static TransitionSet photoTransition() {
        ChangeTransform transform = new ChangeTransform();
        transform.setReparent(true);
        transform.setReparentWithOverlay(true);
        return new TransitionSet()
                .addTransition(new ChangeBounds())
                // The image changes parents: preserve its window position in an overlay.
                .addTransition(transform)
                .addTransition(new ChangeImageTransform())
                // Bounds and crop move together; press-scale must not become a second zoom.
                .setOrdering(TransitionSet.ORDERING_TOGETHER)
                .setInterpolator(new PathInterpolator(.4f, 0f, .2f, 1f))
                .setDuration(300L);
    }

    static void settlePhotoPress(View photo) {
        // A click can arrive before the release springs have settled on the card.
        // Freeze its ancestors at rest before Fragment captures shared-element geometry.
        View current = photo;
        while (current != null) {
            Object motion = current.getTag(vn.edu.course.foody.R.id.foodyPressMotion);
            if (motion instanceof PressMotion) ((PressMotion) motion).reset(current);
            current.animate().cancel();
            current.setScaleX(1f);
            current.setScaleY(1f);
            current = current.getParent() instanceof View ? (View) current.getParent() : null;
        }
    }
}
