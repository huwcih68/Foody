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
            int[] resources = {R.font.be_vietnam_pro_regular, R.font.be_vietnam_pro_medium, R.font.be_vietnam_pro_semibold, R.font.be_vietnam_pro_bold};
            boolean own = false;
            for (int resource : resources) if (ResourcesCompat.getFont(root.getContext(), resource).equals(current)) { own = true; break; }
            if (!own) text.setTypeface(ResourcesCompat.getFont(root.getContext(), text instanceof Button ? R.font.be_vietnam_pro_semibold
                    : current != null && current.isBold() ? R.font.be_vietnam_pro_bold : R.font.be_vietnam_pro_regular));
        }
        if (root instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) apply(((ViewGroup) root).getChildAt(i));
    }
}
