package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.MotionEvent;
import androidx.appcompat.widget.AppCompatImageButton;

/** The backdrop and press response are shared with text buttons. Icons stay on the sharp layer. */
public class GlassImageButton extends AppCompatImageButton {
    private final GlassPress press = new GlassPress(this);

    public GlassImageButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackground(null);
        setScaleType(ScaleType.CENTER_INSIDE);
        int padding = Math.round(12 * getResources().getDisplayMetrics().density);
        setPadding(padding, padding, padding, padding);
    }

    @Override public void draw(Canvas canvas) {
        if (GlassBackdrop.capturing) return;
        press.begin(canvas, false, pulse());
        super.draw(canvas);
        canvas.restore();
    }

    float pulse() { return 0; }
    final void resetPress() { press.reset(); }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        press.touch(event);
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        press.attach();
    }

    @Override protected void onDetachedFromWindow() {
        press.detach();
        super.onDetachedFromWindow();
    }
}
