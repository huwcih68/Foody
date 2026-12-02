package vn.edu.course.foody;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import androidx.room.Room;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.work.ListenableWorker;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.testing.TestWorkerBuilder;
import androidx.navigation.fragment.NavHostFragment;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.TimeUnit;

import vn.edu.course.foody.data.FoodyDatabase;
import vn.edu.course.foody.data.FoodyPreferences;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.reminders.RestaurantReminders;
import vn.edu.course.foody.reminders.RestaurantReminderWorker;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public class ReminderTest {
    private final Context context = ApplicationProvider.getApplicationContext();

    @Test public void roomPicksFavouriteBeforeOtherRestaurants() {
        try (FoodyDatabase db = Room.inMemoryDatabaseBuilder(context, FoodyDatabase.class).build()) {
            db.restaurantDao().insert(new Restaurant(1, "Other", "A", "", "rice", false));
            db.restaurantDao().insert(new Restaurant(-7, "Favourite", "B", "", "cafe", true));
            for (int i = 0; i < 15; i++) assertEquals(-7, db.restaurantDao().pickReminderRestaurant().id);
        }
    }

    @Test public void roomHandlesEmptyTableAndNoFavourites() {
        try (FoodyDatabase db = Room.inMemoryDatabaseBuilder(context, FoodyDatabase.class).build()) {
            assertNull(db.restaurantDao().pickReminderRestaurant());
            db.restaurantDao().insert(new Restaurant(9, "Only restaurant", "A", "", "rice", false));
            assertEquals(9, db.restaurantDao().pickReminderRestaurant().id);
        }
    }

    @Test public void reopeningKeepsOneDailyWorkAndSwitchOffCancelsIt() throws Exception {
        FoodyPreferences prefs = new FoodyPreferences(context);
        boolean previous = prefs.remindersEnabled();
        WorkManager manager = WorkManager.getInstance(context);
        try {
            prefs.setRemindersEnabled(true);
            RestaurantReminders.syncSchedule(context);
            List<WorkInfo> first = manager.getWorkInfosForUniqueWork(RestaurantReminders.WORK_NAME)
                    .get(10, TimeUnit.SECONDS);
            WorkInfo original = first.stream().filter(i -> !i.getState().isFinished()).findFirst().orElseThrow();
            RestaurantReminders.syncSchedule(context);
            List<WorkInfo> second = manager.getWorkInfosForUniqueWork(RestaurantReminders.WORK_NAME)
                    .get(10, TimeUnit.SECONDS);
            assertEquals(1, second.stream().filter(i -> !i.getState().isFinished()).count());
            assertTrue(second.stream().anyMatch(i -> i.getId().equals(original.getId()) && !i.getState().isFinished()));
            prefs.setRemindersEnabled(false);
            RestaurantReminders.syncSchedule(context);
            List<WorkInfo> cancelled = manager.getWorkInfosForUniqueWork(RestaurantReminders.WORK_NAME)
                    .get(10, TimeUnit.SECONDS);
            assertTrue(cancelled.stream().allMatch(i -> i.getState().isFinished()));
        } finally {
            prefs.setRemindersEnabled(previous);
            RestaurantReminders.syncSchedule(context);
        }
    }

    @Test public void disabledRemindersWorkerExitsSuccessfully() {
        FoodyPreferences prefs = new FoodyPreferences(context);
        boolean previous = prefs.remindersEnabled();
        try {
            prefs.setRemindersEnabled(false);
            assertEquals(ListenableWorker.Result.success(), worker().doWork());
        } finally {
            prefs.setRemindersEnabled(previous);
        }
    }

    @Test public void workerPostsRealRestaurantAndTapOpensItsDetail() throws Exception {
        assumeTrue(RestaurantReminders.canNotify(context));
        FoodyPreferences prefs = new FoodyPreferences(context);
        boolean previous = prefs.remindersEnabled();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        try {
            prefs.setRemindersEnabled(true);
            manager.cancel(RestaurantReminders.NOTIFICATION_ID);
            assertEquals(ListenableWorker.Result.success(), worker().doWork());
            Notification posted = null;
            for (android.service.notification.StatusBarNotification n : manager.getActiveNotifications()) {
                if (n.getId() == RestaurantReminders.NOTIFICATION_ID) posted = n.getNotification();
            }
            assertNotNull(posted);
            String name = posted.extras.getString(Notification.EXTRA_TITLE);
            assertNotNull(name);
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
                posted.contentIntent.send();
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                scenario.onActivity(activity -> {
                    NavHostFragment host = (NavHostFragment) activity.getSupportFragmentManager()
                            .findFragmentById(R.id.main);
                    assertEquals(R.id.detailFragment, host.getNavController().getCurrentDestination().getId());
                    assertTrue(activity.getApplication() instanceof FoodyApplication);
                });
                // Room queries complete asynchronously; check the actual restaurant title with Espresso.
                androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withId(R.id.detailName))
                        .check(androidx.test.espresso.assertion.ViewAssertions.matches(
                                androidx.test.espresso.matcher.ViewMatchers.withText(name)));
            }
        } finally {
            manager.cancel(RestaurantReminders.NOTIFICATION_ID);
            prefs.setRemindersEnabled(previous);
        }
    }

    @Test public void reminderIntentSupportsNegativeIdsAndRecreation() {
        Intent open = new Intent(context, MainActivity.class).putExtra(MainActivity.EXTRA_RESTAURANT_ID, -7L);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(open)) {
            assertDetailId(scenario, -7L);
            scenario.recreate();
            assertDetailId(scenario, -7L);
        }
    }

    private void assertDetailId(ActivityScenario<MainActivity> scenario, long expected) {
        scenario.onActivity(activity -> {
            NavHostFragment host = (NavHostFragment) activity.getSupportFragmentManager().findFragmentById(R.id.main);
            assertEquals(R.id.detailFragment, host.getNavController().getCurrentDestination().getId());
            assertEquals(expected, host.getNavController().getCurrentBackStackEntry().getArguments().getLong("restaurantId"));
        });
    }

    private RestaurantReminderWorker worker() {
        return TestWorkerBuilder.from(context, RestaurantReminderWorker.class, Runnable::run).build();
    }
}
