package vn.edu.course.foody.reminders;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.MainActivity;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.FoodyPreferences;
import vn.edu.course.foody.data.Restaurant;

public final class RestaurantReminderWorker extends Worker {
    public RestaurantReminderWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull @Override public Result doWork() {
        Context context = getApplicationContext();
        if (isStopped() || !new FoodyPreferences(context).remindersEnabled()
                || !RestaurantReminders.canNotify(context)) return Result.success();

        // Worker runs off the main thread; Room remains the only source of data.
        Restaurant restaurant = ((FoodyApplication) context).repository().pickReminderRestaurant();
        if (restaurant == null || isStopped()) return Result.success();

        Intent open = new Intent(context, MainActivity.class)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .putExtra(MainActivity.EXTRA_RESTAURANT_ID, restaurant.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent tap = PendingIntent.getActivity(context, RestaurantReminders.NOTIFICATION_ID, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        android.app.Notification notification = new NotificationCompat.Builder(context,
                RestaurantReminders.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_restaurant_reminder)
                .setContentTitle(restaurant.name)
                .setContentText(context.getString(R.string.reminder_text))
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build();
        // Recheck after reading Room in case reminders were disabled in the meantime.
        if (isStopped() || !new FoodyPreferences(context).remindersEnabled()
                || !RestaurantReminders.canNotify(context)) return Result.success();
        try {
            NotificationManagerCompat.from(context).notify(RestaurantReminders.NOTIFICATION_ID, notification);
        } catch (SecurityException revokedPermission) {
            // Permission can be revoked between checking it and posting.
            return Result.success();
        }
        return Result.success();
    }
}
