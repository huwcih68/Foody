package vn.edu.course.foody.ui;

import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.atomic.AtomicInteger;
import vn.edu.course.foody.MainActivity;
import vn.edu.course.foody.R;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class LiquidNavigationTest {
    @Test public void draggingCommitsOnlyOnReleaseAndCancelDoesNotNavigate() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> {
                LiquidBottomNavigationView bar = activity.findViewById(R.id.bottomNav);
                AtomicInteger calls = new AtomicInteger();
                bar.setOnItemSelectedListener(id -> { calls.incrementAndGet(); return true; });
                float w = bar.getWidth();
                assertTrue(w > 0);
                long now = SystemClock.uptimeMillis();
                send(bar, now, 0, MotionEvent.ACTION_DOWN, w * .125f);
                send(bar, now, 70, MotionEvent.ACTION_MOVE, w * .65f);
                assertEquals(0, calls.get());
                assertEquals(R.id.tabHome, bar.getSelectedItemId());
                send(bar, now, 110, MotionEvent.ACTION_CANCEL, w * .65f);
                assertEquals(0, calls.get());
                send(bar, now + 150, 0, MotionEvent.ACTION_DOWN, w * .125f);
                send(bar, now + 150, 180, MotionEvent.ACTION_MOVE, w * .86f);
                send(bar, now + 150, 225, MotionEvent.ACTION_UP, w * .875f);
                assertEquals(1, calls.get());
                assertEquals(R.id.tabProfile, bar.getSelectedItemId());
                bar.setOnItemSelectedListener(id -> false);
                bar.findViewById(R.id.tabHome).performClick();
                assertEquals(R.id.tabProfile, bar.getSelectedItemId());
            });
        }
    }

    @Test public void rapidTapsKeepTheFinalDestinationAcrossRecreation() {
        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            scene.onActivity(a -> {
                for (int id : new int[] {R.id.tabBrowse, R.id.tabSaved, R.id.tabProfile,
                        R.id.tabHome, R.id.tabBrowse, R.id.tabSaved}) {
                    a.findViewById(id).performClick();
                }
                assertTrue(a.findViewById(R.id.tabSaved).isSelected());
            });
            scene.recreate();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scene.onActivity(a -> {
                assertTrue(a.findViewById(R.id.tabSaved).isSelected());
                assertNotNull(a.findViewById(R.id.restaurantList));
                a.getOnBackPressedDispatcher().onBackPressed();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scene.onActivity(a -> assertTrue(a.findViewById(R.id.tabHome).isSelected()));
        }
    }

    private static void send(View bar, long start, long offset, int action, float x) {
        MotionEvent e = MotionEvent.obtain(start, start + offset, action, x, bar.getHeight() / 2f, 0);
        try { assertTrue(bar.dispatchTouchEvent(e)); }
        finally { e.recycle(); }
    }
}
