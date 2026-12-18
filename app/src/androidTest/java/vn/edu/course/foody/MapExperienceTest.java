package vn.edu.course.foody;

import android.os.SystemClock;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.navigation.fragment.NavHostFragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.function.Predicate;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MapExperienceTest {
    @Test public void mapSelectionRoundTripPreservesUnaccentedQueryAndExactCard() {
        org.junit.Assume.assumeFalse(BuildConfig.HAS_MAPS_KEY);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(a -> ((NavHostFragment) a.getSupportFragmentManager().findFragmentById(R.id.main))
                    .getNavController().navigate(R.id.restaurantMapFragment));
            await(scenario, a -> {
                LinearLayout rows = a.findViewById(R.id.mapPlaces);
                return rows != null && rows.getChildCount() > 1;
            });
            scenario.onActivity(a -> {
                a.<EditText>findViewById(R.id.mapSearch).setText("Pho Nha Moc");
                LinearLayout rows = a.findViewById(R.id.mapPlaces);
                assertEquals(1, rows.getChildCount());
                rows.getChildAt(0).performClick();
                assertTrue(a.findViewById(R.id.mapPlaceDirections).isEnabled());
                assertEquals(View.GONE, a.findViewById(R.id.mapFloatingActions).getVisibility());
            });
            await(scenario, a -> a.findViewById(R.id.mapPlacePhoto).getWidth() > 0);
            scenario.onActivity(a -> a.findViewById(R.id.mapPlaceDetail).performClick());
            await(scenario, a -> {
                TextView detail = a.findViewById(R.id.detailName);
                return detail != null && "Phở Nhà Mộc".contentEquals(detail.getText())
                        && !a.findViewById(R.id.mapSelectedCard).isShown();
            });
            scenario.onActivity(a -> a.getOnBackPressedDispatcher().onBackPressed());
            await(scenario, a -> a.findViewById(R.id.detailName) == null
                    && a.findViewById(R.id.mapSelectedCard).isShown());
            scenario.onActivity(a -> {
                assertEquals("Pho Nha Moc", a.<EditText>findViewById(R.id.mapSearch).getText().toString());
                assertEquals("Phở Nhà Mộc", a.<TextView>findViewById(R.id.mapPlaceName).getText().toString());
                assertEquals(1f, a.findViewById(R.id.mapPlacePhoto).getAlpha(), .001f);
            });
        }
    }

    private static void await(ActivityScenario<MainActivity> scene, Predicate<MainActivity> ready) {
        long deadline = SystemClock.uptimeMillis() + 10000;
        boolean[] result = {false};
        do {
            scene.onActivity(a -> result[0] = ready.test(a));
            if (result[0]) return;
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        fail("Expected map navigation state was not displayed");
    }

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
