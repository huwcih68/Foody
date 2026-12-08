package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.os.Build;
import android.os.SystemClock;
import android.os.ParcelFileDescriptor;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.action.GeneralSwipeAction;
import androidx.test.espresso.action.Press;
import androidx.test.espresso.action.Swipe;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.function.Predicate;
import java.io.FileInputStream;

import vn.edu.course.foody.MainActivity;
import vn.edu.course.foody.R;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public class CircularCarouselTest {
    @org.junit.Before public void suppressInteractivePermissionPrompt() {
        new vn.edu.course.foody.data.FoodyPreferences(InstrumentationRegistry.getInstrumentation()
                .getTargetContext()).markNotificationPermissionRequested();
    }
    @Test public void categoryPhotosKeepAlphaAndAutoplayStartsWithoutChangingSelection() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, a -> a.findViewById(R.id.homeCategories) != null);
            scenario.onActivity(a -> {
                CircularCarouselView carousel = carousel(a);
                assertTrue(carousel.isAutoRotateEnabled());
                assertEquals(6, carousel.getChildCount());
                for (int resource : new int[]{R.drawable.category_cutout_local,
                        R.drawable.category_cutout_fast, R.drawable.category_cutout_drink,
                        R.drawable.category_cutout_breakfast, R.drawable.category_cutout_lunch,
                        R.drawable.category_cutout_dinner}) {
                    android.graphics.Bitmap photo = android.graphics.BitmapFactory.decodeResource(
                            a.getResources(), resource);
                    assertNotEquals(255, android.graphics.Color.alpha(photo.getPixel(0, 0)));
                    photo.recycle();
                }
            });
        }
    }
    @Test public void selectionFiltersRoomOnHomeAndSurvivesRecreation() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, a -> a.findViewById(R.id.homeCategories) != null);
            scenario.onActivity(a -> {
                CircularCarouselView carousel = a.findViewById(R.id.homeCategories);
                assertEquals(6, carousel.getChildCount());
                carousel.setAutoRotateEnabled(false);
                carousel.selectItem(2, false);
            });
            await(scenario, a -> ((LinearLayout) a.findViewById(R.id.homeDrinks)).getChildCount() >= 4
                    && a.findViewById(R.id.homeDishesSection).getVisibility() == View.VISIBLE);
            scenario.onActivity(a -> {
                assertEquals(2, model(a).selectedCategory());
                for (vn.edu.course.foody.data.RestaurantSummary row : model(a).state().getValue().restaurants)
                    assertEquals("cafe", row.restaurant.category);
            });
            scenario.recreate();
            await(scenario, a -> a.findViewById(R.id.homeCategories) != null);
            scenario.onActivity(a -> {
                assertEquals(2, ((CircularCarouselView) a.findViewById(R.id.homeCategories)).getSelectedIndex());
                assertEquals(2, model(a).selectedCategory());
                a.findViewById(R.id.homeCategoryAll).performClick();
            });
            await(scenario, a -> ((LinearLayout) a.findViewById(R.id.homeDishes)).getChildCount() == Math.min(6, model(a).state().getValue().restaurants.size())
                    && ((LinearLayout) a.findViewById(R.id.homeDrinks)).getChildCount() == Math.min(6, model(a).state().getValue().restaurants.size()));
            scenario.onActivity(a -> assertEquals(-1, model(a).selectedCategory()));
        }
    }

    @Test public void sideCardClickCentersItAndWrapUsesShortestRoute() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, a -> a.findViewById(R.id.homeCategories) != null);
            scenario.onActivity(a -> {
                CircularCarouselView carousel = a.findViewById(R.id.homeCategories);
                carousel.setAutoRotateEnabled(false);
                carousel.getChildAt(1).performClick();
            });
            await(scenario, a -> carousel(a).getSelectedIndex() == 1);
            scenario.onActivity(a -> carousel(a).selectItem(5, false));
            float[] before = {0};
            scenario.onActivity(a -> { before[0] = carousel(a).getPosition(); carousel(a).selectItem(0, true); });
            await(scenario, a -> carousel(a).getSelectedIndex() == 0);
            scenario.onActivity(a -> {
                assertTrue(Math.abs(carousel(a).getPosition() - before[0]) < 1.1f);
                assertEquals(0, carousel(a).getCenteredIndex());
                assertEquals(R.id.homeFragment, ((NavHostFragment) a.getSupportFragmentManager()
                        .findFragmentById(R.id.main)).getNavController().getCurrentDestination().getId());
            });
        }
    }

    @Test public void horizontalSwipeSelectsWithoutScrollingPageAndVerticalSwipeYields() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, a -> a.findViewById(R.id.homeCategories) != null);
            scenario.onActivity(a -> carousel(a).setAutoRotateEnabled(false));
            onView(withId(R.id.homeCategories)).perform(androidx.test.espresso.action.ViewActions.scrollTo());
            int[] scrollBefore = {0};
            scenario.onActivity(a -> scrollBefore[0] = ((ScrollView) a.findViewById(R.id.homeScroll)).getScrollY());
            onView(withId(R.id.homeCategories)).perform(swipe(.85f, .5f, .2f, .5f));
            await(scenario, a -> carousel(a).getSelectedIndex() >= 0);
            scenario.onActivity(a -> {
                assertEquals(scrollBefore[0], ((ScrollView) a.findViewById(R.id.homeScroll)).getScrollY());
                a.findViewById(R.id.homeCategoryAll).performClick();
            });
            SystemClock.sleep(450);
            onView(withId(R.id.homeCategories)).perform(swipe(.5f, .88f, .5f, .12f));
            await(scenario, a -> ((ScrollView) a.findViewById(R.id.homeScroll)).getScrollY() > 12);
            scenario.onActivity(a -> assertEquals(-1, model(a).selectedCategory()));
        }
    }

    @Test public void autoplayMovesRingWithoutChangingFilterAndPausesInBackground() {
        if (Build.VERSION.SDK_INT < 26) return;
        assumeTrue(ValueAnimator.areAnimatorsEnabled());
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, a -> a.findViewById(R.id.homeCategories) != null);
            float[] start = {0};
            scenario.onActivity(a -> {
                carousel(a).selectItem(1, false);
                carousel(a).setAutoRotateEnabled(true);
                start[0] = carousel(a).getPosition();
            });
            SystemClock.sleep(7800);
            scenario.onActivity(a -> {
                assertTrue("Autoplay should move geometry", Math.abs(carousel(a).getPosition() - start[0]) > .015f);
                assertEquals(1, carousel(a).getSelectedIndex());
                assertEquals(1, model(a).selectedCategory());
            });
            scenario.moveToState(Lifecycle.State.CREATED);
            float[] paused = {0};
            scenario.onActivity(a -> paused[0] = carousel(a).getPosition());
            SystemClock.sleep(500);
            scenario.onActivity(a -> assertEquals(paused[0], carousel(a).getPosition(), .0001f));
            scenario.moveToState(Lifecycle.State.RESUMED);
        }
    }

    @Test public void fastFlingSettlesAndKeepsOnlySixNativeCards() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, a -> a.findViewById(R.id.homeCategories) != null);
            scenario.onActivity(a -> carousel(a).setAutoRotateEnabled(false));
            onView(withId(R.id.homeCategories)).perform(androidx.test.espresso.action.ViewActions.scrollTo());
            onView(withId(R.id.homeCategories)).perform(new GeneralSwipeAction(Swipe.FAST,
                    view -> point(view, .9f, .5f), view -> point(view, .1f, .5f), Press.FINGER));
            await(scenario, a -> carousel(a).getSelectedIndex() >= 0
                    && Math.abs(carousel(a).getPosition() - Math.round(carousel(a).getPosition())) < .002f);
            scenario.onActivity(a -> {
                assertEquals(6, carousel(a).getChildCount());
                assertEquals(carousel(a).getSelectedIndex(), model(a).selectedCategory());
            });
        }
    }

    @Test public void reducedMotionSelectsImmediatelyAndKeepsAccessibleActions() throws Exception {
        String previous = Settings.Global.getString(InstrumentationRegistry.getInstrumentation()
                .getTargetContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE);
        try {
            animationScale("0");
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
                await(scenario, a -> a.findViewById(R.id.homeCategories) != null);
                scenario.onActivity(a -> {
                    carousel(a).selectItem(4, true);
                    assertEquals(4, carousel(a).getSelectedIndex());
                    assertEquals(4, carousel(a).getCenteredIndex());
                    carousel(a).performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo
                            .AccessibilityAction.ACTION_SCROLL_RIGHT.getId(), null);
                    assertEquals(5, carousel(a).getSelectedIndex());
                });
                float[] position = {0};
                scenario.onActivity(a -> position[0] = carousel(a).getPosition());
                SystemClock.sleep(6500);
                scenario.onActivity(a -> assertEquals(position[0], carousel(a).getPosition(), .0001f));
            }
        } finally { animationScale(previous == null ? "1" : previous); }
    }

    private static void animationScale(String value) throws Exception {
        try (ParcelFileDescriptor result = InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("settings put global animator_duration_scale " + value);
             FileInputStream input = new FileInputStream(result.getFileDescriptor())) {
            while (input.read() != -1) { /* Wait for settings to be applied. */ }
        }
        SystemClock.sleep(200);
    }

    private static GeneralSwipeAction swipe(float sx, float sy, float ex, float ey) {
        return new GeneralSwipeAction(Swipe.SLOW, view -> point(view, sx, sy),
                view -> point(view, ex, ey), Press.FINGER);
    }
    private static float[] point(View view, float x, float y) {
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        return new float[]{location[0] + view.getWidth() * x, location[1] + view.getHeight() * y};
    }
    private static CircularCarouselView carousel(MainActivity a) { return a.findViewById(R.id.homeCategories); }
    private static HomeViewModel model(MainActivity a) {
        NavHostFragment host = (NavHostFragment) a.getSupportFragmentManager().findFragmentById(R.id.main);
        return new ViewModelProvider(host.getChildFragmentManager().getPrimaryNavigationFragment()).get(HomeViewModel.class);
    }
    private static void await(ActivityScenario<MainActivity> scenario, Predicate<MainActivity> condition) {
        long deadline = SystemClock.elapsedRealtime() + 15000;
        do {
            boolean[] matched = {false};
            scenario.onActivity(a -> matched[0] = condition.test(a));
            if (matched[0]) return;
            SystemClock.sleep(80);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Carousel did not reach expected state");
    }
}
