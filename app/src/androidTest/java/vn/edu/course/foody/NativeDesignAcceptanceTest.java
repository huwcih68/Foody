package vn.edu.course.foody;

import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.View;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.ListAdapter;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import vn.edu.course.foody.data.RestaurantSummary;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Exercises real navigation, Room filtering, favorites and persisted theme recreation. */
@RunWith(AndroidJUnit4.class)
public class NativeDesignAcceptanceTest {
    @Test public void nativeFlowsAndSettledScreenshots() throws Exception {
        android.content.Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        vn.edu.course.foody.data.FoodyPreferences prefs = new vn.edu.course.foody.data.FoodyPreferences(context);
        prefs.markNotificationPermissionRequested();
        int originalTheme = prefs.themeMode();
        long[] addedFavorite = {0};
        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            await(scene, a -> a.findViewById(R.id.homeFeature) != null && a.findViewById(R.id.homeFeature).isShown());
            shot("home");
            scene.onActivity(a -> a.openBrowse("ALL"));
            await(scene, this::rows);
            shot("browse");
            scene.onActivity(a -> ((EditText)a.findViewById(R.id.search)).setText("zz_no_restaurant_zz"));
            await(scene, a -> a.findViewById(R.id.empty).getVisibility() == View.VISIBLE);
            shot("empty");
            scene.onActivity(a -> a.findViewById(R.id.clearFilters).performClick());
            await(scene, this::rows);
            scene.onActivity(a -> {
                RecyclerView list = a.findViewById(R.id.restaurantList);
                View row = list.getChildAt(0);
                View heart = row.findViewById(R.id.rowFavorite);
                if (!heart.isSelected()) {
                    int position = list.getChildAdapterPosition(row);
                    RestaurantSummary item = (RestaurantSummary) ((ListAdapter<?, ?>) list.getAdapter())
                            .getCurrentList().get(position);
                    assertTrue(heart.performClick());
                    addedFavorite[0] = item.restaurant.id;
                }
            });
            await(scene, a -> rows(a) && ((RecyclerView)a.findViewById(R.id.restaurantList)).getChildAt(0).findViewById(R.id.rowFavorite).isSelected());
            scene.onActivity(a -> ((RecyclerView)a.findViewById(R.id.restaurantList)).getChildAt(0).performClick());
            await(scene, a -> a.findViewById(R.id.detailName) != null && a.findViewById(R.id.detailName).isShown());
            shot("detail");
            scene.onActivity(a -> a.findViewById(R.id.back).performClick());
            await(scene, this::rows);
            scene.onActivity(a -> a.openBrowse("SAVED"));
            await(scene, this::rows);
            shot("saved");
            scene.onActivity(a -> a.findViewById(R.id.tabProfile).performClick());
            await(scene, a -> a.findViewById(R.id.profileAppearance) != null);
            shot("profile");
            scene.onActivity(a -> { prefs.setThemeMode(AppCompatDelegate.MODE_NIGHT_YES); AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES); });
            await(scene, a -> a.findViewById(R.id.profileAppearance) != null && (a.getResources().getConfiguration().uiMode & 48) == 32);
            shot("dark-profile");
            scene.onActivity(a -> a.openBrowse("ALL"));
            await(scene, this::rows);
            shot("dark-browse");
            scene.onActivity(a -> { prefs.setThemeMode(AppCompatDelegate.MODE_NIGHT_NO); AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO); });
            await(scene, this::rows);
            shot("light-browse");
            scene.onActivity(a -> { prefs.setThemeMode(originalTheme); AppCompatDelegate.setDefaultNightMode(originalTheme); });
        } finally {
            prefs.setThemeMode(originalTheme);
            // Undo only this test's change, even if the selected row has moved or a shot failed.
            if (addedFavorite[0] != 0) {
                CountDownLatch done = new CountDownLatch(1);
                AtomicBoolean restored = new AtomicBoolean();
                ((FoodyApplication) context.getApplicationContext()).repository()
                        .toggleFavorite(addedFavorite[0], success -> {
                            restored.set(success);
                            done.countDown();
                        });
                assertTrue(done.await(20, TimeUnit.SECONDS));
                assertTrue(restored.get());
            }
        }
    }
    private boolean rows(MainActivity a) {
        RecyclerView list = a.findViewById(R.id.restaurantList);
        return list != null && list.isShown() && list.getChildCount() > 0;
    }
    private void await(ActivityScenario<MainActivity> scene, Predicate<MainActivity> check) {
        long end = SystemClock.elapsedRealtime() + 20000;
        while (SystemClock.elapsedRealtime() < end) {
            boolean[] ready = {false}; scene.onActivity(a -> ready[0] = check.test(a));
            if (ready[0]) return;
            SystemClock.sleep(100);
        }
        fail("Expected native UI state was not ready");
    }
    private void shot(String name) throws Exception {
        SystemClock.sleep(900); // Readiness precedes the visual transition; capture its settled end.
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        Bitmap bitmap = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(bitmap);
        File dir = new File(InstrumentationRegistry.getInstrumentation().getTargetContext().getExternalFilesDir(null), "native-qa");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) { bitmap.compress(Bitmap.CompressFormat.PNG, 100, out); }
        bitmap.recycle();
    }
}
