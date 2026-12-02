package vn.edu.course.foody.reminders;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.FoodyPreferences;

public final class RestaurantReminders {
    public static final String CHANNEL_ID = "restaurant_reminders";
    public static final String WORK_NAME = "daily-restaurant-reminder";
    public static final int NOTIFICATION_ID = 5001;

    private RestaurantReminders() { }

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.reminder_channel_description));
            context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    public static boolean canNotify(Context context) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false;
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = context.getSystemService(NotificationManager.class)
                    .getNotificationChannel(CHANNEL_ID);
            return channel != null && channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
        }
        return true;
    }

    public static PeriodicWorkRequest dailyRequest() {
        // First reminder tomorrow; execution is inexact and managed by Android.
        // No network constraint: all data comes from the local Room database.
        return new PeriodicWorkRequest.Builder(RestaurantReminderWorker.class, 1, TimeUnit.DAYS)
                .setInitialDelay(1, TimeUnit.DAYS)
                .addTag(WORK_NAME)
                .build();
    }

    public static void syncSchedule(Context context) {
        WorkManager manager = WorkManager.getInstance(context);
        if (new FoodyPreferences(context).remindersEnabled()) {
            manager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, dailyRequest());
        } else {
            manager.cancelUniqueWork(WORK_NAME);
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID);
        }
    }
}
