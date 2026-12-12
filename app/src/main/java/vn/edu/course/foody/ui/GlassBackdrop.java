package vn.edu.course.foody.ui;

import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import vn.edu.course.foody.R;

/** Live sibling capture. Only the background passes through the GPU optical pipeline. */
final class GlassBackdrop implements ViewTreeObserver.OnPreDrawListener {
    static boolean capturing;
    // All glass controls sample one scene per frame, instead of redrawing the entire
    // fragment separately for every favorite button and navigation surface.
    private static java.lang.ref.WeakReference<View> sceneSource = new java.lang.ref.WeakReference<>(null);
    private static Bitmap sceneBitmap;
    private static Canvas sceneCanvas;
    private static long sceneTime;
    private final View glass;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private final RectF sceneBounds = new RectF();
    private final Rect visibleBounds = new Rect();
    private final int[] sourcePosition = new int[2], glassPosition = new int[2];
    private Bitmap bitmap;
    private Canvas capture;
    private RenderNode node;
    private int nodeWidth, nodeHeight;
    private long lastCapture;
    GlassBackdrop(View glass) { this.glass = glass; }
    void attach() { glass.getViewTreeObserver().addOnPreDrawListener(this); }
    void detach() {
        if (glass.getViewTreeObserver().isAlive()) glass.getViewTreeObserver().removeOnPreDrawListener(this);
        if (Build.VERSION.SDK_INT >= 29 && node != null) node.discardDisplayList();
        bitmap = null; capture = null; node = null;
    }
    public boolean onPreDraw() {
        long now = android.os.SystemClock.uptimeMillis();
        if (capturing || !glass.isShown() || now - lastCapture < 33 || glass.getWidth() == 0
                || !glass.getGlobalVisibleRect(visibleBounds)) return true;
        View source = glass.getRootView().findViewById(R.id.main);
        if (source == null || source == glass || source.getWidth() == 0 || source.getHeight() == 0) return true;
        int sceneWidth = Math.max(1, source.getWidth() / 6);
        int sceneHeight = Math.max(1, source.getHeight() / 6);
        boolean resized = sceneBitmap == null || sceneBitmap.getWidth() != sceneWidth
                || sceneBitmap.getHeight() != sceneHeight;
        if (resized) {
            sceneBitmap = Bitmap.createBitmap(sceneWidth, sceneHeight, Bitmap.Config.ARGB_8888);
            sceneCanvas = new Canvas(sceneBitmap);
        }
        if (resized || sceneSource.get() != source || now - sceneTime >= 33) {
            sceneBitmap.eraseColor(Color.TRANSPARENT);
            sceneCanvas.save();
            sceneCanvas.scale(sceneWidth / (float) source.getWidth(), sceneHeight / (float) source.getHeight());
            capturing = true;
            try { source.draw(sceneCanvas); }
            finally { capturing = false; sceneCanvas.restore(); }
            sceneTime = now;
            sceneSource = new java.lang.ref.WeakReference<>(source);
        }
        lastCapture = now;
        int w = Math.max(1, glass.getWidth() / 6), h = Math.max(1, glass.getHeight() / 6);
        if (bitmap == null || bitmap.getWidth() != w || bitmap.getHeight() != h) {
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); capture = new Canvas(bitmap);
        }
        source.getLocationInWindow(sourcePosition); glass.getLocationInWindow(glassPosition);
        bitmap.eraseColor(Color.TRANSPARENT);
        capture.save(); capture.scale(w / (float) glass.getWidth(), h / (float) glass.getHeight());
        capture.translate(sourcePosition[0] - glassPosition[0], sourcePosition[1] - glassPosition[1]);
        capture.clipRect(glassPosition[0]-sourcePosition[0],glassPosition[1]-sourcePosition[1],glassPosition[0]-sourcePosition[0]+glass.getWidth(),glassPosition[1]-sourcePosition[1]+glass.getHeight());
        sceneBounds.set(0, 0, source.getWidth(), source.getHeight());
        capture.drawBitmap(sceneBitmap, null, sceneBounds, paint);
        capture.restore();
        if (Build.VERSION.SDK_INT >= 31) record();
        // No self-scheduling invalidation: scrolling and interaction drive captures.
        return true;
    }
    @androidx.annotation.RequiresApi(31)
    private void record() {
        if (node != null && (nodeWidth != glass.getWidth() || nodeHeight != glass.getHeight())) {
            node.discardDisplayList();node=null;
        }
        if (node == null) {
            nodeWidth=glass.getWidth();nodeHeight=glass.getHeight();
            node = new RenderNode("Foody optical backdrop");
            RenderEffect blur = RenderEffect.createBlurEffect(12, 12, Shader.TileMode.CLAMP);
            if (Build.VERSION.SDK_INT >= 33) {
                RuntimeShader lens = new RuntimeShader("uniform shader content; uniform float2 size; half4 main(float2 p) { float2 uv = p / size; float2 edge = pow(abs(uv - 0.5) * 2.0, float2(6.0)); float2 offset = (uv - 0.5) * edge * 5.0; return content.eval(clamp(p + offset, float2(0.0), size)); }");
                lens.setFloatUniform("size", glass.getWidth(), glass.getHeight());
                node.setRenderEffect(RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(lens, "content"), blur));
            } else node.setRenderEffect(blur);
        }
        node.setPosition(0, 0, glass.getWidth(), glass.getHeight());
        Canvas c = node.beginRecording(); destination.set(0, 0, glass.getWidth(), glass.getHeight());
        c.drawBitmap(bitmap, null, destination, paint); node.endRecording();
    }
    void draw(Canvas canvas) {
        if (capturing || bitmap == null) return;
        if (Build.VERSION.SDK_INT >= 31 && canvas.isHardwareAccelerated() && node != null) canvas.drawRenderNode(node);
        else { destination.set(0, 0, glass.getWidth(), glass.getHeight()); paint.setAlpha(130); canvas.drawBitmap(bitmap, null, destination, paint); }
    }
}
