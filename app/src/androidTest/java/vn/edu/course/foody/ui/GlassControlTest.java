package vn.edu.course.foody.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import vn.edu.course.foody.MainActivity;
import vn.edu.course.foody.R;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class GlassControlTest {
    @Test public void mapRejectsMissingTilesButAcceptsNightMode() {
        Bitmap sample = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888);
        assertFalse(MapGlassScene.hasTiles(sample));
        sample.eraseColor(Color.BLACK);
        sample.setPixel(20, 20, Color.WHITE);
        assertFalse(MapGlassScene.hasTiles(sample));
        sample.eraseColor(Color.rgb(55, 41, 31));
        assertTrue(MapGlassScene.hasTiles(sample));
    }

    @Test public void cancelledPressAndRecycledFavoriteKeepTheirHitAreaAndState() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                FrameLayout root = activity.findViewById(R.id.activityRoot);
                FavoriteGlassButton button = new FavoriteGlassButton(activity, null);
                int size = Math.round(48 * activity.getResources().getDisplayMetrics().density);
                int[] clicks = {0};
                button.setOnClickListener(v -> clicks[0]++);
                root.addView(button, size, size);
                try {
                    button.layout(0, 0, size, size);
                    assertTrue(button.getMinimumWidth() >= size);
                    assertTrue(button.getMinimumHeight() >= size);
                    button.bind(1L, false);
                    Bitmap empty = render(button);
                    long time = SystemClock.uptimeMillis();
                    send(button, time, MotionEvent.ACTION_DOWN);
                    send(button, time, MotionEvent.ACTION_CANCEL);
                    assertEquals(0, clicks[0]);
                    assertFalse(button.isPressed());
                    button.bind(1L, true);
                    assertTrue(button.isSelected());
                    assertEquals(activity.getString(R.string.remove_favorite), button.getContentDescription());
                    // A holder can change identity before the previous fill animation has finished.
                    button.bind(2L, false);
                    assertFalse(button.isSelected());
                    assertEquals(activity.getString(R.string.save_favorite), button.getContentDescription());
                    assertEquals(size, button.getWidth());
                    assertEquals(size, button.getHeight());
                    assertTrue(empty.sameAs(render(button)));
                    assertTrue(button.performClick());
                    assertEquals(1, clicks[0]);
                } finally {
                    root.removeView(button);
                }
            });
        }
    }

    private static void send(FavoriteGlassButton button, long time, int action) {
        MotionEvent event = MotionEvent.obtain(time, SystemClock.uptimeMillis(), action,
                button.getWidth() * .5f, button.getHeight() * .5f, 0);
        try { button.dispatchTouchEvent(event); }
        finally { event.recycle(); }
    }

    private static Bitmap render(FavoriteGlassButton button) {
        Bitmap result = Bitmap.createBitmap(button.getWidth(), button.getHeight(), Bitmap.Config.ARGB_8888);
        button.draw(new Canvas(result));
        return result;
    }
}
