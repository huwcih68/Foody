package vn.edu.course.foody;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.widget.TextView;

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
import java.util.function.Predicate;

import com.google.android.material.materialswitch.MaterialSwitch;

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

    @org.junit.Before public void suppressInteractivePermissionPrompt() {
        // Permission grant/denial is tested separately; a system dialog must not pause recreation tests.
        new FoodyPreferences(context).markNotificationPermissionRequested();
    }

    @Test public void roomPicksFavouriteBeforeOtherRestaurants() {
        FoodyDatabase db = Room.inMemoryDatabaseBuilder(context, FoodyDatabase.class).build();
        try {
            db.restaurantDao().insert(new Restaurant(1, "Other", "A", "", "rice", false));
            db.restaurantDao().insert(new Restaurant(-7, "Favourite", "B", "", "cafe", true));
            for (int i = 0; i < 15; i++) assertEquals(-7, db.restaurantDao().pickReminderRestaurant().id);
        } finally {
            db.close();
        }
    }

    @Test public void roomHandlesEmptyTableAndNoFavourites() {
        FoodyDatabase db = Room.inMemoryDatabaseBuilder(context, FoodyDatabase.class).build();
        try {
            assertNull(db.restaurantDao().pickReminderRestaurant());
            db.restaurantDao().insert(new Restaurant(9, "Only restaurant", "A", "", "rice", false));
            assertEquals(9, db.restaurantDao().pickReminderRestaurant().id);
        } finally {
            db.close();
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
            WorkInfo original = first.stream().filter(i -> !i.getState().isFinished()).findFirst()
                    .orElseThrow(() -> new AssertionError("No reminder scheduled"));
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
            long deadline = SystemClock.elapsedRealtime() + 10000;
            do {
                for (android.service.notification.StatusBarNotification n : manager.getActiveNotifications()) {
                    if (n.getId() == RestaurantReminders.NOTIFICATION_ID) posted = n.getNotification();
                }
                if (posted == null) SystemClock.sleep(100);
            } while (posted == null && SystemClock.elapsedRealtime() < deadline);
            assertNotNull(posted);
            String name = posted.extras.getString(Notification.EXTRA_TITLE);
            assertNotNull(name);
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
                posted.contentIntent.send();
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                await(scenario, activity -> {
                    NavHostFragment host = (NavHostFragment) activity.getSupportFragmentManager()
                            .findFragmentById(R.id.main);
                    return host.getNavController().getCurrentDestination().getId() == R.id.detailFragment;
                });
                scenario.onActivity(activity -> {
                    NavHostFragment host = (NavHostFragment) activity.getSupportFragmentManager()
                            .findFragmentById(R.id.main);
                    assertEquals(R.id.detailFragment, host.getNavController().getCurrentDestination().getId());
                });
                await(scenario, activity -> {
                    TextView title = activity.findViewById(R.id.detailName);
                    return title != null && name.contentEquals(title.getText());
                });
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

    @Test public void workerWithoutNotificationPermissionExitsSuccessfully() {
        assumeTrue(!RestaurantReminders.canNotify(context));
        FoodyPreferences prefs = new FoodyPreferences(context);
        boolean previous = prefs.remindersEnabled();
        try {
            prefs.setRemindersEnabled(true);
            assertEquals(ListenableWorker.Result.success(), worker().doWork());
        } finally {
            prefs.setRemindersEnabled(previous);
        }
    }

    @Test public void reminderSwitchPersistsAfterRecreation() {
        assumeTrue(RestaurantReminders.canNotify(context));
        FoodyPreferences prefs = new FoodyPreferences(context);
        boolean previous = prefs.remindersEnabled();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            await(scenario, activity -> activity.findViewById(R.id.homeSettings) != null);
            scenario.onActivity(activity -> activity.findViewById(R.id.homeSettings).performClick());
            await(scenario, activity -> activity.findViewById(R.id.profileReminders) != null);
            scenario.onActivity(activity -> {
                MaterialSwitch toggle = activity.findViewById(R.id.profileReminders);
                toggle.setChecked(false);
                assertFalse(new FoodyPreferences(activity).remindersEnabled());
                toggle.performClick();
                assertTrue(new FoodyPreferences(activity).remindersEnabled());
            });
            scenario.recreate();
            await(scenario, activity -> activity.findViewById(R.id.profileReminders) != null);
            scenario.onActivity(activity -> {
                MaterialSwitch toggle = activity.findViewById(R.id.profileReminders);
                assertTrue(toggle.isChecked());
                toggle.performClick();
                assertFalse(new FoodyPreferences(activity).remindersEnabled());
            });
            scenario.recreate();
            await(scenario, activity -> activity.findViewById(R.id.profileReminders) != null);
            scenario.onActivity(activity -> assertFalse(
                    ((MaterialSwitch) activity.findViewById(R.id.profileReminders)).isChecked()));
        } finally {
            prefs.setRemindersEnabled(previous);
            RestaurantReminders.syncSchedule(context);
        }
    }

    private void await(ActivityScenario<MainActivity> scenario, Predicate<MainActivity> condition) {
        long deadline = SystemClock.elapsedRealtime() + 15000;
        do {
            boolean[] matched = {false};
            scenario.onActivity(activity -> matched[0] = condition.test(activity));
            if (matched[0]) return;
            SystemClock.sleep(100);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Expected reminder screen or restaurant title was not displayed");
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
