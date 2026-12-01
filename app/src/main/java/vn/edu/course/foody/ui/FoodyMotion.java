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
import android.view.animation.AccelerateDecelerateInterpolator;

final class FoodyMotion {
    private FoodyMotion() {}

    static boolean enabled(Context context) {
        if (Build.VERSION.SDK_INT >= 26) return ValueAnimator.areAnimatorsEnabled();
        return Settings.Global.getFloat(context.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f;
    }

    static void press(View view) {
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
            view.animate().scaleX(scale).scaleY(scale).setDuration(95).start();
        } else {
            view.setScaleX(1f);
            view.setScaleY(1f);
        }
    }

    static TransitionSet photoTransition() {
        return new TransitionSet()
                .addTransition(new ChangeBounds())
                .addTransition(new ChangeTransform())
                .addTransition(new ChangeImageTransform())
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .setDuration(305);
    }
}
