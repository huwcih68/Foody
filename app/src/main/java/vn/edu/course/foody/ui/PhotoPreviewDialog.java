package vn.edu.course.foody.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.ContributionPhotos;

public final class PhotoPreviewDialog extends DialogFragment {
    static PhotoPreviewDialog create(String uri) {
        PhotoPreviewDialog result = new PhotoPreviewDialog();
        Bundle args = new Bundle();
        args.putString("uri", uri);
        result.setArguments(args);
        return result;
    }

    @NonNull @Override public Dialog onCreateDialog(Bundle state) {
        Dialog dialog = new Dialog(requireContext());
        LiquidSceneLayout root = new LiquidSceneLayout(requireContext(), null);
        // This dialog owns the photograph, so its lens must not sample the form behind the window.
        ImageView image = new ImageView(requireContext());
        image.setId(R.id.main);
        image.setBackgroundColor(Color.BLACK);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setContentDescription(getString(R.string.open_photo));
        root.addView(image, new FrameLayout.LayoutParams(-1, -1));
        GlassImageButton close = new GlassImageButton(requireContext(), null);
        close.setImageResource(R.drawable.ic_foody_close);
        close.setContentDescription(getString(R.string.close_photo));
        close.setOnClickListener(v -> dismiss());
        float density = getResources().getDisplayMetrics().density;
        int size = Math.round(52 * density);
        int margin = Math.round(12 * density);
        FrameLayout.LayoutParams overlay = new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.END);
        overlay.topMargin = margin;
        overlay.setMarginEnd(margin);
        root.addView(close, overlay);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            int end = view.getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL
                    ? bars.left : bars.right;
            if (overlay.topMargin != bars.top + margin || overlay.getMarginEnd() != end + margin) {
                overlay.topMargin = bars.top + margin;
                overlay.setMarginEnd(end + margin);
                close.setLayoutParams(overlay);
            }
            return insets;
        });
        dialog.setContentView(root);
        ContributionPhotos.load(image, requireArguments().getString("uri", ""), 1600);
        return dialog;
    }

    @Override public void onStart() {
        super.onStart();
        Window window = requireDialog().getWindow();
        if (window != null) window.setLayout(-1, -1);
    }
}
