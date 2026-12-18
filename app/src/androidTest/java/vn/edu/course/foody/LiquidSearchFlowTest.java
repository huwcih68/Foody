package vn.edu.course.foody;

import android.os.SystemClock;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.function.Predicate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Exercises the actual Room rows and the shared Browse/Saved navigation destination. */
@RunWith(AndroidJUnit4.class)
public final class LiquidSearchFlowTest {
    @Before public void suppressInteractivePermissionPrompt() {
        new vn.edu.course.foody.data.FoodyPreferences(InstrumentationRegistry.getInstrumentation()
                .getTargetContext()).markNotificationPermissionRequested();
    }

    @Test public void suggestionsUseCurrentRowsAndClearingKeepsTheFieldFocused() {
        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            scene.onActivity(a -> a.openBrowse("ALL"));
            await(scene, a -> {
                RecyclerView list = a.findViewById(R.id.restaurantList);
                return list != null && list.getChildCount() > 0;
            });
            String[] query = new String[1];
            scene.onActivity(a -> {
                RecyclerView list = a.findViewById(R.id.restaurantList);
                TextView name = list.getChildAt(0).findViewById(R.id.rowName);
                query[0] = name.getText().toString();
                EditText input = a.findViewById(R.id.search);
                assertTrue(input.requestFocus());
                input.setText(query[0]);
            });
            await(scene, a -> {
                TextView suggestion = a.findViewById(R.id.suggestionName);
                return suggestion != null && suggestion.isShown() && query[0].contentEquals(suggestion.getText())
                        && a.findViewById(R.id.searchClear).isShown();
            });
            scene.onActivity(a -> a.findViewById(R.id.searchClear).performClick());
            await(scene, a -> !a.findViewById(R.id.searchSuggestions).isShown()
                    && !a.findViewById(R.id.searchClear).isShown());
            scene.onActivity(a -> {
                EditText input = a.findViewById(R.id.search);
                assertEquals("", input.getText().toString());
                assertTrue(input.hasFocus());
            });
        }
    }

    @Test public void repeatedSavedVisitsRestoreThePreviousCuisine() {
        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            scene.onActivity(a -> a.openBrowse("CAFE"));
            await(scene, a -> checked(a, R.id.filterCafe));
            for (int i = 0; i < 3; i++) {
                scene.onActivity(a -> a.findViewById(R.id.tabSaved).performClick());
                await(scene, a -> checked(a, R.id.filterFavorites));
                scene.onActivity(a -> a.findViewById(R.id.tabBrowse).performClick());
                await(scene, a -> checked(a, R.id.filterCafe));
            }
        }
    }

    private static boolean checked(MainActivity activity, int id) {
        View chip = activity.findViewById(id);
        return chip instanceof CompoundButton && ((CompoundButton) chip).isChecked();
    }

    private static void await(ActivityScenario<MainActivity> scene, Predicate<MainActivity> ready) {
        long deadline = SystemClock.elapsedRealtime() + 15000;
        boolean[] result = new boolean[1];
        do {
            scene.onActivity(a -> result[0] = ready.test(a));
            if (result[0]) return;
            SystemClock.sleep(60);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Expected search or filter state was not displayed");
    }
}
