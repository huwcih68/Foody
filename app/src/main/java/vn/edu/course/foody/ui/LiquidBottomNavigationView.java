package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import vn.edu.course.foody.R;

/** Four native, accessible actions under a continuous, draggable optical selection. */
public final class LiquidBottomNavigationView extends ViewGroup {
    public interface OnItemSelectedListener { boolean onItemSelected(int id); }

    private static final int[] IDS = {R.id.tabHome, R.id.tabBrowse, R.id.tabSaved, R.id.tabProfile};
    private static final int[] ICONS = {R.drawable.ic_tab_home, R.drawable.ic_tab_browse,
            R.drawable.ic_tab_saved, R.drawable.ic_tab_profile};
    private static final int[] LABELS = {R.string.tab_home, R.string.tab_browse,
            R.string.tab_saved, R.string.tab_profile};

    private final Tab[] tabs = new Tab[IDS.length];
    private final GlassBackdrop backdrop = new GlassBackdrop(this);
    private final RectF bar = new RectF(), lens = new RectF();
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density = getResources().getDisplayMetrics().density;
    private final int slop, maxVelocity;
    private final SpringAnimation front = spring(465, .77f);
    private final SpringAnimation rear = spring(255, .81f);
    private final SpringAnimation swell = spring(510, .73f);
    private OnItemSelectedListener listener;
    private int selected, pointer = MotionEvent.INVALID_POINTER_ID;
    private float head, tail, speed, pressure, downX, downY, contactX, contactY;
    private boolean dragging, motion;
    private VelocityTracker tracker;

