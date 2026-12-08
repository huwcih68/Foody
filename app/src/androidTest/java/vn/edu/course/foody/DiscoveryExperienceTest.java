package vn.edu.course.foody;

import android.os.SystemClock;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.function.Predicate;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class DiscoveryExperienceTest {
    @org.junit.Before public void permission() {
        new vn.edu.course.foody.data.FoodyPreferences(androidx.test.platform.app.InstrumentationRegistry
                .getInstrumentation().getTargetContext()).markNotificationPermissionRequested();
    }

    @Test public void reviewDraftRestoresAndSuccessReflectsPersistedReview() {
        String comment = "Discovery experience " + System.currentTimeMillis();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, a -> a.findViewById(R.id.homeFeature) != null && a.findViewById(R.id.homeFeature).isShown());
            scenario.onActivity(a -> a.findViewById(R.id.homeFeature).performClick());
            await(scenario, a -> a.findViewById(R.id.openReview) != null && a.findViewById(R.id.openReview).isShown());
            scenario.onActivity(a -> a.findViewById(R.id.openReview).performClick());
            await(scenario, a -> a.findViewById(R.id.rating) != null);
            scenario.onActivity(a -> {
                assertFalse(a.findViewById(R.id.sendReview).isEnabled());
                ((LinearLayout) a.findViewById(R.id.rating)).getChildAt(3).performClick();
                ((EditText) a.findViewById(R.id.reviewComment)).setText(comment);
                assertEquals(a.getString(R.string.rating_4), ((TextView) a.findViewById(R.id.ratingMood)).getText().toString());
                assertEquals(View.GONE, a.findViewById(R.id.reviewSuccess).getVisibility());
            });
            scenario.recreate();
            await(scenario, a -> a.findViewById(R.id.sendReview) != null && a.findViewById(R.id.sendReview).isEnabled());
            scenario.onActivity(a -> {
                assertEquals(comment, ((EditText) a.findViewById(R.id.reviewComment)).getText().toString());
                a.findViewById(R.id.sendReview).performClick();
            });
            await(scenario, a -> a.findViewById(R.id.reviewSuccess).getVisibility() == View.VISIBLE);
            scenario.onActivity(a -> a.findViewById(R.id.sendReview).performClick());
            await(scenario, a -> a.findViewById(R.id.ratingDistribution) != null
                    && ((LinearLayout) a.findViewById(R.id.ratingDistribution)).getChildCount() == 5);
            scenario.onActivity(a -> {
                java.util.ArrayList<View> matches = new java.util.ArrayList<>();
                a.findViewById(R.id.reviewList).findViewsWithText(matches, comment, View.FIND_VIEWS_WITH_TEXT);
                assertFalse(matches.isEmpty());
            });
        }
    }

    @Test public void legacyDraftMapsToEquivalentFiveStepPage() {
        assertEquals(3, vn.edu.course.foody.data.RestaurantSubmission.decode("{\"step\":2}").step);
        assertEquals(4, vn.edu.course.foody.data.RestaurantSubmission.decode("{\"step\":3}").step);
        vn.edu.course.foody.data.RestaurantSubmission draft = new vn.edu.course.foody.data.RestaurantSubmission();
        draft.step = 2;
        assertEquals(2, vn.edu.course.foody.data.RestaurantSubmission.decode(draft.encode()).step);
    }

    private static void await(ActivityScenario<MainActivity> scenario, Predicate<MainActivity> condition) {
        long until = SystemClock.elapsedRealtime() + 15000;
        do {
            boolean[] ready = {false};
            scenario.onActivity(a -> ready[0] = condition.test(a));
            if (ready[0]) return;
            SystemClock.sleep(100);
        } while (SystemClock.elapsedRealtime() < until);
        fail("Discovery flow did not reach the expected state");
    }
}
