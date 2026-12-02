package vn.edu.course.foody;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.content.res.Configuration;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.os.LocaleListCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import vn.edu.course.foody.data.FoodyPreferences;
import vn.edu.course.foody.reminders.RestaurantReminders;

public class MainActivity extends AppCompatActivity {
    public static final String EXTRA_RESTAURANT_ID = "vn.edu.course.foody.RESTAURANT_ID";

    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    ((FoodyApplication) getApplication()).preferences().setRemindersEnabled(false);
                    RestaurantReminders.syncSchedule(this);
                    Toast.makeText(this, R.string.reminders_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FoodyApplication application = (FoodyApplication) getApplication();
        AppCompatDelegate.setDefaultNightMode(application.preferences().themeMode());
        if (application.preferences().initializeLanguage() && application.isNewInstall()
                && AppCompatDelegate.getApplicationLocales().isEmpty()) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("vi"));
        }
        WindowCompat.enableEdgeToEdge(getWindow());
        boolean dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(!dark);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(!dark);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        if (savedInstanceState == null) openReminder(getIntent());
        FoodyPreferences preferences = application.preferences();
        if (Build.VERSION.SDK_INT >= 33 && preferences.remindersEnabled()
                && !preferences.notificationPermissionRequested()
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            preferences.markNotificationPermissionRequested();
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openReminder(intent);
    }

    private void openReminder(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_RESTAURANT_ID)) return;
        long id = intent.getLongExtra(EXTRA_RESTAURANT_ID, 0);
        intent.removeExtra(EXTRA_RESTAURANT_ID);
        // IDs may be negative for bundled samples. Only zero is invalid.
        if (id == 0) return;
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.main);
        if (host == null) return;
        NavController nav = host.getNavController();
        Bundle arguments = new Bundle();
        arguments.putLong("restaurantId", id);
        nav.navigate(R.id.detailFragment, arguments, new NavOptions.Builder()
                .setPopUpTo(R.id.homeFragment, false).setLaunchSingleTop(true).build());
    }
}
