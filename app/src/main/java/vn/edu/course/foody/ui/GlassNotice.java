package vn.edu.course.foody.ui;

import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.annotation.StringRes;
import com.google.android.material.snackbar.Snackbar;
import vn.edu.course.foody.R;

/** Keep Material's action, accessibility timeout, dismissal and queue semantics. */
public final class GlassNotice {
    private GlassNotice() { }

    public static Snackbar make(View parent, @StringRes int message, int duration) {
        return make(parent, parent.getResources().getText(message), duration);
    }

    static Snackbar make(View parent, CharSequence message, int duration) {
        Snackbar notice = Snackbar.make(parent, message, duration);
        ViewGroup host = (ViewGroup) notice.getView();
        notice.setBackgroundTint(Color.TRANSPARENT);
        notice.setTextColor(parent.getContext().getColor(R.color.foody_ink));
        notice.setActionTextColor(parent.getContext().getColor(R.color.foody_primary));
        notice.setAnimationMode(Snackbar.ANIMATION_MODE_FADE);
        host.setElevation(0);
        LiquidGlassLayout glass = new LiquidGlassLayout(host.getContext());
        glass.setCornerRadiusDp(24);
        glass.setMaterial(GlassBackdrop.Material.CARD);
        glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        // Snackbar.setAction looks up its content at child zero. Preserve that contract.
        glass.setTranslationZ(-1);
        host.addView(glass, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View bar = parent.getRootView().findViewById(R.id.bottomNav);
        if (bar != null && bar.isShown()) notice.setAnchorView(bar);
        return notice;
    }
}
