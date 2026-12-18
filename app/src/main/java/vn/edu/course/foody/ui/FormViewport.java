package vn.edu.course.foody.ui;

import android.graphics.Rect;
import android.view.View;
import android.widget.EditText;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import vn.edu.course.foody.R;

/** MainActivity applies IME insets once. Keep a usable editing area on short resized windows. */
final class FormViewport {
    private FormViewport() { }

    static void install(View root) {
        View header = root.findViewById(R.id.formHeader);
        View steps = root.findViewById(R.id.formSteps);
        int compact = Math.round(280 * root.getResources().getDisplayMetrics().density);
        root.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (b - t == oldB - oldT) return;
            WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(v);
            boolean typing = insets != null && insets.isVisible(WindowInsetsCompat.Type.ime());
            int visibility = typing && b - t < compact ? View.GONE : View.VISIBLE;
            header.setVisibility(visibility);
            if (steps != null) steps.setVisibility(visibility);
            if (!typing || !(v.findFocus() instanceof EditText)) return;
            EditText field = (EditText) v.findFocus();
            field.post(() -> {
                if (!field.isAttachedToWindow() || !field.hasFocus()) return;
                Rect caret = new Rect();
                field.getFocusedRect(caret);
                caret.inset(0, -field.getResources().getDimensionPixelSize(R.dimen.foody_space_2));
                field.requestRectangleOnScreen(caret, true);
            });
        });
    }
}
