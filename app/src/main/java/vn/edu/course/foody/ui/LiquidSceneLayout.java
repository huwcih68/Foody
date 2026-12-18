package vn.edu.course.foody.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.graphics.Rect;
import android.os.Build;
import android.view.ViewParent;
import android.view.View;
import android.widget.FrameLayout;
import vn.edu.course.foody.R;

/** Tracks actual changes beneath the controls. Moving a lens does not dirty the scene. */
public final class LiquidSceneLayout extends FrameLayout {
    private long revision;
    private View movingPhoto;

    void holdBackdrop(View photo) { movingPhoto = photo; }

    boolean hasMovingPhoto() { return movingPhoto != null && movingPhoto.getParent() == this; }

    @Override public void onViewRemoved(View child) {
        super.onViewRemoved(child);
        if (movingPhoto == child) {
            movingPhoto = null;
            revision++;
            invalidate();
        }
    }

    public LiquidSceneLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override @androidx.annotation.RequiresApi(26)
    public void onDescendantInvalidated(View child, View target) {
        if (child.getId() == R.id.main && !GlassBackdrop.capturing && !GlassBackdrop.refreshing
                && !insideGlass(target)) revision++;
        super.onDescendantInvalidated(child, target);
    }

    private boolean insideGlass(View v) {
        while (v != this) {
            if (v.getTag(R.id.glass_surface) != null) return true;
            if (!(v.getParent() instanceof View)) break;
            v = (View) v.getParent();
        }
        return false;
    }

    @SuppressWarnings("deprecation")
    @Override public ViewParent invalidateChildInParent(int[] location, Rect dirty) {
        // Before Oreo there is no onDescendantInvalidated. An async photo may change
        // pixels without ever requesting a new layout.
        if (Build.VERSION.SDK_INT < 26 && !GlassBackdrop.capturing && !GlassBackdrop.refreshing) revision++;
        return super.invalidateChildInParent(location, dirty);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        revision++;
    }

    long revision() { return revision; }
}
