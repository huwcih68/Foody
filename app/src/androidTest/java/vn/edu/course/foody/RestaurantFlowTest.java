package vn.edu.course.foody;

import android.os.SystemClock;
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
    @Test
    public void draftSurvivesRecreationAndSavingRefreshesList() {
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
                activity.findViewById(R.id.saveRestaurant).performClick();
            });

            await(scenario, activity -> hasRestaurant(activity, name));
            scenario.recreate();
            await(scenario, activity -> hasRestaurant(activity, name));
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
