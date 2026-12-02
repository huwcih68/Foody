package vn.edu.course.foody.data;

import android.content.Context;
import android.content.SharedPreferences;

public final class FoodyPreferences {
    private final SharedPreferences preferences;

    public FoodyPreferences(Context context) {
        preferences = context.getSharedPreferences("foody_settings", Context.MODE_PRIVATE);
    }

    public boolean isNameOrder() {
        return preferences.getBoolean("sort_by_name", false);
    }

    public void setNameOrder(boolean sortByName) {
        preferences.edit().putBoolean("sort_by_name", sortByName).apply();
    }

    public int themeMode() {
        return preferences.getInt("theme_mode", -1);
    }

    public void setThemeMode(int mode) {
        preferences.edit().putInt("theme_mode", mode).apply();
    }

    public boolean initializeLanguage() {
        if (preferences.getBoolean("language_initialized", false)) return false;
        preferences.edit().putBoolean("language_initialized", true).apply();
        return true;
    }

    public boolean remindersEnabled() {
        return preferences.getBoolean("daily_reminders", true);
    }

    public void setRemindersEnabled(boolean enabled) {
        preferences.edit().putBoolean("daily_reminders", enabled).apply();
    }

    public boolean notificationPermissionRequested() {
        return preferences.getBoolean("notification_permission_requested", false);
    }

    public void markNotificationPermissionRequested() {
        preferences.edit().putBoolean("notification_permission_requested", true).apply();
    }
}
