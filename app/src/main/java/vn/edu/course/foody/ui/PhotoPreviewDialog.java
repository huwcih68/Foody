package vn.edu.course.foody.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import vn.edu.course.foody.R;

public final class PhotoPreviewDialog extends DialogFragment {
    private static final String TAG = "foodyPhoto";

    static void open(FragmentManager manager, String uri) {
        present(manager, create(uri));
    }

    static void open(FragmentManager manager, int resource) {
        if (resource == 0) return;
        PhotoPreviewDialog preview = create("");
        preview.requireArguments().putInt("resource", resource);
        present(manager, preview);
    }

    private static void present(FragmentManager manager, PhotoPreviewDialog preview) {
        if (!manager.isDestroyed() && !manager.isStateSaved() && manager.findFragmentByTag(TAG) == null) {
            preview.showNow(manager, TAG);
        }
    }

    static PhotoPreviewDialog create(String uri) {
        PhotoPreviewDialog result = new PhotoPreviewDialog();
        Bundle args = new Bundle();
        args.putString("uri", uri);
        result.setArguments(args);
        return result;
    }

    @NonNull @Override public Dialog onCreateDialog(Bundle state) {
        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LiquidSceneLayout root = new LiquidSceneLayout(requireContext(), null);
        // This dialog owns the photograph, so its lens must not sample the form behind the window.
        ImageView image = new ImageView(requireContext());
        image.setId(R.id.main);
        image.setBackgroundColor(Color.BLACK);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setContentDescription(getString(R.string.close_photo));
        image.setOnClickListener(v -> dismiss());
        root.addView(image, new FrameLayout.LayoutParams(-1, -1));
        int resource = requireArguments().getInt("resource");
        if (resource != 0) {
            RestaurantPhotos.load(image, resource);
        } else {
            ProgressBar loading = new ProgressBar(requireContext());
            root.addView(loading, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            TextView error = new TextView(requireContext());
            error.setTextAppearance(R.style.FoodyBody);
            error.setTextColor(Color.WHITE);
            error.setText(R.string.photo_unavailable);
            error.setVisibility(View.GONE);
            root.addView(error, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
            int bound = Math.min(1920, Math.max(metrics.widthPixels, metrics.heightPixels));
            ReviewPhotos.load(image, Uri.parse(requireArguments().getString("uri", "")), bound, success -> {
                loading.setVisibility(View.GONE);
                error.setVisibility(success ? View.GONE : View.VISIBLE);
            });
        }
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
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.black);
            dialog.getWindow().setWindowAnimations(FoodyMotion.enabled(requireContext())
                    ? R.style.FoodyDialogMotion : 0);
        }
        return dialog;
    }

    @Override public void onStart() {
        super.onStart();
        Window window = requireDialog().getWindow();
        if (window != null) window.setLayout(-1, -1);
    }
}
