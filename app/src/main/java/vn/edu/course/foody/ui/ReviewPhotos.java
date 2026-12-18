package vn.edu.course.foody.ui;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.util.LruCache;
import android.util.Size;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.chip.ChipGroup;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.ContributionPhotos;

final class ReviewPhotos {
    private static final int THUMBNAIL_PIXELS = 320;
    private static final LruCache<String, Bitmap> THUMBNAILS = new LruCache<String, Bitmap>(4 * 1024 * 1024) {
        @Override protected int sizeOf(String uri, Bitmap bitmap) { return bitmap.getAllocationByteCount(); }
    };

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
            FoodyMotion.press(image);
            image.setOnClickListener(v -> {
                Fragment host = FragmentManager.findFragment(v);
                PhotoPreviewDialog.open(host.getChildFragmentManager(), value);
            });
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
            load(image, Uri.parse(value), THUMBNAIL_PIXELS, null);
        }
    }

    static int dp(Context context, int size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }

    static void load(ImageView image, Uri uri, int bound, Consumer<Boolean> onComplete) {
        boolean thumbnail = onComplete == null;
        Bitmap cached = thumbnail ? THUMBNAILS.get(uri.toString()) : null;
        if (cached != null) {
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImageBitmap(cached);
            return;
        }
        ContentResolver resolver = image.getContext().getApplicationContext().getContentResolver();
        WeakReference<ImageView> target = new WeakReference<>(image);
        ContributionPhotos.IO.execute(() -> {
            Bitmap decoded = null;
            try {
                decoded = readImage(resolver, uri, bound, thumbnail);
            } catch (IOException | RuntimeException error) {
                // The source may have been removed or access revoked since the review was saved.
            }
            Bitmap bitmap = decoded;
            if (thumbnail && bitmap != null) THUMBNAILS.put(uri.toString(), bitmap);
            ImageView pending = target.get();
            if (pending == null) return;
            pending.post(() -> {
                ImageView current = target.get();
                if (current == null) return;
                if (bitmap == null) current.setContentDescription(current.getContext().getString(R.string.photo_unavailable));
                else {
                    if (thumbnail) current.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    current.setImageBitmap(bitmap);
                }
                if (onComplete != null) onComplete.accept(bitmap != null);
            });
        });
    }

    private static Bitmap readImage(ContentResolver resolver, Uri uri, int bound, boolean thumbnail) throws IOException {
        if (thumbnail && Build.VERSION.SDK_INT >= 29) {
            try {
                Bitmap result = resolver.loadThumbnail(uri, new Size(bound, bound), null);
                // Shared scene capture uses a software Canvas, which cannot draw a hardware bitmap.
                return result.getConfig() == Bitmap.Config.HARDWARE
                        ? result.copy(Bitmap.Config.ARGB_8888, false) : result;
            } catch (IOException | UnsupportedOperationException unavailable) {
                // Some document providers expose the original stream only.
            }
        }
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri),
                    (decoder, info, source) -> {
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        int largest = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                        if (largest > bound) {
                            decoder.setTargetSize(Math.max(1, Math.round(info.getSize().getWidth() * (float) bound / largest)),
                                    Math.max(1, Math.round(info.getSize().getHeight() * (float) bound / largest)));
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
        while (largest / options.inSampleSize > bound * 1.5f) options.inSampleSize *= 2;
        try (InputStream input = resolver.openInputStream(uri)) {
            return BitmapFactory.decodeStream(input, null, options);
        }
    }
}
