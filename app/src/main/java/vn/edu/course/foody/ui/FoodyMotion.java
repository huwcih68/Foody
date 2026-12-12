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
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;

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
        if (view instanceof GlassImageButton) return;
        view.setOnTouchListener((target, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) scale(target, .97f);
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                    || (action == MotionEvent.ACTION_MOVE
                    && (event.getX() < 0 || event.getX() > target.getWidth()
                    || event.getY() < 0 || event.getY() > target.getHeight()))) {
                scale(target, 1f);
            }
            return false;
        });
    }

    private static void scale(View view, float scale) {
        view.animate().cancel();
        if (enabled(view.getContext())) {
            view.animate().scaleX(scale).scaleY(scale)
                    .setStartDelay(0)
                    .setDuration(scale == 1f ? 180 : MICRO)
                    .setInterpolator(new PathInterpolator(.2f, 0f, 0f, 1f)).start();
        } else {
            view.setScaleX(1f);
            view.setScaleY(1f);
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
        view.setScaleX(.78f);
        view.setScaleY(.78f);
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
        // A click arrives before the 180ms release animation has finished on the card.
        // Freeze its ancestors at rest before Fragment captures shared-element geometry.
        View current = photo;
        while (current != null) {
            current.animate().cancel();
            current.setScaleX(1f);
            current.setScaleY(1f);
            current = current.getParent() instanceof View ? (View) current.getParent() : null;
        }
    }
}
