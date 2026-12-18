package vn.edu.course.foody.ui;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.course.foody.data.ContributionPhotos;

/** Coalesce simultaneous hero, tile and list requests without retaining detached screens. */
final class RestaurantPhotos {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<Integer, List<WeakReference<ImageView>>> pending = new HashMap<>();
    private static final LruCache<Integer, Bitmap> CACHE = new LruCache<Integer, Bitmap>(20 * 1024 * 1024) {
        @Override protected int sizeOf(Integer key, Bitmap image) { return image.getAllocationByteCount(); }
    };

    @androidx.annotation.MainThread
    static void load(ImageView view, int resource) {
        boolean same = Integer.valueOf(resource).equals(view.getTag());
        if (same && view.getDrawable() != null) return;
        view.setTag(resource);
        Bitmap cached = CACHE.get(resource);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        if (!same) view.setImageDrawable(null);
        List<WeakReference<ImageView>> queue = pending.computeIfAbsent(resource, key -> new ArrayList<>());
        queue.add(new WeakReference<>(view));
        if (queue.size() > 1) return;
        Resources resources = view.getResources();
        ContributionPhotos.IO.execute(() -> {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(resources, resource, options);
            options.inSampleSize = 1;
            while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1400)
                options.inSampleSize *= 2;
            options.inJustDecodeBounds = false;
            Bitmap image = BitmapFactory.decodeResource(resources, resource, options);
            MAIN.post(() -> {
                pending.remove(resource);
                if (image == null) return;
                CACHE.put(resource, image);
                for (WeakReference<ImageView> ref : queue) {
                    ImageView target = ref.get();
                    if (target != null && Integer.valueOf(resource).equals(target.getTag()))
                        target.setImageBitmap(image);
                }
            });
        });
    }
}
