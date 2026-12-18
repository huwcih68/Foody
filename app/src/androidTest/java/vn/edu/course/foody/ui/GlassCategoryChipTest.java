package vn.edu.course.foody.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;

import vn.edu.course.foody.MainActivity;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.FoodyPreferences;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class GlassCategoryChipTest {
    /** Exercise the real software fallback. The labels must stay out of the sampled scene. */
    @Test public void allTitlesHaveCenteredCapsulesAndTappingTheLabelSelectsItsCard() {
        new FoodyPreferences(InstrumentationRegistry.getInstrumentation().getTargetContext())
                .markNotificationPermissionRequested();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, false);
            scenario.onActivity(activity -> {
                CircularCarouselView carousel = activity.findViewById(R.id.homeCategories);
                assertEquals(Boolean.TRUE, carousel.getTag(R.id.glass_surface));
                Bitmap frame = Bitmap.createBitmap(carousel.getWidth(), carousel.getHeight(), Bitmap.Config.ARGB_8888);
                Labels canvas = new Labels(frame);
                try {
                    for (int i = 0; i < carousel.getChildCount(); i++) {
                        carousel.restoreSelection(i);
                        carousel.restoreSelection(-1);
                        canvas.pills.clear();
                        canvas.titles.clear();
                        carousel.draw(canvas);
                        assertTrue(canvas.titles.contains(carousel.getChildAt(i).getContentDescription().toString()));
                    }
                    canvas.pills.clear();
                    canvas.titles.clear();
                    try {
                        GlassBackdrop.capturing = true;
                        carousel.draw(canvas);
                    } finally {
                        GlassBackdrop.capturing = false;
                    }
                    assertTrue(canvas.pills.isEmpty());
                    assertTrue(canvas.titles.isEmpty());
                    carousel.draw(canvas);
                    long down = SystemClock.uptimeMillis();
                    for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
                        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action,
                                canvas.center.centerX(), canvas.center.centerY(), 0);
                        try { assertTrue(carousel.dispatchTouchEvent(event)); }
                        finally { event.recycle(); }
                    }
                } finally {
                    frame.recycle();
                }
            });
            await(scenario, true);
        }
    }

    private static void await(ActivityScenario<MainActivity> scenario, boolean tapped) {
        long end = SystemClock.elapsedRealtime() + 10000;
        boolean[] ready = {false};
        do {
            scenario.onActivity(activity -> {
                CircularCarouselView carousel = activity.findViewById(R.id.homeCategories);
                ready[0] = carousel != null && carousel.isShown() && carousel.getWidth() > 0
                        && carousel.getChildCount() > 0
                        && (!tapped || carousel.getSelectedIndex() == carousel.getChildCount() - 1);
            });
            if (ready[0]) return;
            SystemClock.sleep(50);
        } while (SystemClock.elapsedRealtime() < end);
        fail("Category carousel did not reach the expected state");
    }

    private static final class Labels extends Canvas {
        final List<RectF> pills = new ArrayList<>();
        final List<String> titles = new ArrayList<>();
        final RectF center = new RectF();

        Labels(Bitmap frame) { super(frame); }

        @Override public void drawRoundRect(RectF r, float rx, float ry, Paint paint) {
            if (paint.getStyle() == Paint.Style.FILL && Math.abs(r.height() * .5f - rx) < 1) {
                pills.add(new RectF(r));
                if (Math.abs(r.centerX() - getWidth() * .5f) < 1) center.set(r);
            }
            super.drawRoundRect(r, rx, ry, paint);
        }

        @SuppressWarnings("deprecation")
        @Override public void drawText(String text, float x, float y, Paint paint) {
            float width = paint.measureText(text);
            RectF glyphs = new RectF(x - width * .5f, y + paint.ascent(), x + width * .5f, y + paint.descent());
            getMatrix().mapRect(glyphs);
            boolean enclosed = false;
            for (RectF box : pills) {
                if (box.contains(glyphs) && Math.abs(box.centerX() - glyphs.centerX()) < 1
                        && Math.abs(box.centerY() - glyphs.centerY()) < 1) enclosed = true;
            }
            assertTrue("Missing capsule for " + text, enclosed);
            assertTrue(glyphs.left >= 0 && glyphs.right <= getWidth());
            titles.add(text);
            super.drawText(text, x, y, paint);
        }
    }
}
