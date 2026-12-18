package vn.edu.course.foody.ui;

import android.app.Activity;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import vn.edu.course.foody.R;

/** Use the system launch surface on Android 12+. Older devices share the vector and easing. */
public final class FoodySplash {
    private FoodySplash() { }

    public static void install(Activity activity) {
        // Android 12+ owns removal of its splash surface, even if launch is interrupted.
        if (Build.VERSION.SDK_INT >= 31 || !FoodyMotion.enabled(activity)) return;
        FrameLayout host = activity.findViewById(R.id.activityRoot);
        FrameLayout pane = new FrameLayout(activity);
        pane.setBackgroundResource(R.color.foody_background);
        pane.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        ImageView logo = new ImageView(activity);
        logo.setImageResource(R.drawable.ic_foody_mark);
        int size = Math.round(116 * activity.getResources().getDisplayMetrics().density);
        pane.addView(logo, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        host.addView(pane, new FrameLayout.LayoutParams(-1, -1));
        logo.setAlpha(.25f);
        logo.setScaleX(.86f);
        logo.setScaleY(.86f);
        logo.animate().alpha(1).scaleX(1).scaleY(1).setDuration(FoodyMotion.COMPONENT)
                .setInterpolator(new PathInterpolator(.2f, 0, .2f, 1))
                .withEndAction(() -> fade(pane, () -> host.removeView(pane))).start();
    }

    private static void fade(View surface, Runnable remove) {
        surface.animate().alpha(0).setDuration(FoodyMotion.MICRO)
                .setInterpolator(new PathInterpolator(.2f, 0, .2f, 1))
                .withEndAction(remove).start();
    }
}
