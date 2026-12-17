package vn.edu.course.foody.ui;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.util.Size;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.google.android.material.chip.ChipGroup;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import vn.edu.course.foody.R;

final class ReviewPhotos {
    private static final int THUMBNAIL_PIXELS = 320;
    private static final Executor DECODER = Executors.newFixedThreadPool(2);

    private ReviewPhotos() {}

    static List<String> parse(String encoded) {
        List<String> photos = new ArrayList<>();
        try {
            JSONArray values = new JSONArray(encoded);
            for (int i = 0; i < values.length(); i++) {
                String uri = values.optString(i);
                if (!uri.isEmpty()) photos.add(uri);
            }
        } catch (JSONException ignored) {
            // A malformed attachment list leaves the rest of the review readable.
        }
        return photos;
    }

    static void show(ChipGroup container, List<String> uris, Consumer<String> remove) {
        Context context = container.getContext();
        container.removeAllViews();
        container.setVisibility(uris.isEmpty() ? View.GONE : View.VISIBLE);
        int tileSize = dp(context, remove == null ? 74 : 96);
        for (int index = 0; index < uris.size(); index++) {
            String value = uris.get(index);
            FrameLayout tile = new FrameLayout(context);
            tile.setBackgroundResource(R.drawable.foody_thumbnail_background);
            tile.setClipToOutline(true);
            ImageView image = new ImageView(context);
            image.setContentDescription(context.getString(R.string.photo_number, index + 1));
            image.setImageResource(R.drawable.ic_foody_photo);
            image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            tile.addView(image, new FrameLayout.LayoutParams(tileSize, tileSize));
            if (remove != null) {
                GlassImageButton button = new GlassImageButton(context, null);
                button.setImageResource(R.drawable.ic_foody_close);
                button.setContentDescription(context.getString(R.string.remove_photo, index + 1));
                button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                int target = dp(context, 48);
                tile.addView(button, new FrameLayout.LayoutParams(target, target, Gravity.TOP | Gravity.END));
                button.setOnClickListener(v -> remove.accept(value));
            }
            container.addView(tile, new ViewGroup.MarginLayoutParams(tileSize, tileSize));
            load(image, Uri.parse(value));
        }
    }

    static int dp(Context context, int size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }

    private static void load(ImageView image, Uri uri) {
        ContentResolver resolver = image.getContext().getContentResolver();
        DECODER.execute(() -> {
            try {
                Bitmap thumbnail = readThumbnail(resolver, uri);
                image.post(() -> {
                    if (thumbnail != null) {
                        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        image.setImageBitmap(thumbnail);
                    }
                });
            } catch (IOException | RuntimeException error) {
                image.post(() -> image.setContentDescription(image.getContext().getString(R.string.photo_unavailable)));
            }
        });
    }

    private static Bitmap readThumbnail(ContentResolver resolver, Uri uri) throws IOException {
        if (Build.VERSION.SDK_INT >= 29) {
            Bitmap result = resolver.loadThumbnail(uri, new Size(THUMBNAIL_PIXELS, THUMBNAIL_PIXELS), null);
            // Shared scene capture uses a software Canvas, which cannot draw a hardware bitmap.
            return result.getConfig() == Bitmap.Config.HARDWARE
                    ? result.copy(Bitmap.Config.ARGB_8888, false) : result;
        }
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri),
                    (decoder, info, source) -> {
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        int largest = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                        if (largest > THUMBNAIL_PIXELS) {
                            decoder.setTargetSampleSize(Math.max(1, largest / THUMBNAIL_PIXELS));
                        }
                    });
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        int largest = Math.max(options.outWidth, options.outHeight);
        while (largest / options.inSampleSize > THUMBNAIL_PIXELS * 2) options.inSampleSize *= 2;
        try (InputStream input = resolver.openInputStream(uri)) {
            return BitmapFactory.decodeStream(input, null, options);
        }
    }
}
