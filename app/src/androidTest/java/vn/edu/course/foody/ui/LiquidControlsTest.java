package vn.edu.course.foody.ui;

import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

import vn.edu.course.foody.MainActivity;
import vn.edu.course.foody.R;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class LiquidControlsTest {
    @Test public void menuAndDialogKeepNativeChoicesAndMeasureTheGlassPane() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(a -> a.findViewById(R.id.tabProfile).performClick());
            await(scenario, a -> a.findViewById(R.id.profileMenu) != null);
            AtomicReference<AlertDialog> shown = new AtomicReference<>();
            AtomicInteger selection = new AtomicInteger(-1);
            scenario.onActivity(a -> {
                assertTrue(a.findViewById(R.id.profileMenu) instanceof LiquidGlassLayout);
                assertTrue(a.findViewById(R.id.profileReminders) instanceof LiquidGlassSwitch);
                AlertDialog dialog = new FoodyDialogBuilder(a)
                        .setTitle(R.string.appearance)
                        .setSingleChoiceItems(new CharSequence[]{a.getText(R.string.appearance_light),
                                a.getText(R.string.appearance_dark)}, 0,
                                (d, index) -> selection.set(index))
                        .setNegativeButton(R.string.close, null).create();
                shown.set(dialog);
                dialog.show();
            });
            await(scenario, a -> shown.get().getListView().getChildCount() >= 2);
            scenario.onActivity(a -> {
                AlertDialog dialog = shown.get();
                try {
                    ViewGroup content = dialog.findViewById(android.R.id.content);
                    assertNotNull(content);
                    View pane = content.getChildAt(0);
                    assertTrue(pane instanceof LiquidGlassLayout);
                    assertTrue(pane.getWidth() > 0 && pane.getHeight() > 0);
                    assertEquals(content.getHeight(), pane.getHeight());
                    assertEquals(0, dialog.getListView().getCheckedItemPosition());
                    dialog.getListView().performItemClick(dialog.getListView().getChildAt(1), 1, 1);
                    assertEquals(1, selection.get());
                    assertEquals(1, dialog.getListView().getCheckedItemPosition());
                } finally {
                    dialog.dismiss();
                }
            });
        }
    }

    @Test public void formFocusPreservesValidationAndSwitchEmitsOneChangePerClick() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            // Attach the production layout without its draft-saving controller.
            AtomicReference<View> form = new AtomicReference<>();
            scenario.onActivity(a -> {
                ViewGroup host = a.findViewById(android.R.id.content);
                View root = a.getLayoutInflater().inflate(R.layout.fragment_restaurant_form, host, false);
                form.set(root);
                host.addView(root);
            });
            await(scenario, a -> form.get().isLaidOut());
            scenario.onActivity(a -> {
                LiquidTextInputLayout field = form.get().findViewById(R.id.restaurantNameLayout);
                EditText editor = field.getEditText();
                assertNotNull(editor);
                editor.setShowSoftInputOnFocus(false);
                assertTrue(editor.requestFocus());
                field.setError(a.getString(R.string.restaurant_name));
                assertEquals(a.getString(R.string.restaurant_name), field.getError());
                assertTrue(field.getBoxStrokeWidthFocused() > field.getBoxStrokeWidth());
                field.setError(null);
                assertNull(field.getError());
                form.get().findViewById(R.id.formStep0).setVisibility(View.GONE);
                form.get().findViewById(R.id.formStep3).setVisibility(View.VISIBLE);
            });
            await(scenario, a -> form.get().findViewById(R.id.restaurantAllDay).getHeight() > 0);
            scenario.onActivity(a -> {
                LiquidGlassSwitch toggle = form.get().findViewById(R.id.restaurantAllDay);
                assertTrue(toggle.getHeight() >= 48 * a.getResources().getDisplayMetrics().density);
                boolean original = toggle.isChecked();
                AtomicInteger changes = new AtomicInteger();
                toggle.setOnCheckedChangeListener((button, checked) -> changes.incrementAndGet());
                toggle.performClick();
                assertEquals(!original, toggle.isChecked());
                toggle.performClick();
                assertEquals(original, toggle.isChecked());
                assertEquals(2, changes.get());
                ((ViewGroup) form.get().getParent()).removeView(form.get());
            });
        }
    }

    private static void await(ActivityScenario<MainActivity> scenario, Predicate<MainActivity> ready) {
        long end = SystemClock.elapsedRealtime() + 10000;
        boolean[] result = {false};
        do {
            scenario.onActivity(a -> result[0] = ready.test(a));
            if (result[0]) return;
            SystemClock.sleep(50);
        } while (SystemClock.elapsedRealtime() < end);
        fail("Timed out waiting for the glass control to be laid out");
    }
}
