package vn.edu.course.foody.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.activity.BackEventCompat;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.core.view.OneShotPreDrawListener;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import vn.edu.course.foody.R;

/** One seekable image layer per detail view. Progress 0 = original card, 1 = detail. */
final class RestaurantPhotoReveal extends OnBackPressedCallback {
    static final String SOURCE = "photo.source";
    private static final String SECTION = "photo.section", SLOT = "photo.slot", KEY = "photo.key";
    private final Fragment owner;
    private final NavController nav;
    private final LiquidSceneLayout host;
    private final View detail, toolbar, action, bottom;
    private final ImageView header;
    private final Bundle args;
    private final Runnable timeout = this::settle;
    private View previous;
    private ImageView card;
    private PhotoLayer layer;
    private ValueAnimator animator;
    private float progress = 1;
    private boolean waiting, returning, committed, active, rootSource;

    static void open(Fragment from, ImageView photo, long restaurantId, int route) {
        if (!from.isResumed() || from.isStateSaved()) return;
        NavController nav = NavHostFragment.findNavController(from);
        NavBackStackEntry current = nav.getCurrentBackStackEntry();
        if (current == null || !current.getId().equals(from.getTag())) return;
        FoodyMotion.settlePhotoPress(photo);
        int section = photo.getId();
        for (View v = photo; v.getParent() instanceof View; v = (View) v.getParent()) {
            int id = v.getId();
            if (id == R.id.homeDishes || id == R.id.homeDrinks || id == R.id.homeSaved
                    || id == R.id.restaurantList || id == R.id.searchSuggestions) {
                section = id;
                break;
            }
        }
        Bundle args = new Bundle();
        args.putLong("restaurantId", restaurantId);
        args.putString(SOURCE, current.getId());
        args.putInt(SECTION, section);
        args.putInt(SLOT, photo.getId());
        // The nonce distinguishes two instances even if a future section repeats a venue.
        String key = current.getId() + "/" + section + "/" + restaurantId + "/" + java.util.UUID.randomUUID();
        args.putString(KEY, key);
        photo.setTransitionName(key);
        nav.navigate(route, args);
    }

    RestaurantPhotoReveal(Fragment owner, View detail, boolean initial) {
        super(false);
        this.owner = owner;
        this.detail = detail;
        nav = NavHostFragment.findNavController(owner);
        args = owner.requireArguments();
        header = detail.findViewById(R.id.detailPhoto);
        toolbar = detail.findViewById(R.id.detailToolbar);
        action = detail.findViewById(R.id.detailAction);
        host = owner.requireActivity().findViewById(R.id.activityRoot);
        bottom = host.findViewById(R.id.bottomNav);
        owner.requireActivity().getOnBackPressedDispatcher().addCallback(owner.getViewLifecycleOwner(), this);
        detail.findViewById(R.id.back).setOnClickListener(v -> handleOnBackPressed());
        if (!args.containsKey(SOURCE)) return;
        header.setTransitionName(args.getString(KEY));
        if (initial && FoodyMotion.enabled(detail.getContext()) && resolveSource()) {
            waiting = true;
            detail.setAlpha(0);
            detail.postDelayed(timeout, 850);
            OneShotPreDrawListener.add(detail, () -> {
                if (waiting) showPrevious();
            });
        }
    }

    void ready(boolean found) {
        if (!waiting) return;
        if (!found) { settle(); return; }
        OneShotPreDrawListener.add(detail, () -> {
            if (!waiting || returning) return;
            waiting = false;
            detail.removeCallbacks(timeout);
            begin(0);
            animateTo(1);
        });
    }

    private boolean resolveSource() {
        String source = args.getString(SOURCE);
        if (source == null) return false;
        Fragment fragment = owner.getParentFragmentManager().findFragmentByTag(source);
        if (fragment == null || fragment.getView() == null) return false;
        previous = fragment.getView();
        rootSource = fragment instanceof HomeFragment || fragment instanceof BrowseFragment;
        return true;
    }

    private void showPrevious() {
        previous.setVisibility(View.VISIBLE);
        previous.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        if (rootSource) bottom.setVisibility(View.VISIBLE);
    }

    // Only remap inside this entry and section. Reject ambiguous or recycled cells.
    private ImageView locate(View section) {
        if (section == null) return null;
        if (section instanceof ImageView && section.getId() == args.getInt(SLOT)
                && Long.valueOf(args.getLong("restaurantId")).equals(section.getTag(R.id.restaurantPhotoId))) {
            return (ImageView) section;
        }
        if (!(section instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) section;
        ImageView match = null;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (group instanceof androidx.recyclerview.widget.RecyclerView) {
                androidx.recyclerview.widget.RecyclerView list = (androidx.recyclerview.widget.RecyclerView) group;
                if (list.getChildAdapterPosition(child) == androidx.recyclerview.widget.RecyclerView.NO_POSITION)
                    continue;
            }
            ImageView candidate = locate(child);
            if (candidate == null) continue;
            if (args.getString(KEY, "").equals(candidate.getTransitionName())) return candidate;
            if (match != null) return null;
            match = candidate;
        }
        return match;
    }

