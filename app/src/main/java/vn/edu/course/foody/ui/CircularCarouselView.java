package vn.edu.course.foody.ui;

import android.content.Context;
import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.OverScroller;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.ContributionPhotos;

/**
 * A genuine cylindrical carousel: each image is tessellated and projected in 3D.
 * No horizontal list, duplicated items, per-frame bitmaps, or software view layer.
 * setItems/selectItem must be called on the UI thread. Selection is committed only
 * after a user-initiated spring settles; autoplay NEVER changes the selected item.
 */
public final class CircularCarouselView extends ViewGroup {
    public static final class Item {
        @DrawableRes public final int image;
        public final CharSequence title;

        public Item(@DrawableRes int image, @NonNull CharSequence title) {
            this.image = image;
            this.title = title;
        }
    }

    public interface OnItemSelectedListener {
        void onItemSelected(int index);
    }

    private static final float TWO_PI = (float) (Math.PI * 2);
    private static final FloatPropertyCompat<CircularCarouselView> POSITION =
            new FloatPropertyCompat<CircularCarouselView>("carouselPosition") {
                @Override public float getValue(CircularCarouselView view) { return view.position; }
                @Override public void setValue(CircularCarouselView view, float value) { view.moveTo(value); }
            };

    private final List<Item> items = new ArrayList<>();
    private final Paint meshPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect visibleRect = new Rect();
    private final OverScroller scroller;
    private final SpringAnimation spring;
    private final GestureDetector gestures;
    private final AccessibilityManager accessibility;
    private final int touchSlop;
    private final int minVelocity;
    private final int maxVelocity;
    private final float cardWidth;
    private final float cardHeight;
    private final float configuredRadius;
    private final float gap;
    private final float cornerRadius;
    private final boolean cutoutItems;
    private final GlassCategoryChip labels;
    private float categoryStep, sideSlots;
    private final float perspective;
    private final float curvature;
    private final float tilt;
    private final float autoSpeed;
    private final float inertia;
    private final long resumeDelay;
    private final int accentColor;
    private int[] drawOrder = new int[0];
    private float position;
    private float radius;
    private float fit = 1;
    private float dragDistance = 1;
    private int selectedIndex = -1;
    private int pendingIndex = -1;
    private float downX, downY, lastX;
    private int pointerId = -1;
    private VelocityTracker velocityTracker;
    private boolean horizontalDrag;
    private boolean verticalDrag;
    private boolean touching;
    private boolean hostActive = true;
    private boolean viewportVisible;
    private boolean windowFocused;
    private boolean autoRotate;
    private boolean framePosted;
    private boolean observersRegistered;
    private long resumeAt;
    private long lastFrame;
    private float autoVelocity;
    private OnItemSelectedListener selectionListener;

