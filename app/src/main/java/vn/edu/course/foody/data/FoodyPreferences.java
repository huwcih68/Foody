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

    public boolean initializeLanguage() {
        if (preferences.getBoolean("language_initialized", false)) return false;
        preferences.edit().putBoolean("language_initialized", true).apply();
        return true;
    }
}