    private void begin(float start) {
        if (active) return;
        active = true;
        if (resolveSource()) {
            showPrevious();
            card = locate(previous.findViewById(args.getInt(SECTION)));
        }
        layer = new PhotoLayer(host, card, header, toolbar);
        if (layer.image != null) {
            card.setAlpha(0f);
            header.setAlpha(0f);
        }
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1);
        params.setMargins(-host.getPaddingLeft(), -host.getPaddingTop(),
                -host.getPaddingRight(), -host.getPaddingBottom());
        host.addView(layer, params);
        host.holdBackdrop(layer);
        apply(start);
    }

    private void apply(float value) {
        progress = Math.max(0f, Math.min(1f, value));
        detail.setAlpha(progress);
        if (rootSource) bottom.setAlpha(1 - progress);
        float buttons = Math.max(0, (progress - .62f) / .38f);
        toolbar.setAlpha(layer != null && layer.image != null ? 0 : buttons);
        toolbar.setScaleX(.96f + .04f * buttons);
        toolbar.setScaleY(toolbar.getScaleX());
        action.setTranslationY((1 - progress) * action.getHeight() * .35f);
        if (layer != null) {
            layer.fraction = progress;
            layer.invalidate();
        }
    }

    private void stopAnimator() {
        if (animator == null) return;
        animator.removeAllListeners();
        animator.cancel();
        animator = null;
    }

    private void animateTo(float end) {
        stopAnimator();
        long duration = end == 0 ? FoodyMotion.PHOTO_RETURN : FoodyMotion.PHOTO_OPEN;
        if (layer == null || layer.image == null) duration = FoodyMotion.MICRO;
        animator = ValueAnimator.ofFloat(progress, end);
        animator.setDuration(Math.max(1L, Math.round(duration * Math.abs(progress - end))));
        animator.setInterpolator(new PathInterpolator(.22f, .04f, .18f, 1f));
        animator.addUpdateListener(a -> apply((float) a.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                animator = null;
                if (end == 0) pop(); else settle();
            }
        });
        animator.start();
    }

    boolean current() {
        NavBackStackEntry top = nav.getCurrentBackStackEntry();
        return owner.isResumed() && !owner.isStateSaved() && !committed
                && top != null && top.getId().equals(owner.getTag());
    }

    private boolean startReturn() {
        if (!current() || !FoodyMotion.enabled(detail.getContext()) || !resolveSource()) return false;
        stopAnimator();
        returning = true;
        detail.removeCallbacks(timeout);
        if (waiting) { waiting = false; progress = 0; }
        begin(progress);
        return true;
    }

    @Override public void handleOnBackStarted(@NonNull BackEventCompat event) {
        if (startReturn()) gestureOrigin = progress;
    }
    private float gestureOrigin = 1;

    @Override public void handleOnBackProgressed(@NonNull BackEventCompat event) {
        if (returning && !committed && animator == null) apply(gestureOrigin * (1 - event.getProgress()));
    }

    @Override public void handleOnBackCancelled() {
        if (returning && !committed) {
            returning = false;
            animateTo(1);
        }
    }

    @Override public void handleOnBackPressed() {
        if (!current() || (returning && animator != null)) return;
        if (startReturn() && progress > 0) animateTo(0);
        else pop();
    }

    private void pop() {
        if (!current()) { settle(); return; }
        committed = true;
        if (card != null) card.setAlpha(1f);
        if (previous != null) previous.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if (!nav.popBackStack()) { committed = false; settle(); }
        else removeLayer();
    }

    private void removeLayer() {
        if (layer != null) host.removeView(layer);
        layer = null;
        toolbar.setAlpha(1f);
        active = false;
        if (card != null) card.setAlpha(1f);
        card = null;
        header.setAlpha(1f);
    }

    void settle() {
        detail.removeCallbacks(timeout);
        stopAnimator();
        waiting = returning = false;
        if (!committed && (active || detail.getAlpha() != 1f)) {
            apply(1);
            if (rootSource) {
                bottom.setVisibility(View.GONE);
                bottom.setAlpha(1f);
            }
            if (previous != null) {
                previous.setVisibility(View.INVISIBLE);
                previous.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            }
        }
        removeLayer();
    }

    private static final class PhotoLayer extends View {
        private final RectF from = new RectF(), to = new RectF(), frame = new RectF();
        private final RectF visibleFrom = new RectF(), visibleTo = new RectF();
        private final Path path = new Path();
        private final float[] radii = new float[8];
        private final float startRadius, endRadius;
        private final boolean squareBottom, offscreen;
        private Drawable image;
        private float fraction;

        private final View controls;
        private final float controlsX, controlsY;

        PhotoLayer(ViewGroup host, ImageView card, ImageView header, View controls) {
            super(host.getContext());
            this.controls = controls;
            controlsX = host.getPaddingLeft() + controls.getLeft();
            controlsY = host.getPaddingTop() + controls.getTop();
            setClickable(true);
            setElevation(100 * getResources().getDisplayMetrics().density);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            int id = card == null ? 0 : card.getId();
            float density = getResources().getDisplayMetrics().density;
            squareBottom = id == R.id.rowPhoto;
            startRadius = density * (squareBottom ? 24 : id == R.id.homeFeaturePhoto ? 28
                    : id == R.id.mapPlacePhoto ? 12 : 10);
            endRadius = 22 * density;
            offscreen = !measure(host, header, to, visibleTo);
            if (card == null || card.getDrawable() == null || !measure(host, card, from, visibleFrom)
                    || header.getWidth() == 0) return;
            if (squareBottom) {
                visibleFrom.bottom = Math.min(visibleFrom.bottom, from.bottom - 18 * density);
                if (visibleFrom.isEmpty()) return;
            }
            if (offscreen) {
                // When scrolled past the cover, emerge from under the toolbar without scrolling.
                to.set(0, host.getPaddingTop(), host.getWidth(), host.getPaddingTop() + 84 * density);
                visibleTo.set(to);
            }
            Drawable original = header.getDrawable() != null ? header.getDrawable() : card.getDrawable();
            if (original.getConstantState() == null) return;
            image = original.getConstantState().newDrawable(getResources()).mutate();
            if (header.getDrawable() == null)
                header.setImageDrawable(original.getConstantState().newDrawable(getResources()).mutate());
            image.setBounds(0, 0, Math.max(1, image.getIntrinsicWidth()), Math.max(1, image.getIntrinsicHeight()));
        }

        private boolean measure(View host, ImageView v, RectF bounds, RectF visible) {
            Rect clip = new Rect();
            if (!v.isShown() || !v.getLocalVisibleRect(clip)) return false;
            int[] a = new int[2], b = new int[2];
            host.getLocationInWindow(a);
            v.getLocationInWindow(b);
            bounds.set(b[0] - a[0], b[1] - a[1], b[0] - a[0] + v.getWidth(), b[1] - a[1] + v.getHeight());
            visible.set(clip);
            visible.offset(bounds.left, bounds.top);
            return !visible.isEmpty();
        }

        @Override protected void onDraw(Canvas c) {
            if (image == null) return;
            frame.set(mix(from.left, to.left), mix(from.top, to.top),
                    mix(from.right, to.right), mix(from.bottom, to.bottom));
            float r = mix(startRadius, endRadius);
            for (int i = 0; i < 8; i++) radii[i] = squareBottom && i >= 4 ? endRadius * fraction : r;
            path.rewind();
            path.addRoundRect(frame, radii, Path.Direction.CW);
            c.save();
            c.clipPath(path);
            c.clipRect(mix(visibleFrom.left, visibleTo.left), mix(visibleFrom.top, visibleTo.top),
                    mix(visibleFrom.right, visibleTo.right), mix(visibleFrom.bottom, visibleTo.bottom));
            float w = image.getBounds().width(), h = image.getBounds().height();
            float scale = Math.max(frame.width() / w, frame.height() / h);
            c.translate(frame.centerX() - w * scale / 2, frame.centerY() - h * scale / 2);
            c.scale(scale, scale);
            if (offscreen) image.setAlpha(Math.round(255 * Math.min(1, (1 - fraction) * 4)));
            image.draw(c);
            c.restore();
            // Controls must sit above the travelling cover, including during a cancelled swipe.
            float reveal = Math.min(1, Math.max(0, (fraction - .62f) / .38f));
            if (reveal > 0) {
                c.save();
                c.translate(controlsX, controlsY);
                c.scale(controls.getScaleX(), controls.getScaleY(), controls.getPivotX(), controls.getPivotY());
                c.saveLayerAlpha(0, 0, controls.getWidth(), controls.getHeight(), Math.round(255 * reveal));
                controls.draw(c);
                c.restore();
                c.restore();
            }
        }

        private float mix(float a, float b) { return a + (b - a) * fraction; }
    }
}
