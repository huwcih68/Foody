package vn.edu.course.foody;

import android.os.SystemClock;
import android.graphics.Bitmap;
import android.net.Uri;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import vn.edu.course.foody.data.ContributionPhotos;
import vn.edu.course.foody.ui.RestaurantContributionViewModel;
import vn.edu.course.foody.ui.LiquidBottomNavigationView;
import java.io.OutputStream;
import java.util.Collections;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.function.Predicate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class RestaurantFlowTest {
    @org.junit.Before public void suppressInteractivePermissionPrompt() {
        new vn.edu.course.foody.data.FoodyPreferences(androidx.test.platform.app.InstrumentationRegistry
                .getInstrumentation().getTargetContext()).markNotificationPermissionRequested();
    }
    @Test
    public void draftSurvivesRecreationAndSavingRefreshesList() throws Exception {
        String name = "Foody test " + System.currentTimeMillis();
        String address = "42 Nguyen Hue";
        String phone = "0901234567";

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, activity -> activity.findViewById(R.id.homeSearch) != null);
            scenario.onActivity(activity -> activity.findViewById(R.id.homeSearch).performClick());
            await(scenario, activity -> activity.findViewById(R.id.openForm) != null);
            scenario.onActivity(activity -> activity.findViewById(R.id.openForm).performClick());
            await(scenario, activity -> activity.findViewById(R.id.restaurantName) != null);
            scenario.onActivity(activity -> {
                field(activity, R.id.restaurantName).setText(name);
                field(activity, R.id.restaurantAddress).setText(address);
                field(activity, R.id.restaurantPhone).setText(phone);
            });

            scenario.recreate();
            await(scenario, activity -> activity.findViewById(R.id.restaurantName) != null);
            scenario.onActivity(activity -> {
                assertEquals(name, field(activity, R.id.restaurantName).getText().toString());
                assertEquals(address, field(activity, R.id.restaurantAddress).getText().toString());
                assertEquals(phone, field(activity, R.id.restaurantPhone).getText().toString());
                contribution(activity).draft.category = "other";
                activity.findViewById(R.id.saveRestaurant).performClick();
            });
            // Use an actual provider image, processed by the production asynchronous importer.
            android.content.Context context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getTargetContext();
            Uri source = ContributionPhotos.createCamera(context);
            Bitmap bitmap = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(android.graphics.Color.rgb(240, 150, 80));
            try (OutputStream out = context.getContentResolver().openOutputStream(source)) {
                org.junit.Assert.assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out));
            }
            bitmap.recycle();
            scenario.onActivity(activity -> contribution(activity).importPhotos(Collections.singletonList(source), -1));
            await(scenario, activity -> !contribution(activity).busy() && contribution(activity).draft.photos.size() == 1);
            ContributionPhotos.deleteCamera(context, source.toString());
            scenario.onActivity(activity -> activity.findViewById(R.id.saveRestaurant).performClick());
            scenario.onActivity(activity -> activity.findViewById(R.id.saveRestaurant).performClick());
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.saveRestaurant).performClick();
                assertEquals(4, contribution(activity).draft.step);
                activity.findViewById(R.id.saveRestaurant).performClick();
                activity.findViewById(R.id.saveRestaurant).performClick(); // double tap must not publish twice
            });
            await(scenario, activity -> activity.findViewById(R.id.contributionSuccess).getVisibility() == View.VISIBLE);
            scenario.recreate();
            await(scenario, activity -> activity.findViewById(R.id.contributionSuccess) != null
                    && activity.findViewById(R.id.contributionSuccess).getVisibility() == View.VISIBLE);
            scenario.onActivity(activity -> activity.findViewById(R.id.saveRestaurant).performClick());
            await(scenario, activity -> activity.findViewById(R.id.detailName) != null);
            scenario.onActivity(activity -> activity.getOnBackPressedDispatcher().onBackPressed());
            await(scenario, activity -> hasRestaurant(activity, name));
            scenario.recreate();
            await(scenario, activity -> hasRestaurant(activity, name));
        }
    }

    private static RestaurantContributionViewModel contribution(MainActivity activity) {
        NavHostFragment host = (NavHostFragment) activity.getSupportFragmentManager().findFragmentById(R.id.main);
        return new ViewModelProvider(host.getChildFragmentManager().getPrimaryNavigationFragment()).get(RestaurantContributionViewModel.class);
    }

    @Test public void savedTabSurvivesRecreationAndRapidNavigation() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, a -> a.findViewById(R.id.tabSaved) != null);
            scenario.onActivity(a -> a.findViewById(R.id.tabSaved).performClick());
            await(scenario, a -> a.findViewById(R.id.filterFavorites) != null && a.findViewById(R.id.filterFavorites).isSelected()
                    || a.findViewById(R.id.filterFavorites) instanceof android.widget.CompoundButton
                    && ((android.widget.CompoundButton) a.findViewById(R.id.filterFavorites)).isChecked());
            scenario.recreate();
            await(scenario, a -> a.findViewById(R.id.filterFavorites) != null);
            scenario.onActivity(a -> {
                assertEquals(R.id.tabSaved, ((LiquidBottomNavigationView) a.findViewById(R.id.bottomNav)).getSelectedItemId());
                a.findViewById(R.id.tabProfile).performClick();
            });
            await(scenario, a -> a.findViewById(R.id.tabHome) != null);
            scenario.onActivity(a -> a.findViewById(R.id.tabHome).performClick());
            await(scenario, a -> a.findViewById(R.id.homeSearch) != null);
        }
    }

    private static EditText field(MainActivity activity, int id) {
        return activity.findViewById(id);
    }

    private static boolean hasRestaurant(MainActivity activity, String name) {
        View list = activity.findViewById(R.id.restaurantList);
        if (list == null) return false;
        ArrayList<View> matches = new ArrayList<>();
        list.findViewsWithText(matches, name, View.FIND_VIEWS_WITH_TEXT);
        for (View match : matches) {
            if (match.getId() == R.id.rowName && match instanceof TextView
                    && name.contentEquals(((TextView) match).getText())) {
                return true;
            }
        }
        return false;
    }

    private static void await(ActivityScenario<MainActivity> scenario,
                              Predicate<MainActivity> condition) {
        long deadline = SystemClock.elapsedRealtime() + 20000;
        do {
            boolean[] matched = {false};
            scenario.onActivity(activity -> matched[0] = condition.test(activity));
            if (matched[0]) return;
            SystemClock.sleep(150);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Foody did not reach the expected screen or display the saved restaurant.");
    }
}
