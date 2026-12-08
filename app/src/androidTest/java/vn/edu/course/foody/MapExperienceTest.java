package vn.edu.course.foody;

import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.navigation.fragment.NavHostFragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MapExperienceTest {
    @Test public void mapSearchAndSelectionWorkWithoutAKey() throws Exception {
        org.junit.Assume.assumeFalse(BuildConfig.HAS_MAPS_KEY);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(a -> ((NavHostFragment) a.getSupportFragmentManager().findFragmentById(R.id.main))
                    .getNavController().navigate(R.id.restaurantMapFragment));
            long deadline = android.os.SystemClock.uptimeMillis() + 8000;
            boolean[] ready = {false};
            while (!ready[0] && android.os.SystemClock.uptimeMillis() < deadline) {
                scenario.onActivity(a -> { LinearLayout rows = a.findViewById(R.id.mapPlaces); ready[0] = rows != null && rows.getChildCount() > 1; });
                if (!ready[0]) Thread.sleep(100);
            }
            assertTrue(ready[0]);
            scenario.onActivity(a -> {
                ((EditText) a.findViewById(R.id.mapSearch)).setText("Phở Nhà Mộc");
                LinearLayout rows = a.findViewById(R.id.mapPlaces);
                assertEquals(1, rows.getChildCount()); rows.getChildAt(0).performClick();
                assertEquals(android.view.View.VISIBLE, a.findViewById(R.id.mapSelectedCard).getVisibility());
                assertEquals(android.view.View.GONE, a.findViewById(R.id.googleMapContainer).getVisibility());
                ((EditText) a.findViewById(R.id.mapSearch)).setText("no-such-venue-874205");
                assertEquals(android.view.View.GONE, a.findViewById(R.id.mapSelectedCard).getVisibility());
            });
        }
    }
}
