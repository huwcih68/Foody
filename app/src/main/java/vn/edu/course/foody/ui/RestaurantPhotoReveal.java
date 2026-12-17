package vn.edu.course.foody.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import vn.edu.course.foody.R;

/** One transient, activity-owned overlay: thumbnail geometry survives fragment replacement. */
final class RestaurantPhotoReveal extends View {
    private static final String TAG = "foody.photo.reveal";
    private final ViewGroup host;
    private final long restaurantId;
    private Bitmap background;
    private final Drawable image;
    private final RectF from = new RectF(), to = new RectF(), frame = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path clip = new Path();
    private final RectF snapshotBounds = new RectF();
    private final android.graphics.Rect previousBounds = new android.graphics.Rect();
    private final PathInterpolator photoCurve = new PathInterpolator(.2f, 0, .2f, 1);
    private final PathInterpolator contentCurve = new PathInterpolator(.2f, 0, 0, 1);
    private final Runnable timeout = this::finish;
    private ValueAnimator animator;
    private View photo, info, toolbar, action;
    private float progress;
    private boolean started, finished;

    static void prepare(ImageView source, long id) {
        if (!FoodyMotion.enabled(source.getContext()) || source.getDrawable() == null
                || !source.isShown() || source.getWidth() == 0) return;
        ViewGroup host = source.getRootView().findViewById(R.id.activityRoot);
        if (host == null || host.getWidth() == 0 || host.getHeight() == 0) return;
        RestaurantPhotoReveal previous = host.findViewWithTag(TAG);
        if (previous != null) previous.finish();
        FoodyMotion.settlePhotoPress(source);
        RestaurantPhotoReveal overlay = new RestaurantPhotoReveal(host, source, id);
        android.widget.FrameLayout.LayoutParams layout = new android.widget.FrameLayout.LayoutParams(host.getWidth(), host.getHeight());
        layout.leftMargin = -host.getPaddingLeft();
        layout.topMargin = -host.getPaddingTop();
        host.addView(overlay, layout);
        overlay.setElevation(100 * source.getResources().getDisplayMetrics().density);
        overlay.postDelayed(overlay.timeout, 1500);
    }

    static RestaurantPhotoReveal find(View root, long id) {
        RestaurantPhotoReveal overlay = root.getRootView().findViewWithTag(TAG);
        return overlay != null && overlay.restaurantId == id ? overlay : null;
    }

    private RestaurantPhotoReveal(ViewGroup host, ImageView source, long id) {
        super(source.getContext());
        this.host = host;
        restaurantId = id;
        setTag(TAG);
        setClickable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        Drawable original = source.getDrawable();
        image = original.getConstantState() == null ? original : original.getConstantState().newDrawable().mutate();
        int[] origin = new int[2], location = new int[2];
        host.getLocationInWindow(origin);
        source.getLocationInWindow(location);
        from.set(location[0] - origin[0], location[1] - origin[1],
                location[0] - origin[0] + source.getWidth(), location[1] - origin[1] + source.getHeight());
        frame.set(from);
        // Keep only a half-resolution snapshot for the short handoff, never a static cache.
        background = Bitmap.createBitmap(Math.max(1, host.getWidth() / 2),
                Math.max(1, host.getHeight() / 2), Bitmap.Config.ARGB_8888);
        Canvas snapshot = new Canvas(background);
        snapshot.scale(background.getWidth() / (float) host.getWidth(), background.getHeight() / (float) host.getHeight());
        host.draw(snapshot);
    }

    void start(ImageView target, View info, View toolbar, View action) {
        if (started || finished || target.getWidth() == 0 || !FoodyMotion.enabled(getContext())) {
            if (!started) finish();
            return;
        }
        started = true;
        removeCallbacks(timeout);
        photo = target; this.info = info; this.toolbar = toolbar; this.action = action;
        if (target.getDrawable() == null) {
            target.setImageDrawable(image.getConstantState() == null ? image
                    : image.getConstantState().newDrawable().mutate());
        }
        int[] origin = new int[2], location = new int[2];
        host.getLocationInWindow(origin); target.getLocationInWindow(location);
        to.set(location[0] - origin[0], location[1] - origin[1],
                location[0] - origin[0] + target.getWidth(), location[1] - origin[1] + target.getHeight());
        // Use View alpha; ImageView.setAlpha(int) would leave the drawable transparent
        // after finish() restores the view's float alpha.
        target.setAlpha(0f);
        info.setTranslationY(Math.max(0, host.getHeight() - to.bottom));
        info.setAlpha(0); toolbar.setAlpha(0); action.setTranslationY(action.getHeight());
        animator = ValueAnimator.ofFloat(0, 1);
        animator.setDuration(360);
        animator.addUpdateListener(a -> {
            float time = a.getAnimatedFraction();
            progress = photoCurve.getInterpolation(Math.min(1, time / .72f));
            float slide = contentCurve.getInterpolation(Math.max(0, (time - .28f) / .72f));
            info.setTranslationY((1 - slide) * Math.max(0, host.getHeight() - to.bottom));
            info.setAlpha(slide);
            action.setTranslationY((1 - slide) * action.getHeight());
            toolbar.setAlpha(slide);
            invalidate();
        });
        animator.setInterpolator(new android.view.animation.LinearInterpolator());
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) { finish(); }
        });
        animator.start();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (background != null) {
            paint.setAlpha(Math.round(255 * (1 - progress)));
            snapshotBounds.set(0, 0, getWidth(), getHeight());
            canvas.drawBitmap(background, null, snapshotBounds, paint);
        }
        if (!started) return;
        frame.set(mix(from.left, to.left), mix(from.top, to.top),
                mix(from.right, to.right), mix(from.bottom, to.bottom));
        float radius = 24 * getResources().getDisplayMetrics().density;
        clip.rewind(); clip.addRoundRect(frame, radius, radius, Path.Direction.CW);
        canvas.save(); canvas.clipPath(clip);
        float w = Math.max(1, image.getIntrinsicWidth()), h = Math.max(1, image.getIntrinsicHeight());
        float scale = Math.max(frame.width() / w, frame.height() / h);
        canvas.translate(frame.centerX() - w * scale / 2, frame.centerY() - h * scale / 2);
        canvas.scale(scale, scale);
        previousBounds.set(image.getBounds());
        image.setBounds(0, 0, (int) w, (int) h); image.draw(canvas); image.setBounds(previousBounds);
        canvas.restore();
    }

    private float mix(float a, float b) { return a + (b - a) * progress; }

    void finish() {
        if (finished) return;
        finished = true;
        removeCallbacks(timeout);
        if (animator != null && animator.isRunning()) animator.cancel();
        if (photo != null) photo.setAlpha(1);
        for (View view : new View[]{info, toolbar, action}) {
            if (view != null) { view.setTranslationY(0); view.setAlpha(1); }
        }
        host.removeView(this);
        background = null;
    }

    @Override protected void onDetachedFromWindow() { finish(); super.onDetachedFromWindow(); }
}