    private final Runnable resumeAuto = this::wake;
    private final ViewTreeObserver.OnScrollChangedListener scrollListener = this::updateViewport;
    private final AccessibilityManager.TouchExplorationStateChangeListener explorationListener = enabled -> {
        if (enabled) stopMotion();
        wake();
    };
    private final ContentObserver motionObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange) {
            if (!motionEnabled()) {
                boolean userMotion = pendingIndex >= 0 || !scroller.isFinished() || horizontalDrag;
                float target = pendingIndex >= 0 ? position + shortestDistance(pendingIndex - position)
                        : Math.round(position);
                stopMotion();
                moveTo(target);
                if (userMotion) commitSelection(indexOf(Math.round(target)));
            }
            wake();
        }
    };
    private final Runnable frame = new Runnable() {
        @Override public void run() {
            framePosted = false;
            if (!shouldAnimate()) { lastFrame = 0; return; }
            long now = SystemClock.uptimeMillis();
            float dt = lastFrame == 0 ? 0 : Math.min(.064f, (now - lastFrame) / 1000f);
            lastFrame = now;
            if (!scroller.isFinished()) {
                scroller.computeScrollOffset();
                moveTo(scroller.getCurrX() / dragDistance);
                int remaining = scroller.getFinalX() - scroller.getCurrX();
                if (scroller.isFinished() || Math.abs(remaining) < dragDistance * .35f) {
                    // Hand off before a fling stalls. The spring receives velocity in cards/second.
                    float speed = Math.signum(remaining) * scroller.getCurrVelocity() / dragDistance;
                    settle(Math.round(scroller.getFinalX() / dragDistance), true, speed);
                } else postFrame();
            } else if (canAutoRotate() && now >= resumeAt && !spring.isRunning()) {
                float targetVelocity = autoSpeed * items.size() / 360f;
                autoVelocity += (targetVelocity - autoVelocity) * Math.min(1, dt * 3);
                moveTo(position + autoVelocity * dt);
                // Bound coordinates to preserve float precision indefinitely.
                if (Math.abs(position) > items.size() * 2f) moveTo(wrapPosition(position));
                // Slow idle drift moves less than a pixel per refresh. Leave a vsync free for
                // input and glass capture. Drag, fling and spring still use every display frame.
                if (!framePosted) {
                    framePosted = true;
                    postOnAnimationDelayed(frame, 32L);
                }
            } else {
                lastFrame = 0;
            }
        }
    };

    public CircularCarouselView(Context context) { this(context, null); }
    public CircularCarouselView(Context context, @Nullable AttributeSet attrs) { this(context, attrs, 0); }
    public CircularCarouselView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.CircularCarouselView, defStyleAttr, 0);
        cardWidth = Math.max(dp(64), a.getDimension(R.styleable.CircularCarouselView_carouselCardWidth, dp(144)));
        cardHeight = Math.max(dp(64), a.getDimension(R.styleable.CircularCarouselView_carouselCardHeight, dp(138)));
        configuredRadius = Math.max(0, a.getDimension(R.styleable.CircularCarouselView_carouselRadius, 0));
        gap = Math.max(0, a.getDimension(R.styleable.CircularCarouselView_carouselGap, dp(12)));
        cornerRadius = Math.max(0, a.getDimension(R.styleable.CircularCarouselView_carouselCornerRadius, dp(18)));
        cutoutItems = a.getBoolean(R.styleable.CircularCarouselView_carouselCutoutItems, false);
        labels = cutoutItems ? new GlassCategoryChip(this) : null;
        perspective = Math.max(dp(200), a.getDimension(R.styleable.CircularCarouselView_carouselPerspective, dp(850)));
        curvature = clamp(a.getFloat(R.styleable.CircularCarouselView_carouselCurvature, 1), 0, 1);
        tilt = (float) Math.toRadians(clamp(a.getFloat(R.styleable.CircularCarouselView_carouselTilt, -8), -25, 25));
        autoSpeed = clamp(a.getFloat(R.styleable.CircularCarouselView_carouselAutoSpeed, 5), -30, 30);
        inertia = clamp(a.getFloat(R.styleable.CircularCarouselView_carouselInertia, .8f), .1f, 2);
        autoRotate = a.getBoolean(R.styleable.CircularCarouselView_carouselAutoRotate, true);
        resumeDelay = Math.max(1000, a.getInt(R.styleable.CircularCarouselView_carouselResumeDelay, 6000));
        float stiffness = clamp(a.getFloat(R.styleable.CircularCarouselView_carouselSpringStiffness, 160), 50, 800);
        float damping = clamp(a.getFloat(R.styleable.CircularCarouselView_carouselSpringDamping, .85f), .5f, 1.5f);
        a.recycle();
        accentColor = context.getColor(R.color.foody_accent);
        ViewConfiguration config = ViewConfiguration.get(context);
        touchSlop = config.getScaledTouchSlop();
        minVelocity = config.getScaledMinimumFlingVelocity();
        maxVelocity = Math.min(config.getScaledMaximumFlingVelocity(), Math.round(dp(2200)));
        scroller = new OverScroller(context);
        scroller.setFriction(.022f / inertia);
        spring = new SpringAnimation(this, POSITION).setMinimumVisibleChange(.0006f);
        spring.setSpring(new SpringForce().setStiffness(stiffness).setDampingRatio(damping));
        spring.addEndListener((animation, canceled, value, velocity) -> {
            if (!canceled && pendingIndex >= 0) {
                int index = pendingIndex;
                pendingIndex = -1;
                commitSelection(index);
            }
            if (!canceled) wake();
        });
        accessibility = (AccessibilityManager) context.getSystemService(Context.ACCESSIBILITY_SERVICE);
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(@NonNull MotionEvent e) { return true; }
            @Override public boolean onSingleTapUp(@NonNull MotionEvent e) {
                if (horizontalDrag || verticalDrag) return false;
                CardView card = cardAt(e.getX(), e.getY());
                if (card != null) return card.performClick();
                return performClick();
            }
        });
        gestures.setIsLongpressEnabled(false);
        setChildrenDrawingOrderEnabled(true);
        setClipChildren(false);
        setFocusable(true);
        setClickable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    public void setItems(@NonNull List<Item> next) {
        stopMotion();
        for (int i = 0; i < getChildCount(); i++) ((CardView) getChildAt(i)).releaseTexture();
        removeAllViews();
        items.clear();
        items.addAll(next);
        drawOrder = new int[items.size()];
        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            CardView card = new CardView(getContext(), items.get(i), index);
            card.setOnClickListener(v -> selectItem(index, true));
            addView(card);
            if (cutoutItems) card.requestCutout();
            drawOrder[i] = i;
        }
        selectedIndex = selectedIndex < items.size() ? selectedIndex : -1;
        if (labels != null) labels.reset(selectedIndex);
        position = items.isEmpty() ? 0 : wrapPosition(position);
        requestLayout();
        pauseAuto();
    }

    public void setOnItemSelectedListener(@Nullable OnItemSelectedListener listener) { selectionListener = listener; }
    public int getSelectedIndex() { return selectedIndex; }
    public int getCenteredIndex() { return items.isEmpty() ? -1 : indexOf(Math.round(position)); }
    public float getPosition() { return position; }
    public boolean isAutoRotateEnabled() { return autoRotate; }

    public void setAutoRotateEnabled(boolean enabled) {
        autoRotate = enabled;
        removeCallbacks(resumeAuto);
        if (enabled) pauseAuto();
        else if (scroller.isFinished() && !spring.isRunning()) removeFrame();
    }

    /** Restore a filter without dispatching a user-selection callback. -1 clears it. */
    public void restoreSelection(int index) {
        if (index < -1 || index >= items.size()) return;
        stopMotion();
        selectedIndex = index;
        if (labels != null) labels.reset(index);
        if (index >= 0) moveTo(index);
        refreshSelectionTextures();
        pauseAuto();
    }

    /** User/programmatic explicit selection, taking the shortest route around the ring. */
    public void selectItem(int index, boolean animate) {
        if (index < 0 || index >= items.size()) return;
        pauseAuto();
        float target = position + shortestDistance(index - position);
        settle(target, true, 0, animate);
    }

    public void setHostActive(boolean active) {
        if (hostActive == active) return;
        hostActive = active;
        if (!active) stopMotion();
        else pauseAuto();
    }

    private void settle(float target, boolean commit, float velocity) { settle(target, commit, velocity, true); }
    private void settle(float target, boolean commit, float velocity, boolean animate) {
        scroller.forceFinished(true);
        pendingIndex = commit ? indexOf(Math.round(target)) : -1;
        if (labels != null && commit) labels.select(pendingIndex, animate && motionEnabled() && isAttachedToWindow());
        if (!animate || !motionEnabled() || !isAttachedToWindow()) {
            spring.cancel();
            moveTo(target);
            int index = pendingIndex;
            pendingIndex = -1;
            if (index >= 0) commitSelection(index);
            return;
        }
        if (!spring.isRunning()) spring.setStartVelocity(velocity);
        spring.animateToFinalPosition(target);
    }

    private void commitSelection(int index) {
        if (labels != null) labels.select(index, false);
        if (selectedIndex == index) return;
        selectedIndex = index;
        refreshSelectionTextures();
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
        if (selectionListener != null) selectionListener.onItemSelected(index);
    }

    private void refreshSelectionTextures() {
        for (int i = 0; i < getChildCount(); i++) {
            CardView card = (CardView) getChildAt(i);
            card.setSelected(i == selectedIndex);
            card.prepareSelection();
            card.invalidate();
        }
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int desiredHeight = Math.round(cardHeight + dp(42));
        int width = resolveSize(Math.round(dp(360)), widthSpec);
        int height = resolveSize(desiredHeight, heightSpec);
        setMeasuredDimension(width, height);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float previousFit = fit;
        radius = configuredRadius > 0 ? configuredRadius
                : Math.max(cardWidth * .65f, Math.max(3, items.size()) * (cardWidth + gap) / TWO_PI);
        // Projected cylinder bounds, rather than its unprojected diameter: this lets
        // larger cards really grow while still fitting the complete 3D ring.
        float boundRadius = radius + (1 - curvature) * cardWidth * .5f;
        float projectedWidth = 2 * boundRadius / (float) Math.sqrt(1 + 2 * boundRadius / perspective);
        float projectedHeight = cutoutItems ? cardHeight - dp(6)
                : cardHeight + 2 * radius * Math.abs((float) Math.sin(tilt));
        fit = Math.min(1, Math.min((getWidth() - dp(16)) / projectedWidth,
                (getHeight() - dp(18)) / projectedHeight));
        fit = Math.max(.1f, fit);
        dragDistance = Math.max(1, (cardWidth + gap) * fit);
        categoryStep = cardWidth * fit * .79f;
        for (int i = 0; i < getChildCount(); i++) {
            CardView card = (CardView) getChildAt(i);
            card.layout(0, 0, getWidth(), getHeight());
            if (!cutoutItems && Math.abs(previousFit - fit) > .01f) card.releaseTexture();
            card.prepareTexture();
            if (cutoutItems) categoryStep = Math.max(categoryStep, card.titleWidth + dp(30));
        }
        // Only show complete side slots at rest. More fit on tablets or in landscape.
        sideSlots = Math.max(1, (float) Math.floor(getWidth() * .5f / categoryStep - .4f));
        project();
        updateViewport();
    }

    private void moveTo(float next) { position = next; project(); }

    private void project() {
        int count = getChildCount();
        if (count == 0 || getWidth() == 0 || radius == 0) return;
        for (int i = 0; i < count; i++) {
            CardView card = (CardView) getChildAt(i);
            float angle = (i - position) * TWO_PI / count;
            card.project(angle);
            drawOrder[i] = i;
        }
        // Six cards normally: insertion sort is allocation-free and deterministic.
        for (int i = 1; i < count; i++) {
            int key = drawOrder[i], j = i - 1;
            while (j >= 0 && ((CardView) getChildAt(drawOrder[j])).depth > ((CardView) getChildAt(key)).depth) {
                drawOrder[j + 1] = drawOrder[j--];
            }
            drawOrder[j + 1] = key;
        }
        if (labels != null) labels.contentChanged();
        invalidate();
    }

    private CardView cardAt(float x, float y) {
        // Captions are painted in front of every photo, including the nearest neighbour.
        if (labels != null) {
            for (int index : drawOrder) {
                CardView card = (CardView) getChildAt(index);
                if (card.captionAlpha > 0 && card.captionBounds.contains(x, y)) return card;
            }
        }
        for (int order = drawOrder.length - 1; order >= 0; order--) {
            CardView card = (CardView) getChildAt(drawOrder[order]);
            if (card.hitTest(x, y)) return card;
        }
        return null;
    }

    private void touchLabel(float x, float y) {
        CardView card = cardAt(x, y);
        if (card == null) return;
        labels.touch(card.index, clamp(.5f + (x - card.titleX) / Math.max(1, card.captionBounds.width()), 0, 1),
                clamp((y - card.bounds.top) / Math.max(1, card.bounds.height()), 0, 1));
    }

    @Override protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        CardView card = (CardView) child;
        float contact = labels == null ? 0 : labels.contact(card.index);
        if (contact == 0) return super.drawChild(canvas, child, drawingTime);
        float scale = 1 - contact * .06f;
        canvas.save();
        canvas.scale(scale, scale, card.titleX, card.imageCenterY);
        boolean more = super.drawChild(canvas, child, drawingTime);
        canvas.restore();
        return more;
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        // During scene capture only the projected dishes are visible. Paint sharp glyphs last.
        if (labels == null || GlassBackdrop.capturing) return;
        for (int index : drawOrder) {
            CardView card = (CardView) getChildAt(index);
            card.positionCaption();
            labels.drawBase(canvas, card.captionBounds, index, card.captionAlpha);
        }
        if (labels.selected() >= 0) {
            CardView active = (CardView) getChildAt(labels.selected());
            labels.drawSelection(canvas, active.captionBounds, active.captionAlpha);
        }
        for (int index : drawOrder) ((CardView) getChildAt(index)).drawCaption(canvas);
    }

    @Override protected int getChildDrawingOrder(int childCount, int drawingPosition) { return drawOrder[drawingPosition]; }
    @Override public boolean onInterceptTouchEvent(MotionEvent event) { return true; }

    // GestureDetector routes taps to the native accessible CardView.performClick().
    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled() || items.isEmpty()) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            stopMotion();
            moveTo(wrapPosition(position));
            touching = true;
            horizontalDrag = verticalDrag = false;
            pointerId = event.getPointerId(0);
            downX = lastX = event.getX();
            downY = event.getY();
            if (labels != null) touchLabel(downX, downY);
            velocityTracker = VelocityTracker.obtain();
            // Hold only until the gesture's direction is known, then yield vertical scrolling.
            disallowParent(true);
        }
        if (velocityTracker != null) velocityTracker.addMovement(event);
        gestures.onTouchEvent(event);
        if (action == MotionEvent.ACTION_MOVE) {
            int pointer = event.findPointerIndex(pointerId);
            if (pointer < 0) return true;
            float x = event.getX(pointer), y = event.getY(pointer);
            float dx = x - downX, dy = y - downY;
            if (!horizontalDrag && !verticalDrag && Math.max(Math.abs(dx), Math.abs(dy)) > touchSlop) {
                horizontalDrag = Math.abs(dx) > Math.abs(dy) * 1.15f;
                verticalDrag = !horizontalDrag;
                if (labels != null) labels.release();
                disallowParent(horizontalDrag);
            }
            if (labels != null && !horizontalDrag && !verticalDrag) touchLabel(x, y);
            if (horizontalDrag) moveTo(position - (x - lastX) / dragDistance);
            lastX = x;
        } else if (action == MotionEvent.ACTION_POINTER_UP) {
            int removed = event.getActionIndex();
            if (event.getPointerId(removed) == pointerId) {
                int replacement = removed == 0 ? 1 : 0;
                pointerId = event.getPointerId(replacement);
                downX = lastX = event.getX(replacement);
                downY = event.getY(replacement);
                if (velocityTracker != null) velocityTracker.clear();
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (labels != null) labels.release();
            if (action == MotionEvent.ACTION_UP && horizontalDrag && velocityTracker != null) {
                velocityTracker.computeCurrentVelocity(1000, maxVelocity);
                float velocity = -velocityTracker.getXVelocity(pointerId) * inertia;
                if (Math.abs(velocity) > minVelocity && motionEnabled()) {
                    int start = Math.round(position * dragDistance);
                    int reach = Math.round(dragDistance * 3);
                    scroller.fling(start, 0, Math.round(velocity), 0, start - reach, start + reach, 0, 0);
                    postFrame();
                } else settle(Math.round(position), true, 0);
            } else if (action == MotionEvent.ACTION_CANCEL && horizontalDrag) {
                settle(Math.round(position), false, 0);
            }
            touching = false;
            horizontalDrag = verticalDrag = false;
            recycleVelocityTracker();
            disallowParent(false);
            pauseAuto();
        }
        return true;
    }

    @Override public boolean performClick() { super.performClick(); return true; }
    private void disallowParent(boolean disallow) {
        ViewParent parent = getParent();
        if (parent != null) parent.requestDisallowInterceptTouchEvent(disallow);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && !items.isEmpty()) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_LEFT || event.getKeyCode() == KeyEvent.KEYCODE_DPAD_RIGHT) {
                int delta = event.getKeyCode() == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1;
                selectItem(indexOf(getCenteredIndex() + delta), true);
                return true;
            }
            if (event.getKeyCode() == KeyEvent.KEYCODE_ENTER || event.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER) {
                selectItem(getCenteredIndex(), true);
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setScrollable(items.size() > 1);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT);
        info.setCollectionInfo(AccessibilityNodeInfo.CollectionInfo.obtain(1, items.size(), false,
                AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE));
    }

    @Override public boolean performAccessibilityAction(int action, android.os.Bundle args) {
        boolean forward = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                || action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT.getId();
        boolean backward = action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                || action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT.getId();
        if (!items.isEmpty() && (forward || backward)) {
            selectItem(indexOf(getCenteredIndex() + (forward ? 1 : -1)), true);
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }

    @Override public void onPopulateAccessibilityEvent(AccessibilityEvent event) {
        super.onPopulateAccessibilityEvent(event);
        if (selectedIndex >= 0 && selectedIndex < items.size()) event.getText().add(items.get(selectedIndex).title);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (labels != null) {
            labels.attach();
            labels.reset(selectedIndex);
        }
        if (!observersRegistered) {
            getViewTreeObserver().addOnScrollChangedListener(scrollListener);
            accessibility.addTouchExplorationStateChangeListener(explorationListener);
            getContext().getContentResolver().registerContentObserver(
                    Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, motionObserver);
            observersRegistered = true;
        }
        requestLayout();
        windowFocused = hasWindowFocus();
        updateViewport();
        pauseAuto();
    }

    @Override protected void onDetachedFromWindow() {
        stopMotion();
        if (labels != null) labels.detach();
        if (observersRegistered) {
            if (getViewTreeObserver().isAlive()) getViewTreeObserver().removeOnScrollChangedListener(scrollListener);
            accessibility.removeTouchExplorationStateChangeListener(explorationListener);
            getContext().getContentResolver().unregisterContentObserver(motionObserver);
            observersRegistered = false;
        }
        for (int i = 0; i < getChildCount(); i++) ((CardView) getChildAt(i)).releaseTexture();
        super.onDetachedFromWindow();
    }

    @Override protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        // May be invoked by View's constructor before fields have been initialized.
        if (scroller != null) updateViewport();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        windowFocused = hasFocus;
        if (!hasFocus) stopMotion();
        else pauseAuto();
    }

    private void updateViewport() {
        boolean visible = isShown() && getGlobalVisibleRect(visibleRect)
                && visibleRect.height() >= getHeight() / 2;
        if (viewportVisible == visible) return;
        viewportVisible = visible;
        if (!visible) stopMotion();
        else pauseAuto();
    }

    private boolean motionEnabled() { return FoodyMotion.enabled(getContext()); }
    private boolean shouldAnimate() {
        return isAttachedToWindow() && isShown() && hostActive && viewportVisible && windowFocused && motionEnabled();
    }
    private boolean canAutoRotate() {
        return shouldAnimate() && autoRotate && autoSpeed != 0 && items.size() > 1 && !touching
                && !horizontalDrag && !accessibility.isTouchExplorationEnabled() && !hasFocus();
    }
    private void pauseAuto() {
        resumeAt = SystemClock.uptimeMillis() + resumeDelay;
        autoVelocity = 0;
        removeCallbacks(resumeAuto);
        if (autoRotate && isAttachedToWindow()) postDelayed(resumeAuto, resumeDelay);
    }
    private void wake() {
        if (!shouldAnimate()) return;
        if (!scroller.isFinished()) postFrame();
        else if (canAutoRotate() && !spring.isRunning()) {
            long remaining = resumeAt - SystemClock.uptimeMillis();
            if (remaining > 0) { removeCallbacks(resumeAuto); postDelayed(resumeAuto, remaining); }
            else postFrame();
        }
    }
    private void postFrame() {
        if (!framePosted) { framePosted = true; postOnAnimation(frame); }
    }
    private void removeFrame() { removeCallbacks(frame); framePosted = false; lastFrame = 0; }
    private void stopMotion() {
        if (labels != null) labels.reset(selectedIndex);
        pendingIndex = -1;
        spring.cancel();
        scroller.forceFinished(true);
        removeFrame();
        removeCallbacks(resumeAuto);
        autoVelocity = 0;
        touching = horizontalDrag = verticalDrag = false;
        recycleVelocityTracker();
    }
    private void recycleVelocityTracker() {
        if (velocityTracker != null) { velocityTracker.recycle(); velocityTracker = null; }
        pointerId = -1;
    }
    private int indexOf(int index) { return items.isEmpty() ? -1 : Math.floorMod(index, items.size()); }
    private float wrapPosition(float value) { return (value % items.size() + items.size()) % items.size(); }
    private float shortestDistance(float distance) {
        float count = items.size();
        return ((distance + count / 2) % count + count) % count - count / 2;
    }
    private float dp(float value) { return value * getResources().getDisplayMetrics().density; }
    private static float clamp(float v, float min, float max) { return Math.max(min, Math.min(max, v)); }

    @Nullable @Override protected Parcelable onSaveInstanceState() {
        SavedState state = new SavedState(super.onSaveInstanceState());
        state.position = position;
        state.selection = selectedIndex;
        state.auto = autoRotate;
        return state;
    }
    @Override protected void onRestoreInstanceState(Parcelable saved) {
        if (!(saved instanceof SavedState)) { super.onRestoreInstanceState(saved); return; }
        SavedState state = (SavedState) saved;
        super.onRestoreInstanceState(state.getSuperState());
        position = state.position;
        selectedIndex = state.selection >= -1 && state.selection < items.size() ? state.selection : -1;
        if (labels != null) labels.reset(selectedIndex);
        autoRotate = state.auto;
        refreshSelectionTextures();
        project();
    }
    public static final class SavedState extends BaseSavedState {
        float position;
        int selection;
        boolean auto;
        SavedState(Parcelable parent) { super(parent); }
        private SavedState(Parcel in) {
            super(in); position = in.readFloat(); selection = in.readInt(); auto = in.readInt() != 0;
        }
        @Override public void writeToParcel(@NonNull Parcel out, int flags) {
            super.writeToParcel(out, flags); out.writeFloat(position); out.writeInt(selection); out.writeInt(auto ? 1 : 0);
        }
        public static final Parcelable.Creator<SavedState> CREATOR = new Parcelable.Creator<SavedState>() {
            @Override public SavedState createFromParcel(Parcel in) { return new SavedState(in); }
            @Override public SavedState[] newArray(int size) { return new SavedState[size]; }
        };
    }

    private static int depthResource(int id) {
        if (id == R.drawable.category_cutout_local) return R.drawable.category_cutout_local_depth;
        if (id == R.drawable.category_cutout_fast) return R.drawable.category_cutout_fast_depth;
        if (id == R.drawable.category_cutout_drink) return R.drawable.category_cutout_drink_depth;
        if (id == R.drawable.category_cutout_breakfast) return R.drawable.category_cutout_breakfast_depth;
        if (id == R.drawable.category_cutout_lunch) return R.drawable.category_cutout_lunch_depth;
        if (id == R.drawable.category_cutout_dinner) return R.drawable.category_cutout_dinner_depth;
        return 0;
    }

    /** Decode the original alpha textures without allocating and painting another full-size copy. */
    private static void loadCutout(Resources resources, int id, int generation, WeakReference<CardView> card) {
        ContributionPhotos.IO.execute(() -> {
            if (card.get() == null) return;
            Bitmap image = BitmapFactory.decodeResource(resources, id);
            int depthId = depthResource(id);
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 2;
            Bitmap depth = depthId == 0 ? null : BitmapFactory.decodeResource(resources, depthId, options);
            new Handler(Looper.getMainLooper()).post(() -> {
                CardView target = card.get();
                if (target != null && target.generation == generation) target.acceptCutout(image, depth);
            });
        });
    }

    /** 12 curved strips, two vertical subdivisions: the surface has no vertical bend. */
    private final class CardView extends View {
        private static final int COLS = 12, ROWS = 2;
        private final Item item;
        private final int index;
        private final float[] mesh = new float[(COLS + 1) * (ROWS + 1) * 2];
        private final float[] curvedXs = new float[COLS + 1];
        private final float[] curvedZs = new float[COLS + 1];
        private float geometryRadius = -1;
        private final RectF bounds = new RectF();
        private final Rect accessibilityBounds = new Rect();
        private final int[] screenLocation = new int[2];
        private Bitmap texture;
        private int generation;
        private boolean loading;
        private Bitmap selectedTexture;
        private Bitmap depthTexture;
        private final android.text.TextPaint caption = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF captionBounds = new RectF();
        private String title;
        private float titleWidth, titleX, titleY, titleScale, baseline, imageCenterY, captionAlpha, slotAlpha;
        private final int ink = getContext().getColor(R.color.foody_ink);
        private final int selectedInk = getContext().getColor(R.color.glass_selected_ink);
        private float depth;
        private float facing;
        private final float pad = dp(10);
        private final float textureWidth = cardWidth + 2 * pad;
        private final float textureHeight = cardHeight + 2 * pad;

        CardView(Context context, Item item, int index) {
            super(context);
            this.item = item;
            this.index = index;
            caption.setTextAlign(Paint.Align.CENTER);
            caption.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(context, R.font.be_vietnam_pro_semibold));
            caption.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                    14, getResources().getDisplayMetrics()));
            baseline = -(caption.ascent() + caption.descent()) * .5f;
            setContentDescription(item.title);
            setFocusable(true);
            setClickable(true);
            setWillNotDraw(false);
        }

        void requestCutout() {
            if (loading || texture != null) return;
            loading = true;
            loadCutout(getResources(), item.image, ++generation, new WeakReference<>(this));
        }

        void acceptCutout(Bitmap image, Bitmap blurred) {
            loading = false;
            texture = image;
            depthTexture = blurred;
            if (labels != null) labels.contentChanged();
            if (getWidth() > 0) project(0);
        }

        void project(float angle) {
            if (cutoutItems) {
                float offset = shortestDistance(index - position);
                float distance = Math.abs(offset);
                float scale = fit / (1 + .12f * distance + .09f * distance * distance);
                float rotation = (float) Math.toRadians(Math.max(-28, Math.min(28, -offset * 14)));
                float centerX = getWidth() / 2f + offset * categoryStep;
                float centerY = getHeight() / 2f + distance * dp(7);
                float sin = (float) Math.sin(rotation), cos = (float) Math.cos(rotation);
                titleScale = 1f / (1 + distance * .12f);
                titleX = centerX;
                imageCenterY = centerY - dp(15) * scale;
                // Slight overlap lets the real lower edge of each dish refract through the glass.
                float textHalf = (caption.descent() - caption.ascent()) * .5f;
                titleY = Math.min(centerY + (cardHeight * .5f - dp(49)) * scale + Math.max(0, textHalf - dp(11)),
                        getHeight() - dp(10) - textHalf);
                float visible = clamp((sideSlots + .9f - distance) / .8f, 0, 1);
                slotAlpha = visible * visible * (3 - 2 * visible);
                facing = 1 - Math.min(2, distance * .66f);
                depth = -distance;
                float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
                float aspect = texture == null ? 1 : texture.getWidth() / (float) texture.getHeight();
                float imageHeight = Math.min(cardHeight - dp(30), cardWidth / aspect);
                float imageWidth = imageHeight * aspect;
                int point = 0;
                for (int y = 0; y <= ROWS; y++) for (int x = 0; x <= COLS; x++) {
                    float lx = (x / (float) COLS - .5f) * imageWidth;
                    float ly = (y / (float) ROWS - .5f) * imageHeight - dp(15);
                    float z = lx * sin;
                    float perspectiveScale = perspective / (perspective - z);
                    float px = centerX + lx * cos * scale * perspectiveScale;
                    float py = centerY + ly * scale * perspectiveScale;
                    mesh[point++] = px; mesh[point++] = py;
                    minX = Math.min(minX, px); maxX = Math.max(maxX, px);
                    minY = Math.min(minY, py); maxY = Math.max(maxY, py);
                }
                positionCaption();
                bounds.set(Math.min(minX, captionBounds.left), minY,
                        Math.max(maxX, captionBounds.right), Math.max(maxY, captionBounds.bottom));
                invalidate();
                return;
            }
            if (geometryRadius != radius) {
                geometryRadius = radius;
                for (int x = 0; x <= COLS; x++) {
                    float localX = (x / (float) COLS - .5f) * textureWidth;
                    float alpha = localX * curvature / radius;
                    curvedXs[x] = curvature < .001f ? localX : radius / curvature * (float) Math.sin(alpha);
                    curvedZs[x] = curvature < .001f ? 0 : -radius / curvature * (1 - (float) Math.cos(alpha));
                }
            }
            float sin = (float) Math.sin(angle), cos = (float) Math.cos(angle);
            float sinTilt = (float) Math.sin(tilt), cosTilt = (float) Math.cos(tilt);
            facing = cos;
            depth = cos * radius;
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            int point = 0;
            for (int y = 0; y <= ROWS; y++) {
                float localY = (y / (float) ROWS - .5f) * textureHeight;
                for (int x = 0; x <= COLS; x++) {
                    // Turn the rear face around, so text is never mirrored.
                    float curvedX = curvedXs[x] * (cos < 0 ? -1 : 1);
                    float curvedZ = curvedZs[x];
                    float worldX = radius * sin + curvedX * cos + curvedZ * sin;
                    float worldZ = radius * cos - curvedX * sin + curvedZ * cos - radius;
                    float projectedY = localY * cosTilt - worldZ * sinTilt;
                    float projectedZ = localY * sinTilt + worldZ * cosTilt;
                    float scale = fit * perspective / (perspective - projectedZ);
                    float px = getWidth() / 2f + worldX * scale;
                    float py = getHeight() / 2f + dp(8) + projectedY * scale;
                    mesh[point++] = px;
                    mesh[point++] = py;
                    minX = Math.min(minX, px); maxX = Math.max(maxX, px);
                    minY = Math.min(minY, py); maxY = Math.max(maxY, py);
                }
            }
            bounds.set(minX + pad * fit, minY + pad * fit, maxX - pad * fit, maxY - pad * fit);
            invalidate();
        }

        boolean hitTest(float x, float y) {
            return isCardVisible() && bounds.contains(x, y);
        }

        private boolean isCardVisible() {
            return cutoutItems ? slotAlpha > 0 && facing > -.65f && bounds.intersects(0, 0, getWidth(), getHeight())
                    : facing > .12f;
        }

        void prepareTexture() {
            if (cutoutItems) {
                requestCutout();
                // Keep the complete localized label. Allow fewer side items at large font scales.
                title = item.title.toString();
                caption.setTextScaleX(1);
                float limit = Math.max(dp(48), getWidth() - dp(48));
                caption.setTextScaleX(Math.min(1, limit / Math.max(1, caption.measureText(title))));
                titleWidth = caption.measureText(title);
            } else {
                if (texture == null) buildTexture();
                prepareSelection();
            }
        }

        void prepareSelection() {
            if (cutoutItems || texture == null || index != selectedIndex || selectedTexture != null) return;
            selectedTexture = texture.copy(Bitmap.Config.ARGB_8888, true);
            Canvas border = new Canvas(selectedTexture);
            Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(dp(2));
            stroke.setColor(accentColor);
            border.drawRoundRect(pad + dp(1), pad + dp(1), pad + cardWidth - dp(1),
                    pad + cardHeight - dp(1), cornerRadius, cornerRadius, stroke);
        }

        @Override protected void onDraw(Canvas canvas) {
            if (texture == null || cutoutItems && (slotAlpha == 0 || facing <= -.65f)) return;
            Bitmap image = index == selectedIndex && selectedTexture != null ? selectedTexture : texture;
            float distance = (1 - facing) / 2;
            // Fade out before wrapping from the far side, avoiding a jump across the viewport.
            float opacity = 1 - .45f * distance;
            if (cutoutItems) opacity *= slotAlpha * clamp((facing + .65f) / .42f, 0, 1);
            float blur = depthTexture == null ? 0 : clamp(distance * 1.45f, 0, 1);
            meshPaint.setAlpha(Math.round(255 * opacity * (1 - .55f * blur)));
            canvas.drawBitmapMesh(image, COLS, ROWS, mesh, 0, null, 0, meshPaint);
            if (blur > .001f) {
                meshPaint.setAlpha(Math.round(255 * opacity * blur));
                canvas.drawBitmapMesh(depthTexture, COLS, ROWS, mesh, 0, null, 0, meshPaint);
            }
        }

        void positionCaption() {
            float halfWidth = (titleWidth * .5f + dp(11)) * titleScale;
            float halfHeight = Math.max(dp(16), (caption.descent() - caption.ascent()) * .5f + dp(5)) * titleScale;
            captionBounds.set(titleX - halfWidth, titleY - halfHeight, titleX + halfWidth, titleY + halfHeight);
            labels.deform(captionBounds, index);
            float clearance = Math.min(captionBounds.left, getWidth() - captionBounds.right);
            captionAlpha = slotAlpha * clamp(clearance / dp(8), 0, 1) * clamp((facing + .65f) / .42f, 0, 1);
        }

        void drawCaption(Canvas canvas) {
            if (title == null || captionAlpha <= 0) return;
            if (hasFocus()) labels.drawFocus(canvas, captionBounds);
            canvas.save();
            canvas.translate(captionBounds.centerX(), captionBounds.centerY());
            canvas.scale(titleScale, titleScale);
            caption.setColor(isSelected() ? selectedInk : ink);
            caption.setAlpha(Math.round(255 * captionAlpha));
            canvas.drawText(title, 0, baseline, caption);
            canvas.restore();
        }

        private void buildTexture() {
            releaseTexture();
            int width = Math.max(1, Math.round(textureWidth)), height = Math.max(1, Math.round(textureHeight));
            texture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(texture);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            RectF rect = new RectF(pad, pad, pad + cardWidth, pad + cardHeight);
            paint.setColor(getContext().getColor(R.color.foody_surface));
            paint.setShadowLayer(dp(6), 0, dp(3), 0x30000000);
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
            paint.clearShadowLayer();
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(), item.image, options);
            options.inSampleSize = 1;
            while (options.outWidth / (options.inSampleSize * 2) >= cardWidth
                    && options.outHeight / (options.inSampleSize * 2) >= cardHeight) options.inSampleSize *= 2;
            options.inJustDecodeBounds = false;
            Bitmap photo = BitmapFactory.decodeResource(getResources(), item.image, options);
            if (photo != null) {
                android.graphics.BitmapShader shader = new android.graphics.BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                android.graphics.Matrix matrix = new android.graphics.Matrix();
                float scale = Math.max(cardWidth / photo.getWidth(), cardHeight / photo.getHeight());
                matrix.setScale(scale, scale);
                matrix.postTranslate(pad + (cardWidth - photo.getWidth() * scale) / 2,
                        pad + (cardHeight - photo.getHeight() * scale) / 2);
                shader.setLocalMatrix(matrix);
                paint.setShader(shader);
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
            }
            paint.setShader(new LinearGradient(0, pad + cardHeight * .42f, 0, rect.bottom,
                    0x00000000, 0xC9000000, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
            android.text.TextPaint text = new android.text.TextPaint(caption);
            text.setColor(Color.WHITE);
            text.setTextAlign(Paint.Align.LEFT);
            text.setTextSize(caption.getTextSize() / Math.max(.65f, fit));
            android.text.StaticLayout label = android.text.StaticLayout.Builder.obtain(item.title, 0,
                            item.title.length(), text, Math.max(1, Math.round(cardWidth - dp(20))))
                    .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER).setIncludePad(false)
                    .setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).build();
            canvas.save();
            canvas.translate(pad + dp(10), pad + cardHeight - dp(12) - label.getHeight());
            label.draw(canvas);
            canvas.restore();
        }

        void releaseTexture() {
            generation++;
            loading = false;
            // Do not recycle a bitmap still referenced by a RenderThread display list.
            texture = null;
            selectedTexture = null;
            depthTexture = null;
        }

        @Override protected void onFocusChanged(boolean gainFocus, int direction, @Nullable Rect previouslyFocusedRect) {
            super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
            if (gainFocus) { pauseAuto(); selectItem(index, true); }
            else wake();
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName(Button.class.getName());
            info.setSelected(index == selectedIndex);
            info.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(0, 1, index, 1, false,
                    index == selectedIndex));
            bounds.roundOut(accessibilityBounds);
            info.setBoundsInParent(accessibilityBounds);
            CircularCarouselView.this.getLocationOnScreen(screenLocation);
            accessibilityBounds.offset(screenLocation[0], screenLocation[1]);
            info.setBoundsInScreen(accessibilityBounds);
            info.setVisibleToUser(isShown() && isCardVisible());
        }
    }
}
