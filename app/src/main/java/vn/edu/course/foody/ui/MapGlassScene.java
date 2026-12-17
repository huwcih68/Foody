package vn.edu.course.foody.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.view.View;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.RuntimeRemoteException;

/**
 * Map tiles may live on a compositor surface. Only accept an SDK frame for the current idle
 * camera. When the camera moves, clear the frame synchronously so live tiles show through.
 */
final class MapGlassScene implements View.OnLayoutChangeListener {
    private final View root;
    private final Runnable request = this::snapshot;
    private final Paint filter = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect downsample = new Rect();
    private GoogleMap map;
    private Bitmap buffer, sample;
    private Canvas target;
    private boolean active, moving, ready, dirty = true;
    private long revision, pending = -1;

    MapGlassScene(View root) {
        this.root = root;
        GlassBackdrop.setExternalScene(root, null);
        root.addOnLayoutChangeListener(this);
    }

    void connect(GoogleMap source) {
        map = source;
        map.setOnCameraMoveStartedListener(reason -> {
            moving = true;
            invalidate();
        });
        map.setOnCameraIdleListener(() -> {
            moving = false;
            invalidate();
        });
    }

    void loaded() {
        ready = true;
        invalidate();
    }

    void resume() {
        active = true;
        schedule();
    }

    void pause() {
        active = false;
        pending = -1;
        invalidate();
        buffer = sample = null;
        target = null;
    }

    void close() {
        pause();
        root.removeOnLayoutChangeListener(this);
        if (map != null) {
            map.setOnCameraMoveStartedListener(null);
            map.setOnCameraIdleListener(null);
            map.setOnMapLoadedCallback(null);
            map = null;
        }
    }

    @Override public void onLayoutChange(View v, int l, int t, int r, int b, int oldL, int oldT, int oldR, int oldB) {
        if (r - l == oldR - oldL && b - t == oldB - oldT) return;
        buffer = null;
        invalidate();
    }

    void invalidate() {
        revision++;
        root.removeCallbacks(request);
        if (!dirty) GlassBackdrop.setExternalScene(root, null);
        dirty = true;
        schedule();
    }

    private void schedule() {
        if (active && ready && !moving && pending < 0 && dirty && map != null)
            root.postDelayed(request, 110);
    }

    private void snapshot() {
        if (!active || !ready || !dirty || pending >= 0 || moving || map == null || !root.isShown()) return;
        final int w = root.getWidth(), h = root.getHeight();
        if (w < 4 || h < 4 || (long) w * h > 6_000_000L) return;
        long ticket = revision;
        pending = ticket;
        try {
            map.snapshot(frame -> accept(frame, w, h, ticket), buffer);
        } catch (IllegalStateException | RuntimeRemoteException unavailable) {
            // The map provider can be torn down before its containing fragment leaves the screen.
            pending = -1;
            buffer = null;
        }
    }

    private void accept(Bitmap frame, int w, int h, long ticket) {
        if (ticket != pending) return;
        pending = -1;
        if (!active || ticket != revision) {
            schedule();
            return;
        }
        if (frame == null || frame.isRecycled() || frame.getWidth() != w || frame.getHeight() != h
                || Build.VERSION.SDK_INT >= 26 && frame.getConfig() == Bitmap.Config.HARDWARE) return;
        if (frame.isMutable()) buffer = frame;
        // Only this reduced copy is bound to the renderer. The SDK may overwrite buffer later.
        if (sample == null || sample.getWidth() != w / 4 || sample.getHeight() != h / 4) {
            sample = Bitmap.createBitmap(w / 4, h / 4, Bitmap.Config.ARGB_8888);
            target = new Canvas(sample);
            downsample.set(0, 0, w / 4, h / 4);
        }
        sample.eraseColor(Color.TRANSPARENT);
        target.drawBitmap(frame, null, downsample, filter);
        if (hasTiles(sample)) {
            dirty = false;
            GlassBackdrop.setExternalScene(root, sample);
        }
    }

    // A logo or a single marker on an otherwise black surface is not a usable backdrop.
    static boolean hasTiles(Bitmap bitmap) {
        int valid = 0;
        for (int row = 1; row <= 3; row++) for (int column = 1; column <= 3; column++) {
            int color = bitmap.getPixel(column * bitmap.getWidth() / 4, row * bitmap.getHeight() / 4);
            if (Color.alpha(color) > 200 && Color.red(color) + Color.green(color) + Color.blue(color) > 18)
                valid++;
        }
        return valid >= 7;
    }
}
