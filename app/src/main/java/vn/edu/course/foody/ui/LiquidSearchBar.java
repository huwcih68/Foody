package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsAnimationCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import java.util.Collections;
import java.util.List;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.ContributionPhotos;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantSummary;

/** Native input and results stay crisp. Only the optical contour unfolds under them. */
public final class LiquidSearchBar extends FrameLayout {
    private static final int MAX_MATCHES = 3;
    private final GlassBackdrop backdrop = new GlassBackdrop(this);
    private final RectF surface = new RectF();
    private final Path clip = new Path();
    private final float density = getResources().getDisplayMetrics().density;
    private final SpringAnimation focusSpring = spring(370, .8f);
    private final SpringAnimation dropSpring = spring(490, .72f);
    private final SpringAnimation panelSpring = spring(545, .95f);
    private float focus, drop, panel, ime, lightX = .2f, lightY = .2f;
    private boolean showingDrop, showingPanel, keyboardVisible;
    private View clear;
    private EditText input;
    private LinearLayout suggestions;
    private List<RestaurantSummary> matches = Collections.emptyList();
    private RestaurantAdapter.Selection selection;

    public LiquidSearchBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        focusSpring.addUpdateListener((a, value, velocity) -> {
            focus = value;
            invalidate();
        });
        dropSpring.addUpdateListener((a, value, velocity) -> setDrop(value));
        panelSpring.addUpdateListener((a, value, velocity) -> {
            panel = value;
            invalidate();
        });
        panelSpring.addEndListener((a, cancelled, value, velocity) -> {
            if (!cancelled && !showingPanel) suggestions.setVisibility(GONE);
        });
    }

    private static SpringAnimation spring(float stiffness, float damping) {
        return new SpringAnimation(new FloatValueHolder())
                .setMinimumVisibleChange(.003f)
                .setSpring(new SpringForce().setStiffness(stiffness).setDampingRatio(damping));
    }

    @Override protected void onFinishInflate() {
        super.onFinishInflate();
        View lens = findViewById(R.id.searchLens);
        input = findViewById(R.id.search);
        if (input == null) input = findViewById(R.id.mapSearch);
        clear = findViewById(R.id.searchClear);
        suggestions = findViewById(R.id.searchSuggestions);
        suggestions.setVisibility(GONE);
        lens.setOnClickListener(v -> {
            input.requestFocus();
            keyboard(true);
            updatePanel();
        });
        FoodyMotion.press(lens);
        clear.setOnClickListener(v -> {
            input.getText().clear();
            input.requestFocus();
            keyboard(true);
        });
        input.setOnFocusChangeListener((v, focused) -> {
            if (focused) retainingSuggestions = false;
            if (motion()) {
                if (!focusSpring.isRunning()) focusSpring.setStartValue(focus);
                focusSpring.animateToFinalPosition(focused ? 1 : 0);
            } else {
                focusSpring.cancel();
                focus = focused ? 1 : 0;
                invalidate();
            }
            updatePanel();
        });
        input.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH && action != EditorInfo.IME_ACTION_DONE) return false;
            dismiss();
            return true;
        });
        ViewCompat.setOnApplyWindowInsetsListener(this, (v, insets) -> {
            boolean visible = insets.isVisible(WindowInsetsCompat.Type.ime());
            if (keyboardVisible != visible) {
                if (!visible) input.clearFocus();
                keyboardVisible = visible;
                ime = visible ? 1 : 0;
                invalidate();
            }
            return insets;
        });
        ViewCompat.setWindowInsetsAnimationCallback(this, new WindowInsetsAnimationCompat.Callback(
                WindowInsetsAnimationCompat.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
            @NonNull @Override public WindowInsetsCompat onProgress(@NonNull WindowInsetsCompat insets,
                    @NonNull List<WindowInsetsAnimationCompat> animations) {
                for (WindowInsetsAnimationCompat animation : animations) {
                    if ((animation.getTypeMask() & WindowInsetsCompat.Type.ime()) == 0) continue;
                    float p = animation.getInterpolatedFraction();
                    ime = keyboardVisible ? p : 1 - p;
                    invalidate();
                }
                return insets;
            }
        });
    }

    private boolean retainingSuggestions;

    void retainSuggestions() { retainingSuggestions = showingPanel; }

    void dismiss() {
        retainingSuggestions = false;
        updatePanel();
        input.clearFocus();
        keyboard(false);
    }

    private void keyboard(boolean show) {
        WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(input);
        if (controller == null) return;
        if (show) controller.show(WindowInsetsCompat.Type.ime());
        else controller.hide(WindowInsetsCompat.Type.ime());
    }

    void setMatches(List<RestaurantSummary> items, RestaurantAdapter.Selection listener) {
        matches = items;
        selection = listener;
        updatePanel();
    }

    void updateClearButton() {
        boolean target = input.length() > 0;
        if (showingDrop == target) return;
        showingDrop = target;
        clear.setEnabled(target);
        if (motion()) {
            if (!dropSpring.isRunning()) dropSpring.setStartValue(drop);
            dropSpring.animateToFinalPosition(target ? 1 : 0);
        } else {
            dropSpring.cancel();
            setDrop(target ? 1 : 0);
        }
    }

    private void setDrop(float value) {
        drop = value;
        clear.setVisibility(value > .005f ? VISIBLE : INVISIBLE);
        clear.setTranslationX(-density * 18 * (1 - value));
        clear.setAlpha(Math.min(1, Math.max(0, value * 1.4f)));
        clear.setScaleX(.45f + .55f * value);
        clear.setScaleY(.45f + .55f * value);
        invalidate();
    }

    private void updatePanel() {
        boolean open = (input.hasFocus() || retainingSuggestions) && input.length() != 0 && !matches.isEmpty();
        if (open) {
            int count = Math.min(MAX_MATCHES, matches.size());
            for (int i = 0; i < count; i++) {
                if (suggestions.getChildCount() <= i) {
                    LayoutInflater.from(getContext()).inflate(R.layout.item_search_suggestion, suggestions, true);
                }
                bindMatch(suggestions.getChildAt(i), matches.get(i).restaurant);
            }
            for (int i = count; i < suggestions.getChildCount(); i++) suggestions.getChildAt(i).setVisibility(GONE);
            suggestions.setVisibility(VISIBLE);
        }
        if (showingPanel == open) return;
        showingPanel = open;
        suggestions.setImportantForAccessibility(open ? IMPORTANT_FOR_ACCESSIBILITY_AUTO
                : IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        if (motion()) {
            if (!panelSpring.isRunning()) panelSpring.setStartValue(panel);
            panelSpring.getSpring().setStiffness(open ? 545 : 760);
            panelSpring.animateToFinalPosition(open ? 1 : 0);
        } else {
            panelSpring.cancel();
            panel = open ? 1 : 0;
            if (!open) suggestions.setVisibility(GONE);
            invalidate();
        }
    }

    private void bindMatch(View row, Restaurant place) {
        row.setVisibility(VISIBLE);
        if (row.getTag() == place) return;
        row.setTag(place);
        ImageView image = row.findViewById(R.id.suggestionImage);
        image.setClipToOutline(true);
        image.setTag(R.id.restaurantPhotoId, place.id);
        int resource = RestaurantPresentation.photo(place.id);
        if (!place.coverPhoto.isEmpty()) ContributionPhotos.load(image, place.coverPhoto, 180);
        else if (resource != 0) RestaurantPhotos.load(image, resource);
        else {
            image.setTag(null);
            image.setImageDrawable(null);
        }
        image.setVisibility(resource == 0 && place.coverPhoto.isEmpty() ? GONE : VISIBLE);
        ((TextView) row.findViewById(R.id.suggestionName)).setText(place.name);
        ((TextView) row.findViewById(R.id.suggestionAddress)).setText(place.address);
        row.setOnClickListener(v -> {
            if (showingPanel && selection != null) selection.open(place, image);
        });
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (event.getY() > surface.bottom && surface.bottom > 0) return false;
            lightX = event.getX() / Math.max(1, getWidth());
            lightY = event.getY() / Math.max(1, getHeight());
            invalidate();
        }
        if (super.dispatchTouchEvent(event)) return true;
        // An empty field includes the space reserved for the clear button.
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && event.getY() < getChildAt(0).getHeight()) {
            input.requestFocus();
            keyboard(true);
            return true;
        }
        return false;
    }

    @Override public void draw(Canvas canvas) {
        if (GlassBackdrop.capturing) return;
        float barHeight = getChildAt(0).getHeight();
        float emphasis = Math.min(1, .65f * focus + .35f * ime);
        float inset = density * 2 * (1 - emphasis);
        // A clear button separates from the field, then rejoins the expanded result pane.
        float gap = Math.max(0, drop) * (1 - panel) * 56 * density;
        float bottom = barHeight + (getHeight() - barHeight) * panel - inset;
        surface.set(inset, inset, getWidth() - inset - gap, bottom);
        float radius = barHeight / 2f - inset;
        backdrop.draw(canvas, surface, radius, panel > .05f ? GlassBackdrop.Material.CARD
                : GlassBackdrop.Material.FIELD, lightX, lightY, emphasis);
        super.draw(canvas);
    }

    @Override protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        if (child != suggestions) return super.drawChild(canvas, child, drawingTime);
        if (panel <= 0) return false;
        clip.rewind();
        clip.addRoundRect(surface, density * 26, density * 26, Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(clip);
        boolean more = super.drawChild(canvas, child, drawingTime);
        canvas.restoreToCount(save);
        return more;
    }

    private boolean motion() { return isLaidOut() && isAttachedToWindow() && FoodyMotion.enabled(getContext()); }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        backdrop.attach();
    }

    @Override protected void onDetachedFromWindow() {
        focusSpring.cancel();
        panelSpring.cancel();
        dropSpring.cancel();
        backdrop.detach();
        super.onDetachedFromWindow();
    }
}
