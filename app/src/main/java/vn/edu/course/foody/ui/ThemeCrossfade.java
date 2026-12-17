package vn.edu.course.foody.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.animation.ValueAnimator;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.OneShotPreDrawListener;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import vn.edu.course.foody.R;

/** Transient, memory-only transition for the appearance picker across AppCompat recreation. */
public final class ThemeCrossfade extends ViewModel {
    private Bitmap previous;
    private int oldMode;

    public static void prepare(AppCompatActivity activity) {
        if (!FoodyMotion.enabled(activity)) return;
        View root = activity.findViewById(R.id.activityRoot);
        if (!root.isLaidOut()) return;
        ThemeCrossfade state = new ViewModelProvider(activity).get(ThemeCrossfade.class);
        state.oldMode = activity.getResources().getConfiguration().uiMode;
        float scale = Math.min(1, (float) Math.sqrt(700000f / (root.getWidth() * (float) root.getHeight())));
        Bitmap frame = Bitmap.createBitmap(Math.max(1, Math.round(root.getWidth() * scale)),
                Math.max(1, Math.round(root.getHeight() * scale)), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(frame);
        canvas.drawColor(activity.getColor(R.color.foody_background));
        canvas.scale(scale, scale);
        root.draw(canvas);
        state.previous = frame;
        // System and explicit modes may resolve to the same appearance, with no recreation.
        root.postDelayed(() -> { if (state.previous == frame) state.previous = null; }, 850);
    }

    public static void resume(AppCompatActivity activity) {
        ThemeCrossfade state = new ViewModelProvider(activity).get(ThemeCrossfade.class);
        Bitmap image = state.previous;
        state.previous = null;
        if (image == null || activity.getResources().getConfiguration().uiMode == state.oldMode
                || !FoodyMotion.enabled(activity)) return;
        View root = activity.findViewById(R.id.activityRoot);
        OneShotPreDrawListener.add(root, () -> {
            BitmapDrawable overlay = new BitmapDrawable(root.getResources(), image);
            overlay.setBounds(0, 0, root.getWidth(), root.getHeight());
            root.getOverlay().add(overlay);
            ValueAnimator fade = ValueAnimator.ofInt(255, 0);
            fade.setDuration(310);
            fade.setInterpolator(new PathInterpolator(.22f, 0, .16f, 1));
            fade.addUpdateListener(a -> {
                int alpha = (int) a.getAnimatedValue();
                overlay.setAlpha(alpha);
                if (alpha == 0 || !root.isAttachedToWindow()) root.getOverlay().remove(overlay);
            });
            fade.start();
        });
    }
}
