package vn.edu.course.foody.ui;

import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import vn.edu.course.foody.R;

/** Bounded, downsampled capture of the sibling content, never of the glass itself. */
final class GlassBackdrop implements ViewTreeObserver.OnPreDrawListener {
    private final View glass;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private final int[] sourcePosition = new int[2], glassPosition = new int[2];
    private Bitmap bitmap;
    private Canvas capture;
    private long lastCapture;
    GlassBackdrop(View glass) { this.glass = glass; }
    void attach() { glass.getViewTreeObserver().addOnPreDrawListener(this); }
    void detach() { if (glass.getViewTreeObserver().isAlive()) glass.getViewTreeObserver().removeOnPreDrawListener(this); bitmap = null; capture = null; }
    public boolean onPreDraw() {
        long now = android.os.SystemClock.uptimeMillis();
        if (Build.VERSION.SDK_INT < 31 || !glass.isShown() || now - lastCapture < 100 || glass.getWidth() == 0) return true;
        View source = glass.getRootView().findViewById(R.id.main);
        if (source == null || source == glass) return true;
        lastCapture = now;
        int w = Math.max(1, glass.getWidth() / 16), h = Math.max(1, glass.getHeight() / 16);
        if (bitmap == null || bitmap.getWidth() != w || bitmap.getHeight() != h) {
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); capture = new Canvas(bitmap);
        }
        source.getLocationInWindow(sourcePosition); glass.getLocationInWindow(glassPosition);
        bitmap.eraseColor(Color.TRANSPARENT);
        capture.save(); capture.scale(w / (float) glass.getWidth(), h / (float) glass.getHeight());
        capture.translate(sourcePosition[0] - glassPosition[0], sourcePosition[1] - glassPosition[1]);
        source.draw(capture); capture.restore();
        glass.invalidate(); return true;
    }
    void draw(Canvas canvas) {
        if (bitmap == null) return;
        destination.set(0, 0, glass.getWidth(), glass.getHeight());
        canvas.drawBitmap(bitmap, null, destination, paint);
    }
}
