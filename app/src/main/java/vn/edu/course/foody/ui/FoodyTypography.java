package vn.edu.course.foody.ui;

import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import androidx.core.content.res.ResourcesCompat;
import vn.edu.course.foody.R;

/** Covers programmatic/platform dialog text as well as XML typography. */
public final class FoodyTypography {
    private FoodyTypography() { }
    public static void apply(View root) {
        if (root instanceof TextView) {
            TextView text = (TextView) root;
            Typeface current = text.getTypeface();
            if (current == null || !current.equals(Typeface.MONOSPACE))
                text.setTypeface(Typeface.SERIF, text instanceof Button || current != null && current.isBold()
                        ? Typeface.BOLD : Typeface.NORMAL);
        }
        if (root instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) apply(((ViewGroup) root).getChildAt(i));
    }
}
