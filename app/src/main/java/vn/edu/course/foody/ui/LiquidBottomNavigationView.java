package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.dynamicanimation.animation.*;
import vn.edu.course.foody.R;

/** A persistent navigation surface with a spring-driven, deforming liquid bridge. */
public final class LiquidBottomNavigationView extends ViewGroup {
    public interface OnItemSelectedListener { boolean onItemSelected(int id); }
    private static final int[] IDS = {R.id.tabHome, R.id.tabBrowse, R.id.tabSaved, R.id.tabProfile};
    private static final int[] ICONS = {R.drawable.ic_tab_home, R.drawable.ic_tab_browse, R.drawable.ic_tab_saved, R.drawable.ic_tab_profile};
    private static final int[] LABELS = {R.string.tab_home, R.string.tab_browse, R.string.tab_saved, R.string.tab_profile};
    private static final FloatPropertyCompat<LiquidBottomNavigationView> HEAD = new FloatPropertyCompat<LiquidBottomNavigationView>("head") {
        public float getValue(LiquidBottomNavigationView v) { return v.headX; }
        public void setValue(LiquidBottomNavigationView v, float x) { v.headX = x; v.invalidate(); }
    };
    private static final FloatPropertyCompat<LiquidBottomNavigationView> TAIL = new FloatPropertyCompat<LiquidBottomNavigationView>("tail") {
        public float getValue(LiquidBottomNavigationView v) { return v.tailX; }
        public void setValue(LiquidBottomNavigationView v, float x) { v.tailX = x; v.invalidate(); }
    };
    private final Paint surface = new Paint(3), edge = new Paint(3), liquid = new Paint(3), idle = new Paint(3);
    private final Path bridge = new Path();
    private final SpringAnimation headSpring, tailSpring;
    private final float[] weights = {1, 0, 0, 0}, start = new float[4];
    private final Tab[] tabs = new Tab[4];
    private final GlassBackdrop backdrop = new GlassBackdrop(this);
    private final Path glassClip = new Path();
    private ValueAnimator animator;
    private OnItemSelectedListener listener;
    private int selected;
    private float headX, tailX;
    public LiquidBottomNavigationView(Context c) { this(c, null); }
    public LiquidBottomNavigationView(Context c, @Nullable AttributeSet attrs) {
        super(c, attrs); setWillNotDraw(false); setClipChildren(false); setElevation(dp(9));
        setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) { o.setRoundRect(0, (int) dp(4), getWidth(), getHeight() - (int) dp(4), dp(44)); o.setAlpha(.2f); }
        });
        edge.setColor(c.getColor(R.color.foody_line)); edge.setStyle(Paint.Style.STROKE); edge.setStrokeWidth(dp(1));
        liquid.setColor(c.getColor(R.color.foody_tint)); idle.setColor(c.getColor(R.color.foody_background));
        headSpring = new SpringAnimation(this, HEAD).setSpring(new SpringForce().setStiffness(340).setDampingRatio(.78f));
        tailSpring = new SpringAnimation(this, TAIL).setSpring(new SpringForce().setStiffness(150).setDampingRatio(.86f));
        for (int i = 0; i < 4; i++) {
            final int index = i; tabs[i] = new Tab(c, i); tabs[i].setId(IDS[i]);
            tabs[i].setContentDescription(c.getString(LABELS[i]));
            tabs[i].setOnClickListener(v -> { if (listener == null || listener.onItemSelected(IDS[index])) setSelectedItemId(IDS[index], true); });
            addView(tabs[i]);
        }
    }
    public void setOnItemSelectedListener(@Nullable OnItemSelectedListener l) { listener = l; }
    public int getSelectedItemId() { return IDS[selected]; }
    public void setSelectedItemId(int id) { setSelectedItemId(id, true); }
    public void setSelectedItemId(int id, boolean animate) {
        int next = -1; for (int i = 0; i < 4; i++) if (IDS[i] == id) next = i;
        if (next < 0 || next == selected) return;
        selected = next; if (animator != null) animator.cancel(); System.arraycopy(weights, 0, start, 0, 4);
        if (animate && FoodyMotion.enabled(getContext()) && isAttachedToWindow() && getWidth() > 0) {
            // Retargeting preserves the current position and spring velocity even for rapid taps.
            headSpring.animateToFinalPosition(center(selected)); tailSpring.animateToFinalPosition(center(selected));
            animator = ValueAnimator.ofFloat(0, 1); animator.setDuration(230);
            animator.setInterpolator(new PathInterpolator(.2f, 0, 0, 1));
            animator.addUpdateListener(a -> {
                float p = (float) a.getAnimatedValue();
                for (int i = 0; i < 4; i++) { weights[i] = start[i] + ((i == selected ? 1 : 0) - start[i]) * p; tabs[i].invalidate(); }
            }); animator.start();
        } else finishMotion();
        for (int i = 0; i < 4; i++) tabs[i].setSelected(i == selected);
        invalidate();
    }
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(resolveSize((int) dp(360), w), resolveSize((int) dp(88), h));
        for (Tab tab : tabs) tab.measure(MeasureSpec.makeMeasureSpec(Math.max(1, (getMeasuredWidth() - (int) dp(12)) / 4), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(getMeasuredHeight(), MeasureSpec.EXACTLY));
    }
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float slot = (getWidth() - dp(12)) / 4;
        for (int i = 0; i < 4; i++) tabs[i].layout(Math.round(dp(6) + slot * i), 0, Math.round(dp(6) + slot * (i + 1)), getHeight());
        if (changed) finishMotion();
    }
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        surface.setShader(new LinearGradient(0, 0, 0, h, getContext().getColor(R.color.foody_surface), getContext().getColor(R.color.foody_background), Shader.TileMode.CLAMP));
    }
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (GlassBackdrop.capturing) return;
        buildSurface();
        c.save();
        c.clipPath(glassClip); backdrop.draw(c); c.restore();
        surface.setAlpha(android.os.Build.VERSION.SDK_INT >= 31 ? 88 : 220);
        c.drawPath(glassClip, surface);
        edge.setAlpha(160); c.drawPath(glassClip, edge);

        float d = Math.abs(headX - tailX), stretch = Math.min(1, d / Math.max(1, getWidth() / 3f));
        float remaining = Math.abs(center(selected) - headX), y = dp(33);
        float rh = dp(22) * (1 - .08f * stretch + .055f * (float) Math.sin(Math.min(1, remaining / dp(45)) * Math.PI));
        float rt = dp(22) * (1 - .78f * stretch);
        if (d > dp(.5f)) {
            float sign = headX >= tailX ? 1 : -1, x1 = tailX + sign * rt * .42f, x2 = headX - sign * rh * .42f;
            float y1 = rt * .9f, y2 = rh * .9f, handle = d * .42f;
            float neck = Math.min(y1, y2) * .65f * Math.min(1, d / dp(70));
            bridge.rewind(); bridge.moveTo(x1, y - y1);
            bridge.cubicTo(x1 + sign * handle, y - y1 + neck, x2 - sign * handle, y - y2 + neck, x2, y - y2);
            bridge.lineTo(x2, y + y2);
            bridge.cubicTo(x2 - sign * handle, y + y2 - neck, x1 + sign * handle, y + y1 - neck, x1, y + y1);
            bridge.close(); c.drawPath(bridge, liquid);
        }
        c.drawCircle(tailX, y, rt, liquid); c.drawCircle(headX, y, rh, liquid);
        edge.setColor(getContext().getColor(R.color.foody_ink)); edge.setAlpha(45);
        c.drawArc(headX - rh + dp(2), y - rh + dp(2), headX + rh - dp(2), y + rh - dp(2), 210, 105, false, edge);
        edge.setColor(getContext().getColor(R.color.foody_line));
    }
    // One continuous contour; the same head/tail coordinates drive droplet and Gaussian bulge.
    private void buildSurface() {
        float left = dp(1), right = getWidth() - dp(1), top = dp(10), bottom = getHeight() - dp(10);
        float radius = (bottom - top) / 2;
        float startX = left + radius, endX = right - radius;
        glassClip.rewind(); glassClip.moveTo(startX, top - bulge(startX));
        for (float x = startX + dp(3); x < endX; x += dp(3)) glassClip.lineTo(x, top - bulge(x));
        glassClip.lineTo(endX, top - bulge(endX));
        glassClip.cubicTo(right, top, right, bottom, endX, bottom + bulge(endX));
        for (float x = endX - dp(3); x > startX; x -= dp(3)) glassClip.lineTo(x, bottom + bulge(x));
        glassClip.lineTo(startX, bottom + bulge(startX));
        glassClip.cubicTo(left, bottom, left, top, startX, top - bulge(startX)); glassClip.close();
    }
    private float bulge(float x) {
        float distance = (x - headX) / dp(30);
        float speed = Math.min(1, Math.abs(headX - tailX) / dp(60));
        return dp(3 + 4 * speed) * (float) Math.exp(-.5f * distance * distance);
    }
    @Override public void draw(Canvas c) { if (!GlassBackdrop.capturing) super.draw(c); }
    private float center(int i) { return dp(6) + (getWidth() - dp(12)) * (i + .5f) / 4; }
    private float dp(float x) { return x * getResources().getDisplayMetrics().density; }
    private void finishMotion() {
        headSpring.cancel(); tailSpring.cancel(); if (animator != null) animator.cancel();
        headX = tailX = center(selected);
        for (int i = 0; i < 4; i++) { weights[i] = i == selected ? 1 : 0; if (tabs[i] != null) tabs[i].invalidate(); }
        invalidate();
    }
    protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility); if (headSpring != null && visibility != VISIBLE) finishMotion();
    }
    protected void onAttachedToWindow() { super.onAttachedToWindow(); backdrop.attach(); }
    protected void onDetachedFromWindow() { backdrop.detach(); finishMotion(); super.onDetachedFromWindow(); }
    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (headSpring != null && visibility != VISIBLE) finishMotion();
    }
    private final class Tab extends View {
        final int index; final Drawable mutedIcon, activeIcon; final Paint text = new Paint(3); final String label;
        final SpringAnimation pressX, pressY;
        Tab(Context c, int index) {
            super(c); this.index = index; label = c.getString(LABELS[index]);
            mutedIcon = ContextCompat.getDrawable(c, ICONS[index]).mutate(); activeIcon = ContextCompat.getDrawable(c, ICONS[index]).mutate();
            mutedIcon.setTint(c.getColor(R.color.foody_muted)); activeIcon.setTint(c.getColor(R.color.foody_primary));
            text.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(getContext(), R.font.lora_bold)); text.setTextAlign(Paint.Align.CENTER); text.setColor(c.getColor(R.color.foody_ink));
            setClickable(true); setFocusable(true); setSelected(index == selected);
            pressX = new SpringAnimation(this, SpringAnimation.SCALE_X).setSpring(new SpringForce(1).setStiffness(500).setDampingRatio(.65f));
            pressY = new SpringAnimation(this, SpringAnimation.SCALE_Y).setSpring(new SpringForce(1).setStiffness(500).setDampingRatio(.65f));
        }
        protected void onDraw(Canvas c) {
            float a = weights[index], size = dp(24), cx = getWidth() / 2f, cy = dp(39) - dp(7) * a;
            c.save(); c.translate(cx, cy); c.scale(1 + a * .08f, 1 + a * .08f);
            mutedIcon.setBounds((int) (-size / 2), (int) (-size / 2), (int) (size / 2), (int) (size / 2)); activeIcon.setBounds(mutedIcon.getBounds());
            mutedIcon.setAlpha(Math.round(255 * (1 - a))); activeIcon.setAlpha(Math.round(255 * a)); mutedIcon.draw(c); activeIcon.draw(c); c.restore();
            if (a > .001f) {
                text.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity); text.setAlpha(Math.round(255 * a));
                c.save(); c.translate(cx, getHeight() - dp(18)); c.scale(.65f + .35f * a, 1); c.drawText(label, 0, 0, text); c.restore();
            }
        }
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN && FoodyMotion.enabled(getContext())) { pressX.cancel(); pressY.cancel(); animate().scaleX(.92f).scaleY(.92f).setDuration(110).start(); }
            if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                animate().cancel(); if (FoodyMotion.enabled(getContext())) { pressX.animateToFinalPosition(1); pressY.animateToFinalPosition(1); }
                else { setScaleX(1); setScaleY(1); }
            }
            return super.onTouchEvent(e);
        }
        public boolean performClick() { return super.performClick(); }
        protected void onDetachedFromWindow() { pressX.cancel(); pressY.cancel(); animate().cancel(); super.onDetachedFromWindow(); }
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
            super.onInitializeAccessibilityNodeInfo(i); i.setClassName(Button.class.getName()); i.setSelected(index == selected);
            i.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(0, 1, index, 1, false, index == selected));
        }
    }
}