    public LiquidBottomNavigationView(Context context) { this(context, null); }
    public LiquidBottomNavigationView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setClipChildren(false);
        setElevation(dp(8));
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, Math.round(bar.top), getWidth(), Math.round(bar.bottom), bar.height() / 2);
                outline.setAlpha(.32f);
            }
        });
        ViewConfiguration config = ViewConfiguration.get(context);
        slop = config.getScaledTouchSlop();
        maxVelocity = config.getScaledMaximumFlingVelocity();
        shadow.setColor(0x24300c20);
        front.addUpdateListener((a, x, velocity) -> { head = x; speed = velocity; invalidate(); });
        rear.addUpdateListener((a, x, velocity) -> { tail = x; invalidate(); });
        swell.setMinimumVisibleChange(.002f);
        swell.addUpdateListener((a, value, velocity) -> { pressure = value; invalidate(); });
        for (int i = 0; i < tabs.length; i++) {
            final int index = i;
            Tab tab = new Tab(context, i);
            tabs[i] = tab;
            tab.setId(IDS[i]);
            tab.setOnClickListener(v -> choose(index));
            addView(tab);
        }
    }

    private static SpringAnimation spring(float stiffness, float damping) {
        return new SpringAnimation(new FloatValueHolder())
                .setSpring(new SpringForce().setStiffness(stiffness).setDampingRatio(damping))
                .setMinimumVisibleChange(.4f);
    }

    public void setOnItemSelectedListener(@Nullable OnItemSelectedListener listener) { this.listener = listener; }
    public int getSelectedItemId() { return IDS[selected]; }
    public void setSelectedItemId(int id) { setSelectedItemId(id, true); }

    public void setSelectedItemId(int id, boolean animate) {
        for (int i = 0; i < tabs.length; i++) {
            if (IDS[i] != id) continue;
            if (selected == i && animate) return;
            selected = i;
            for (int j = 0; j < tabs.length; j++) tabs[j].setSelected(i == j);
            if (animate && isLaidOut() && isShown() && FoodyMotion.enabled(getContext())) {
                settle();
            } else finishMotion();
            return;
        }
    }

    private void choose(int index) {
        if (index != selected && (listener == null || listener.onItemSelected(IDS[index]))) {
            // NavController may have synchronously set the destination during the callback.
            setSelectedItemId(IDS[index]);
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        } else if (FoodyMotion.enabled(getContext())) settle();
        else finishMotion();
    }

    private void settle() {
        // Retarget running springs in place. A new tap never zeros their velocity.
        if (!front.isRunning()) front.setStartValue(head).setStartVelocity(speed);
        if (!rear.isRunning()) rear.setStartValue(tail).setStartVelocity(0);
        front.animateToFinalPosition(center(selected));
        rear.animateToFinalPosition(center(selected));
    }

    @Override protected void onMeasure(int width, int height) {
        int w = Math.min(Math.round(dp(540)), resolveSize(Math.round(dp(360)), width));
        int h = resolveSize(Math.round(dp(88)), height);
        setMeasuredDimension(w, h);
        for (Tab tab : tabs) tab.measure(MeasureSpec.makeMeasureSpec(Math.max(1,
                Math.round((w - dp(12)) / tabs.length)), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float slot = slot();
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].layout(Math.round(dp(6) + slot * i), 0, Math.round(dp(6) + slot * (i + 1)), getHeight());
        }
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        bar.set(dp(1), dp(8), w - dp(1), h - dp(8));
        invalidateOutline();
        finishMotion();
    }

    @Override public void draw(Canvas canvas) {
        if (!GlassBackdrop.capturing) super.draw(canvas);
    }

    @Override protected void onDraw(Canvas canvas) {
        float lead = clamp(head, center(0) - dp(3), center(3) + dp(3));
        float lag = clamp(tail - lead, -.82f * slot(), .82f * slot());
        float flight = Math.min(1, Math.abs(lag) / (.44f * slot()) + Math.abs(speed) / (slot() * 24));
        float energy = Math.min(1, flight + Math.max(0, pressure));
        float width = slot() * (.495f + .028f * pressure + .027f * flight);
        float height = bar.height() * (.419f + .035f * pressure + .021f * flight);
        float cy = bar.centerY();
        // The leading edge follows the finger. The trailing edge stores stretch independently.
        lens.set(Math.max(bar.left + dp(2), lead - width + Math.min(0, lag) * .77f),
                cy - height, Math.min(bar.right - dp(2), lead + width + Math.max(0, lag) * .77f), cy + height);
        float lightX = pointer == MotionEvent.INVALID_POINTER_ID
                ? .38f + .25f * clamp(speed / (slot() * 7), -1, 1)
                : clamp((contactX - lens.left) / lens.width(), 0, 1);
        float lightY = pointer == MotionEvent.INVALID_POINTER_ID ? .09f : clamp(contactY / getHeight(), 0, 1);
        backdrop.draw(canvas, bar, bar.height() / 2, GlassBackdrop.Material.BAR,
                lead / getWidth(), lightY, energy);
        float trail = clamp(lag / (.65f * slot()), -1, 1);
        shadow.setAlpha(Math.round(36 * (1 - Math.abs(trail))));
        canvas.save();
        canvas.translate(0, dp(1.4f));
        canvas.drawRoundRect(lens, height, height, shadow);
        canvas.restore();
        backdrop.draw(canvas, lens, height, GlassBackdrop.Material.LENS, lightX, lightY, energy, trail);
        for (Tab tab : tabs) {
            float distance = Math.abs(center(tab.index) - lens.centerX());
            float cover = clamp((lens.width() * .5f + slot() * .24f - distance) / (slot() * .55f), 0, 1);
            tab.setCoverage(cover, energy);
        }
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) { return isEnabled(); }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (!isEnabled() || !bar.contains(event.getX(), event.getY())) return false;
            releaseTracker();
            motion = FoodyMotion.enabled(getContext());
            pointer = event.getPointerId(0);
            downX = contactX = event.getX();
            downY = contactY = event.getY();
            tracker = VelocityTracker.obtain();
            tracker.addMovement(event);
            if (motion) swell.animateToFinalPosition(1);
            invalidate();
            return true;
        }
        if (pointer == MotionEvent.INVALID_POINTER_ID) return false;
        int i = event.findPointerIndex(pointer);
        if (action == MotionEvent.ACTION_CANCEL || i < 0 || action == MotionEvent.ACTION_POINTER_DOWN) {
            cancelGesture();
            return true;
        }
        tracker.addMovement(event);
        contactX = event.getX(i);
        contactY = event.getY(i);
        if (action == MotionEvent.ACTION_MOVE) {
            float dx = Math.abs(contactX - downX), dy = Math.abs(contactY - downY);
            if (!dragging && dy > slop && dy > dx) { cancelGesture(); return true; }
            if (!dragging && dx > slop) {
                dragging = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                front.cancel();
            }
            if (dragging) {
                head = clamp(contactX, center(0), center(3));
                tracker.computeCurrentVelocity(1000, maxVelocity);
                speed = tracker.getXVelocity(pointer);
                if (motion) {
                    if (!rear.isRunning()) rear.setStartValue(tail);
                    rear.animateToFinalPosition(head);
                } else { tail = head; speed = 0; }
            }
            invalidate();
        } else if (action == MotionEvent.ACTION_UP) {
            if (contactY < -slop || contactY > getHeight() + slop
                    || contactX < -slop || contactX > getWidth() + slop) {
                cancelGesture();
                return true;
            }
            float projected = contactX;
            if (dragging) {
                tracker.computeCurrentVelocity(1000, maxVelocity);
                speed = clamp(tracker.getXVelocity(pointer), -slot() * 8, slot() * 8);
                projected += clamp(speed * .055f, -slot() * .39f, slot() * .39f);
            }
            int target = Math.round(clamp((projected - center(0)) / slot(), 0, tabs.length - 1));
            releaseTracker();
            if (motion) swell.animateToFinalPosition(0);
            tabs[target].performClick();
        }
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    private void cancelGesture() {
        releaseTracker();
        if (motion) {
            speed = 0;
            swell.animateToFinalPosition(0);
            settle();
        } else finishMotion();
    }

    private void releaseTracker() {
        if (tracker != null) tracker.recycle();
        tracker = null;
        if (dragging && getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        pointer = MotionEvent.INVALID_POINTER_ID;
        dragging = false;
    }

    private void finishMotion() {
        releaseTracker();
        front.cancel();
        rear.cancel();
        swell.cancel();
        head = tail = center(selected);
        speed = pressure = 0;
        swell.setStartValue(0);
        invalidate();
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); backdrop.attach(); }
    @Override protected void onDetachedFromWindow() { backdrop.detach(); finishMotion(); super.onDetachedFromWindow(); }
    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (front != null && visibility != VISIBLE) finishMotion();
    }
    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (front != null && visibility != VISIBLE) finishMotion();
    }

    private float center(int index) { return dp(6) + slot() * (index + .5f); }
    private float slot() { return Math.max(1, (getWidth() - dp(12)) / tabs.length); }
    private float dp(float value) { return value * density; }
    private static float clamp(float value, float min, float max) { return Math.max(min, Math.min(value, max)); }

    private final class Tab extends View {
        final int index;
        final Drawable icon;
        final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        final String label;
        final int ink, active;
        float coverage = -1;

        Tab(Context context, int index) {
            super(context);
            this.index = index;
            label = context.getString(LABELS[index]);
            icon = ContextCompat.getDrawable(context, ICONS[index]).mutate();
            ink = context.getColor(R.color.foody_ink);
            active = context.getColor(R.color.glass_selected_ink);
            text.setTypeface(ResourcesCompat.getFont(context, R.font.be_vietnam_pro_semibold));
            text.setTextAlign(Paint.Align.CENTER);
            setContentDescription(label);
            setFocusable(true);
            setClickable(true);
            setSelected(index == selected);
        }

        void setCoverage(float value, float energy) {
            float zoom = 1 + value * (.05f + .05f * energy);
            setScaleX(zoom);
            setScaleY(zoom);
            if (Math.abs(coverage - value) < .003f) return;
            coverage = value;
            int color = androidx.core.graphics.ColorUtils.blendARGB(ink, active, value);
            text.setColor(color);
            icon.setTint(color);
            invalidate();
        }

        @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            float size = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                    11.5f, getResources().getDisplayMetrics());
            text.setTextSize(Math.min(dp(14), size));
            text.setTextSize(text.getTextSize() * Math.min(1, (w - dp(5)) / Math.max(1, text.measureText(label))));
            int x = w / 2, y = Math.round(h / 2f - dp(8.5f)), radius = Math.round(dp(11.5f));
            icon.setBounds(x - radius, y - radius, x + radius, y + radius);
        }

        @Override protected void onDraw(Canvas canvas) {
            icon.draw(canvas);
            canvas.drawText(label, getWidth() * .5f, getHeight() * .5f + dp(17.5f), text);
            if (isFocused()) {
                text.setStyle(Paint.Style.STROKE);
                text.setStrokeWidth(dp(1.5f));
                canvas.drawRoundRect(dp(3), dp(16), getWidth() - dp(3), getHeight() - dp(16), dp(28), dp(28), text);
                text.setStyle(Paint.Style.FILL);
            }
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName(Button.class.getName());
            info.setSelected(index == selected);
            info.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(0, 1, index, 1, false, index == selected));
        }
    }
}
