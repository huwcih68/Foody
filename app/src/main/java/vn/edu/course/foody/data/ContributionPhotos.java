package vn.edu.course.foody.data;

import android.content.Context;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.widget.ImageView;
import android.util.LruCache;
import androidx.core.content.FileProvider;
import java.io.*;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.*;

/** Copies provider grants into owned, bounded, oriented JPEGs. All decoding/import work is off main. */
public final class ContributionPhotos {
    public static final ExecutorService IO = Executors.newFixedThreadPool(2);
    private static final long MAX_BYTES = 25L * 1024 * 1024;
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(16 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getAllocationByteCount(); }
    };
    private ContributionPhotos() { }
    public static Uri createCamera(Context context) throws IOException {
        File dir = new File(context.getCacheDir(), "camera");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("Camera directory unavailable");
        return FileProvider.getUriForFile(context, context.getPackageName() + ".files", File.createTempFile("capture_", ".jpg", dir));
    }
    public static String importPhoto(Context c, String draftId, Uri source) throws IOException {
        if (!draftId.matches("[a-fA-F0-9-]{36}")) throw new IOException("Invalid draft id");
        String type = c.getContentResolver().getType(source);
        if (type != null && !type.startsWith("image/")) throw new IOException("Not an image");
        File temporary = File.createTempFile("import_", ".tmp", c.getCacheDir());
        Bitmap bitmap = null;
        File output = null;
        try {
            try (InputStream in = c.getContentResolver().openInputStream(source); OutputStream out = new FileOutputStream(temporary)) {
                if (in == null) throw new IOException("Unreadable photo");
                byte[] buffer = new byte[16384]; int count; long bytes = 0;
                while ((count = in.read(buffer)) != -1) { bytes += count; if (bytes > MAX_BYTES) throw new IOException("Image too large"); out.write(buffer, 0, count); }
                if (bytes == 0) throw new IOException("Empty image");
            }
            BitmapFactory.Options bounds = new BitmapFactory.Options(); bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(temporary.getPath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || (long) bounds.outWidth * bounds.outHeight > 80000000L) throw new IOException("Unsupported image");
            if (Build.VERSION.SDK_INT >= 28) {
                bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(temporary), (decoder, info, ignored) -> {
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    float scale = Math.min(1, 1600f / Math.max(info.getSize().getWidth(), info.getSize().getHeight()));
                    decoder.setTargetSize(Math.max(1, Math.round(info.getSize().getWidth() * scale)), Math.max(1, Math.round(info.getSize().getHeight() * scale)));
                });
            } else {
                BitmapFactory.Options options = new BitmapFactory.Options(); options.inSampleSize = 1;
                while (Math.max(bounds.outWidth, bounds.outHeight) / options.inSampleSize > 3200) options.inSampleSize *= 2;
                bitmap = BitmapFactory.decodeFile(temporary.getPath(), options);
                if (bitmap == null) throw new IOException("Decode failed");
                Matrix matrix = new Matrix();
                try {
                    int orientation = new ExifInterface(temporary.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                    if (orientation == 2 || orientation == 5 || orientation == 7) matrix.postScale(-1, 1);
                    if (orientation == 3 || orientation == 4) matrix.postRotate(180);
                    if (orientation == 5 || orientation == 6) matrix.postRotate(90);
                    if (orientation == 7 || orientation == 8) matrix.postRotate(270);
                    if (orientation == 4) matrix.postScale(-1, 1);
                } catch (IOException ignored) { }
                float scale = Math.min(1, 1600f / Math.max(bitmap.getWidth(), bitmap.getHeight())); matrix.postScale(scale, scale);
                Bitmap oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                if (oriented != bitmap) { bitmap.recycle(); bitmap = oriented; }
            }
            File directory = new File(c.getFilesDir(), "contributions/" + draftId);
            if (!directory.exists() && !directory.mkdirs()) throw new IOException("Photo directory unavailable");
            output = new File(directory, UUID.randomUUID() + ".jpg");
            try (OutputStream out = new FileOutputStream(output)) {
                if (bitmap == null || !bitmap.compress(Bitmap.CompressFormat.JPEG, 87, out)) throw new IOException("Photo optimisation failed");
            }
            return FileProvider.getUriForFile(c, c.getPackageName() + ".files", output).toString();
        } catch (IOException | RuntimeException failure) {
            if (output != null) output.delete();
            throw new IOException("Photo import failed", failure);
        } finally { temporary.delete(); if (bitmap != null) bitmap.recycle(); }
    }
    public static boolean isOwned(Context context, String draftId, String value) {
        try {
            Uri uri = Uri.parse(value);
            if (!(context.getPackageName() + ".files").equals(uri.getAuthority())) return false;
            String prefix = "/contributions/" + draftId + "/";
            if (uri.getPath() == null || !uri.getPath().startsWith(prefix)) return false;
            File directory = new File(context.getFilesDir(), "contributions/" + draftId).getCanonicalFile();
            File file = new File(directory, uri.getLastPathSegment()).getCanonicalFile();
            return directory.equals(file.getParentFile()) && file.isFile() && file.length() > 0;
        } catch (IOException | RuntimeException e) { return false; }
    }
    public static void deleteDraftPhoto(Context c, String draftId, String value) {
        if (isOwned(c, draftId, value)) new File(c.getFilesDir(), "contributions/" + draftId + "/" + Uri.parse(value).getLastPathSegment()).delete();
    }
    public static void deleteCamera(Context c, String value) {
        if (value == null) return;
        Uri uri = Uri.parse(value);
        if ((c.getPackageName() + ".files").equals(uri.getAuthority()) && uri.getPath() != null
                && uri.getPath().startsWith("/camera/") && uri.getLastPathSegment().startsWith("capture_"))
            new File(new File(c.getCacheDir(), "camera"), uri.getLastPathSegment()).delete();
    }
    public static void load(ImageView image, String uri, int maxPixels) {
        String key = uri + "@" + maxPixels; image.setTag(key);
        Bitmap cached = CACHE.get(key); if (cached != null) { image.setImageBitmap(cached); return; }
        image.setImageDrawable(null);
        Context context = image.getContext().getApplicationContext(); WeakReference<ImageView> reference = new WeakReference<>(image);
        IO.execute(() -> {
            try {
                BitmapFactory.Options options = new BitmapFactory.Options(); options.inJustDecodeBounds = true;
                try (InputStream in = context.getContentResolver().openInputStream(Uri.parse(uri))) { BitmapFactory.decodeStream(in, null, options); }
                options.inJustDecodeBounds = false; options.inSampleSize = 1;
                while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > maxPixels * 2) options.inSampleSize *= 2;
                Bitmap bitmap;
                try (InputStream in = context.getContentResolver().openInputStream(Uri.parse(uri))) { bitmap = BitmapFactory.decodeStream(in, null, options); }
                if (bitmap == null) return; CACHE.put(key, bitmap);
                ImageView target = reference.get();
                if (target != null) target.post(() -> { ImageView current = reference.get(); if (current != null && key.equals(current.getTag())) current.setImageBitmap(bitmap); });
            } catch (IOException | RuntimeException ignored) { /* Placeholder remains if an attachment has been removed. */ }
        });
    }
}
