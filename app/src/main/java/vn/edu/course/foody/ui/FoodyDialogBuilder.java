package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import vn.edu.course.foody.R;

/** Preserve AlertDialog focus, keyboard and list behaviour, including create().show() callers. */
final class FoodyDialogBuilder extends MaterialAlertDialogBuilder {
    FoodyDialogBuilder(Context context) {
        super(context);
        // The builder still applies its own window insets and outside-touch handling.
        setBackground(new ColorDrawable(Color.TRANSPARENT));
    }

    @Override public AlertDialog create() {
        AlertDialog dialog = super.create();
        Window window = dialog.getWindow();
        if (window == null) return dialog;
        window.setDimAmount(.30f);
        window.setWindowAnimations(FoodyMotion.enabled(getContext()) ? R.style.FoodyDialogMotion : 0);
        window.getDecorView().addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View decor) {
                decor.removeOnAttachStateChangeListener(this);
                ViewGroup content = dialog.findViewById(android.R.id.content);
                if (content != null) installPane(dialog, content);
            }

            @Override public void onViewDetachedFromWindow(View decor) { }
        });
        return dialog;
    }

    static void decorate(android.app.Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null) return;
        ViewGroup content = window.findViewById(android.R.id.content);
        if (content == null || content.getChildAt(0) instanceof LiquidGlassLayout) return;
        window.setDimAmount(.30f);
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        installPane(dialog, content);
    }

    private static void installPane(android.app.Dialog dialog, ViewGroup content) {
        float density = content.getResources().getDisplayMetrics().density;
        LiquidGlassLayout glass = new LiquidGlassLayout(content.getContext(), null);
        glass.setMaterial(GlassBackdrop.Material.CARD);
        glass.setCornerRadiusDp(30);
        glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        content.addView(glass, 0, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 30 * density);
            }
        });
        content.setClipToOutline(true);
        content.setElevation(6 * density);
        for (int which : new int[]{AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL,
                AlertDialog.BUTTON_POSITIVE}) {
            if (!(dialog instanceof AlertDialog)) break;
            Button button = ((AlertDialog) dialog).getButton(which);
            if (button == null) continue;
            button.setMinHeight(Math.round(48 * density));
            button.setTextColor(content.getContext().getColor(R.color.foody_ink));
            FoodyMotion.press(button);
        }
        content.post(() -> {
            if (dialog.isShowing()) FoodyTypography.apply(content);
        });
        if (!FoodyMotion.enabled(content.getContext())) return;
        content.setScaleX(.92f);
        content.setScaleY(.92f);
        content.setAlpha(0f);
        content.animate().alpha(1f).setDuration(FoodyMotion.MICRO).start();
        // 16 rad/s in the reference dialog corresponds to 256 stiffness at unit mass.
        SpringAnimation open = new SpringAnimation(content, SpringAnimation.SCALE_X)
                .setSpring(new SpringForce(1).setDampingRatio(.68f).setStiffness(256f));
        open.addUpdateListener((a, scale, velocity) -> content.setScaleY(scale));
        content.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { }
            @Override public void onViewDetachedFromWindow(View v) {
                v.removeOnAttachStateChangeListener(this);
                open.cancel();
                v.animate().cancel();
                v.setScaleX(1);
                v.setScaleY(1);
                v.setAlpha(1);
            }
        });
        open.start();
    }
}
