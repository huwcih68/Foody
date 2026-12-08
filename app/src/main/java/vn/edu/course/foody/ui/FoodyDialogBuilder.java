package vn.edu.course.foody.ui;

import android.content.Context;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

final class FoodyDialogBuilder extends MaterialAlertDialogBuilder {
    FoodyDialogBuilder(Context context) { super(context); }
    @Override public AlertDialog show() {
        AlertDialog dialog = super.show();
        if (dialog.getWindow() != null && android.os.Build.VERSION.SDK_INT >= 31) {
            dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
            android.view.WindowManager.LayoutParams attributes = dialog.getWindow().getAttributes();
            attributes.setBlurBehindRadius(18); dialog.getWindow().setAttributes(attributes);
            dialog.getWindow().setBackgroundBlurRadius(24);
        }
        if (dialog.getWindow() != null) dialog.getWindow().getDecorView().post(() -> {
            if (dialog.isShowing()) FoodyTypography.apply(dialog.getWindow().getDecorView());
        });
        return dialog;
    }
}
