package vn.edu.course.foody.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.FoodyPreferences;
import vn.edu.course.foody.reminders.RestaurantReminders;

public final class ProfileFragment extends Fragment {
    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                FoodyPreferences prefs = ((FoodyApplication) requireActivity().getApplication()).preferences();
                prefs.setRemindersEnabled(granted);
                RestaurantReminders.syncSchedule(requireContext());
                if (!granted) Toast.makeText(requireContext(), R.string.reminders_permission_denied,
                        Toast.LENGTH_LONG).show();
                updateReminderViews();
            });

    public ProfileFragment() { super(R.layout.fragment_profile); }

    @Override public void onViewCreated(@NonNull View view, Bundle savedState) {
        FoodyApplication app = (FoodyApplication) requireActivity().getApplication();
        FoodyPreferences prefs = app.preferences();
        NavController nav = NavHostFragment.findNavController(this);
        TextView count = view.findViewById(R.id.profileSavedCount);
        app.repository().observeAll().observe(getViewLifecycleOwner(), items -> {
            int saved = 0;
            for (vn.edu.course.foody.data.RestaurantSummary item : items)
                if (item.restaurant.favorite) saved++;
            count.setText(getString(R.string.profile_saved_count, saved));
        });
        BottomNavigationView bottom = view.findViewById(R.id.bottomNav);
        bottom.setSelectedItemId(R.id.tabProfile);
        bottom.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.tabHome) nav.popBackStack(R.id.homeFragment, false);
            else if (id == R.id.tabBrowse || id == R.id.tabSaved)
                openBrowse(nav, id == R.id.tabSaved);
            return true;
        });
        view.findViewById(R.id.profileOpenSaved).setOnClickListener(v -> openBrowse(nav, true));
        view.findViewById(R.id.profileAppearance).setOnClickListener(v -> {
            int[] modes = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                    AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};
            int choice = prefs.themeMode() == modes[1] ? 1 : prefs.themeMode() == modes[2] ? 2 : 0;
            new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.appearance)
                    .setSingleChoiceItems(new CharSequence[]{getText(R.string.appearance_system),
                            getText(R.string.appearance_light), getText(R.string.appearance_dark)}, choice,
                            (dialog, selected) -> {
                                prefs.setThemeMode(modes[selected]);
                                dialog.dismiss();
                                AppCompatDelegate.setDefaultNightMode(modes[selected]);
                            }).setNegativeButton(R.string.close, null).show();
        });
        view.findViewById(R.id.profileLanguage).setOnClickListener(v -> {
            String[] tags = {"", "vi", "en"};
            String current = AppCompatDelegate.getApplicationLocales().toLanguageTags();
            int selected = current.startsWith("vi") ? 1 : current.startsWith("en") ? 2 : 0;
            new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.language)
                    .setSingleChoiceItems(new CharSequence[]{getText(R.string.language_system),
                            getText(R.string.language_vi), getText(R.string.language_en)}, selected,
                            (dialog, index) -> {
                                dialog.dismiss();
                                AppCompatDelegate.setApplicationLocales(
                                        LocaleListCompat.forLanguageTags(tags[index]));
                            }).setNegativeButton(R.string.close, null).show();
        });
        view.findViewById(R.id.profileSort).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.sort)
                        .setSingleChoiceItems(new CharSequence[]{getText(R.string.sort_recent),
                                        getText(R.string.sort_name)},
                                prefs.isNameOrder() ? 1 : 0, (dialog, choice) -> {
                                    prefs.setNameOrder(choice == 1);
                                    dialog.dismiss();
                                }).setNegativeButton(R.string.close, null).show());
        view.findViewById(R.id.profileNotificationSettings).setOnClickListener(v -> {
            Intent intent = Build.VERSION.SDK_INT >= 26
                    ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName())
                    : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + requireContext().getPackageName()));
            startActivity(intent);
        });
        updateReminderViews();
        for (int id : new int[]{R.id.profileOpenSaved, R.id.profileAppearance,
                R.id.profileLanguage, R.id.profileSort}) FoodyMotion.press(view.findViewById(id));
        if (savedState == null) FoodyMotion.enter(count, 12, 0);
    }

    @Override public void onResume() {
        super.onResume();
        updateReminderViews();
    }

    private void updateReminderViews() {
        View view = getView();
        if (view == null) return;
        FoodyPreferences prefs = ((FoodyApplication) requireActivity().getApplication()).preferences();
        boolean allowed = RestaurantReminders.canNotify(requireContext());
        MaterialSwitch toggle = view.findViewById(R.id.profileReminders);
        toggle.setOnCheckedChangeListener(null);
        toggle.setChecked(prefs.remindersEnabled() && allowed);
        ((TextView) view.findViewById(R.id.profileReminderStatus)).setText(!allowed
                ? R.string.reminders_permission_denied
                : prefs.remindersEnabled() ? R.string.reminders_on : R.string.reminders_off);
        view.findViewById(R.id.profileNotificationSettings).setVisibility(allowed ? View.GONE : View.VISIBLE);
        toggle.setOnCheckedChangeListener((button, enabled) -> {
            prefs.setRemindersEnabled(enabled);
            RestaurantReminders.syncSchedule(requireContext());
            if (enabled && Build.VERSION.SDK_INT >= 33
                    && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                prefs.markNotificationPermissionRequested();
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                if (enabled && !RestaurantReminders.canNotify(requireContext())) {
                    Toast.makeText(requireContext(), R.string.reminders_permission_denied, Toast.LENGTH_LONG).show();
                }
                updateReminderViews();
            }
        });
    }

    private void openBrowse(NavController nav, boolean saved) {
        if (nav.popBackStack(R.id.browseFragment, false)) {
            if (saved) nav.getCurrentBackStackEntry().getSavedStateHandle()
                    .set("requestedFilter", "SAVED");
        } else {
            Bundle args = new Bundle();
            if (saved) args.putString("initialFilter", "SAVED");
            nav.navigate(R.id.browseFragment, args);
        }
    }
}
