package vn.edu.course.foody.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.ContributionPhotos;

public final class PhotoPreviewDialog extends DialogFragment {
    static PhotoPreviewDialog create(String uri) {
        PhotoPreviewDialog result = new PhotoPreviewDialog(); Bundle args = new Bundle(); args.putString("uri", uri); result.setArguments(args); return result;
    }
    @NonNull @Override public Dialog onCreateDialog(Bundle state) {
        Dialog dialog = new Dialog(requireContext()); FrameLayout root = new FrameLayout(requireContext()); root.setBackgroundColor(Color.BLACK);
        ImageView image = new ImageView(requireContext()); image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setContentDescription(getString(R.string.open_photo)); root.addView(image, new FrameLayout.LayoutParams(-1, -1));
        androidx.appcompat.widget.AppCompatImageButton close = new androidx.appcompat.widget.AppCompatImageButton(requireContext());
        close.setImageResource(R.drawable.ic_foody_close); close.setColorFilter(Color.WHITE); close.setBackgroundColor(Color.TRANSPARENT);
        close.setContentDescription(getString(R.string.close_photo)); close.setOnClickListener(v -> dismiss());
        int size = Math.round(56 * getResources().getDisplayMetrics().density);
        root.addView(close, new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.END));
        dialog.setContentView(root); ContributionPhotos.load(image, requireArguments().getString("uri", ""), 1600);
        return dialog;
    }
    @Override public void onStart() { super.onStart(); if (getDialog() != null && getDialog().getWindow() != null) getDialog().getWindow().setLayout(-1, -1); }
}
