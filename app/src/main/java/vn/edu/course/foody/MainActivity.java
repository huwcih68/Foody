package vn.edu.course.foody;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.content.res.Configuration;
import com.google.android.material.snackbar.Snackbar;
import vn.edu.course.foody.ui.GlassNotice;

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
import vn.edu.course.foody.ui.ThemeCrossfade;
import vn.edu.course.foody.ui.LiquidBottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private LiquidBottomNavigationView bottom;
    private NavController navigation;
    private boolean keyboardVisible;
    private int requestedTab;
    public static final String EXTRA_RESTAURANT_ID = "vn.edu.course.foody.RESTAURANT_ID";

    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    ((FoodyApplication) getApplication()).preferences().setRemindersEnabled(false);
                    RestaurantReminders.syncSchedule(this);
                    GlassNotice.make(findViewById(R.id.activityRoot), R.string.reminders_permission_denied, Snackbar.LENGTH_LONG).show();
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
        if (savedInstanceState == null) vn.edu.course.foody.ui.FoodySplash.install(this);
        NavHostFragment rootHost = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.main);
        navigation = rootHost.getNavController();
        bottom = findViewById(R.id.bottomNav);
        if (savedInstanceState != null) {
            requestedTab = savedInstanceState.getInt("liquidTab", R.id.tabHome);
            bottom.setSelectedItemId(requestedTab, false);
        }
        bottom.setOnItemSelectedListener(id -> {
            if (getSupportFragmentManager().isStateSaved()) return false;
            requestedTab = id;
            if (id == R.id.tabBrowse || id == R.id.tabSaved) {
                navigateRoot(R.id.browseFragment);
                navigation.getCurrentBackStackEntry().getSavedStateHandle()
                        .set("requestedFilter", id == R.id.tabSaved ? "SAVED" : "RESTORE");
            } else navigateRoot(id == R.id.tabHome ? R.id.homeFragment : R.id.profileFragment);
            return true;
        });
        navigation.addOnDestinationChangedListener((controller, destination, args) -> {
            int id = destination.getId();
            if (id == R.id.homeFragment) bottom.setSelectedItemId(R.id.tabHome);
            else if (id == R.id.profileFragment) bottom.setSelectedItemId(R.id.tabProfile);
            else if (id == R.id.browseFragment)
                bottom.setSelectedItemId(requestedTab == R.id.tabSaved
                        || requestedTab == 0 && bottom.getSelectedItemId() == R.id.tabSaved
                        ? R.id.tabSaved : R.id.tabBrowse);
            requestedTab = 0;
            updateBottomVisibility();
        });
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activityRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            updateBottomVisibility();
            return insets;
        });
        if (savedInstanceState == null) openReminder(getIntent());
        else ThemeCrossfade.resume(this);
        FoodyPreferences preferences = application.preferences();
        if (Build.VERSION.SDK_INT >= 33 && preferences.remindersEnabled()
                && !preferences.notificationPermissionRequested()
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            preferences.markNotificationPermissionRequested();
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    public void syncBottomTab(int id) { if (bottom != null) bottom.setSelectedItemId(id); }

    public void openBrowse(String filter) {
        requestedTab = "SAVED".equals(filter) ? R.id.tabSaved : R.id.tabBrowse;
        navigateRoot(R.id.browseFragment);
        navigation.getCurrentBackStackEntry().getSavedStateHandle().set("requestedFilter", filter == null ? "ALL" : filter);
    }

    public void openSearch() {
        openBrowse(null);
        navigation.getCurrentBackStackEntry().getSavedStateHandle().set("focusSearch", true);
    }

    private void navigateRoot(int destination) {
        if (navigation.getCurrentDestination() != null && navigation.getCurrentDestination().getId() == destination) {
            // Browse and Saved share a destination, so no destination callback will run here.
            if (requestedTab != 0) bottom.setSelectedItemId(requestedTab);
            requestedTab = 0;
            return;
        }
        navigation.navigate(destination, null, new NavOptions.Builder().setLaunchSingleTop(true)
                .setRestoreState(true).setPopUpTo(R.id.homeFragment, false, true).build());
    }

    private void updateBottomVisibility() {
        int id = navigation.getCurrentDestination() == null ? 0 : navigation.getCurrentDestination().getId();
        boolean root = id == R.id.homeFragment || id == R.id.browseFragment || id == R.id.profileFragment;
        bottom.setVisibility(root && !keyboardVisible ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (bottom != null) out.putInt("liquidTab", bottom.getSelectedItemId());
        super.onSaveInstanceState(out);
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
