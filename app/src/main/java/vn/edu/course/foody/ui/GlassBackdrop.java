package vn.edu.course.foody.ui;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewTreeObserver;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import vn.edu.course.foody.R;

/** One reduced, glass-free scene per content host. The foreground never enters the optics. */
final class GlassBackdrop implements ViewTreeObserver.OnPreDrawListener {
    static final float SHADOW_ALPHA = .26f, SHADOW_DP = 2.5f;
    private static final float BORDER_ALPHA = .40f, HIGHLIGHT_ALPHA = .75f;
    private static final float LIGHT_GLINT = 1f, DARK_GLINT = .78f;
    enum Material {
        // tint, refraction in dp, diffusion in dp, central zoom
        BAR(.42f, 10, 3.4f, 1.008f), LENS(.58f, 13, 1.5f, 1.055f),
        BUTTON(.39f, 8, 1.3f, 1.055f), FIELD(.51f, 8, 2.6f, 1.012f),
        CARD(.69f, 10, 3.8f, 1.004f), CHIP(.54f, 6, 1.6f, 1.025f);

        final float frost, bend, blur, zoom;
        Material(float frost, float bend, float blur, float zoom) {
            this.frost = frost;
            this.bend = bend;
            this.blur = blur;
            this.zoom = zoom;
        }
    }

    // All view tree callbacks, including nested software draws, run on the main thread.
    static boolean capturing, refreshing;
    private final View view;
    private final float density;
    private final int paper, selected;
    private final boolean dark;
    private final Rect visible = new Rect();
    private final Rect sampled = new Rect();
    private final int[] location = new int[2];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix = new Matrix();
    private final RectF inner = new RectF();
    private final Path mask = new Path();
    private Scene scene;
    private long revision = -1;
    private int x, y;
    private Optics optics;
    private Frost frost;
    private boolean attached;

    GlassBackdrop(View view) {
        this.view = view;
        density = view.getResources().getDisplayMetrics().density;
        dark = (view.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        paper = view.getContext().getColor(R.color.foody_surface);
        selected = view.getContext().getColor(R.color.glass_selection);
    }

    /** A null frame deliberately means transparent live map underneath, never the last camera. */
    static void setExternalScene(View root, @Nullable Bitmap image) {
        Scene scene = (Scene) root.getTag(R.id.glass_external);
        if (scene == null) {
            scene = new Scene(root, true);
            root.setTag(R.id.glass_external, scene);
        }
        scene.setImage(image);
        root.invalidate();
    }

    void contentChanged() {
        if (scene != null && !scene.external) scene.dirty = true;
    }

    void attach() {
        if (attached) return;
        attached = true;
        view.setTag(R.id.glass_surface, Boolean.TRUE);
        bindScene(resolve());
        view.getViewTreeObserver().addOnPreDrawListener(this);
    }

    void detach() {
        if (!attached) return;
        attached = false;
        view.setTag(R.id.glass_surface, null);
        if (view.getViewTreeObserver().isAlive()) view.getViewTreeObserver().removeOnPreDrawListener(this);
        if (Build.VERSION.SDK_INT >= 31 && frost != null) frost.release();
        paint.setShader(null);
        frost = null;
        optics = null;
        releaseScene();
    }

    private void bindScene(@Nullable Scene next) {
        if (scene == next) return;
        releaseScene();
        scene = next;
        if (scene != null) {
            scene.clients.add(this);
            scene.dirty = true;
        }
    }

    private void releaseScene() {
        sampled.setEmpty();
        if (scene != null && scene.clients.remove(this) && scene.clients.isEmpty() && !scene.external) {
            scene.source.setTag(R.id.glass_scene, null);
            scene.stop();
        }
        scene = null;
        revision = -1;
    }

    private Scene resolve() {
        for (ViewParent p = view.getParent(); p instanceof View; p = p.getParent()) {
            Object ext = ((View) p).getTag(R.id.glass_external);
            if (ext != null) return (Scene) ext;
        }
        if (scene != null && !scene.external) return scene;
        View source = view.getRootView().findViewById(R.id.main);
        // A Material dialog lives in its own window. Sample the activity behind that window.
        if (source == null) {
            Context context = view.getContext();
            while (context instanceof ContextWrapper && !(context instanceof Activity)) {
                context = ((ContextWrapper) context).getBaseContext();
            }
            if (context instanceof Activity) source = ((Activity) context).findViewById(R.id.main);
        }
        if (source == null || source == view) return null;
        Scene shared = (Scene) source.getTag(R.id.glass_scene);
        if (shared == null) {
            shared = new Scene(source, false);
            source.setTag(R.id.glass_scene, shared);
        }
        return shared;
    }

    @Override public boolean onPreDraw() {
        if (capturing || view.getWindowVisibility() != View.VISIBLE || !view.isShown()
                || !view.getGlobalVisibleRect(visible)) return true;
        bindScene(resolve());
        if (scene == null || scene.source.getWidth() == 0 || scene.source.getHeight() == 0) return true;
        scene.source.getLocationOnScreen(scene.location);
        view.getLocationOnScreen(location);
        int left = location[0] - scene.location[0], top = location[1] - scene.location[1];
        if (!scene.external && !sampled.contains(left, top, left + view.getWidth(), top + view.getHeight())) {
            scene.dirty = true;
        }
        scene.refresh();
        if (revision != scene.version || left != x || top != y) {
            revision = scene.version;
            x = left;
            y = top;
            if (Build.VERSION.SDK_INT >= 33 && optics == null && scene.image != null) {
                optics = new Optics(view);
            }
            if (scene.image == null) {
                if (Build.VERSION.SDK_INT >= 33 && optics != null) optics.clear();
                if (Build.VERSION.SDK_INT >= 31 && frost != null) frost.release();
            }
            // Invalidate the cached foreground display list without dirtying the source again.
            refreshing = true;
            try { view.invalidate(); }
            finally { refreshing = false; }
        }
        return true;
    }

    void draw(Canvas canvas, RectF bounds, float radius, Material kind, float lightX, float lightY,
              float energy) {
        draw(canvas, bounds, radius, kind, lightX, lightY, energy, 0);
    }

    void draw(Canvas canvas, RectF bounds, float radius, Material kind, float lightX, float lightY,
              float energy, float trail) {
        if (capturing || bounds.isEmpty()) return;
        float r = Math.min(radius, Math.min(bounds.width(), bounds.height()) * .5f);
        int color = kind == Material.LENS || kind == Material.CHIP ? selected : paper;
        energy = Math.max(0, Math.min(1, energy));
        float zoom = kind.zoom + (kind == Material.LENS ? .055f : .014f) * energy;
        boolean sampled = scene != null && scene.image != null && !scene.image.isRecycled();
        if (sampled && Build.VERSION.SDK_INT >= 33 && canvas.isHardwareAccelerated() && optics != null) {
            optics.render(canvas, paint, bounds, r, kind, scene, x, y, density, dark, color,
                    zoom, lightX, lightY, energy, trail);
            return;
        }
        if (sampled) {
            mask.rewind();
            mask.addRoundRect(bounds, r, r, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(mask);
            if (Build.VERSION.SDK_INT >= 31 && canvas.isHardwareAccelerated()) {
                if (frost == null) frost = new Frost(density);
                frost.render(canvas, scene, view, x, y, bounds, r, zoom);
            } else {
                scene.matrix(matrix, x, y);
                matrix.postScale(zoom, zoom, bounds.centerX(), bounds.centerY());
                paint.setColor(Color.WHITE);
                canvas.drawBitmap(scene.image, matrix, paint);
            }
            canvas.restore();
        }
        paint.setColor(color);
        paint.setAlpha(Math.round(255 * (sampled ? kind.frost + .08f : Math.min(.9f, kind.frost + .24f))));
        canvas.drawRoundRect(bounds, r, r, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        inner.set(bounds);
        inner.inset(.6f * density, .6f * density);
        paint.setColor(Color.WHITE);
        paint.setAlpha(Math.round(255 * BORDER_ALPHA));
        canvas.drawRoundRect(inner, r, r, paint);
        paint.setAlpha(Math.round(255 * HIGHLIGHT_ALPHA));
        float diameter = Math.min(inner.width(), inner.height());
        float start = lightX < .5f ? 180 : 270;
        if (lightY > .5f) start = lightX < .5f ? 90 : 0;
        if (lightX < .5f) inner.right = inner.left + diameter;
        else inner.left = inner.right - diameter;
        canvas.drawArc(inner, start + 6, 68 + 10 * energy, false, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private static final class Scene implements ViewTreeObserver.OnScrollChangedListener,
            ViewTreeObserver.OnGlobalLayoutListener {
        final View source;
        final boolean external;
        final int[] location = new int[2];
        final LiquidSceneLayout host;
        final int background;
        final java.util.ArrayList<GlassBackdrop> clients = new java.util.ArrayList<>();
        final Path regions = new Path();
        long version, lastRevision = -1;
        boolean dirty = true;
        Bitmap image;
        Canvas target;
        BitmapShader texture;

        Scene(View source, boolean external) {
            this.source = source;
            this.external = external;
            background = source.getContext().getColor(R.color.foody_background);
            host = source.getParent() instanceof LiquidSceneLayout ? (LiquidSceneLayout) source.getParent() : null;
            if (!external) {
                source.getViewTreeObserver().addOnScrollChangedListener(this);
                source.getViewTreeObserver().addOnGlobalLayoutListener(this);
            }
        }

        @Override public void onScrollChanged() { dirty = true; }
        @Override public void onGlobalLayout() { dirty = true; }

        void stop() {
            ViewTreeObserver observer = source.getViewTreeObserver();
            if (observer.isAlive()) {
                observer.removeOnScrollChangedListener(this);
                observer.removeOnGlobalLayoutListener(this);
            }
            target = null;
            setImage(null);
        }

        void setImage(@Nullable Bitmap bitmap) {
            image = bitmap;
            texture = bitmap == null ? null : sampler(bitmap);
            version++;
        }

        private BitmapShader sampler(Bitmap bitmap) {
            BitmapShader shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            if (Build.VERSION.SDK_INT >= 33) shader.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
            return shader;
        }

        void matrix(Matrix matrix, int x, int y) {
            matrix.setScale(source.getWidth() / (float) image.getWidth(), source.getHeight() / (float) image.getHeight());
            matrix.postTranslate(-x, -y);
        }

        void refresh() {
            // The moving image is a sibling above this scene. Repainting both fragment
            // hierarchies to sample their changing opacity would capture neither endpoint.
            if (external || (image != null && host != null && host.hasMovingPhoto())) return;
            long current = host == null ? 0 : host.revision();
            if (!dirty && current == lastRevision) return;
            int w = source.getWidth(), h = source.getHeight();
            float scale = Math.min(1f / Math.max(2f, source.getResources().getDisplayMetrics().density * 1.6f),
                    (float) Math.sqrt(260000f / ((float) w * h)));
            int sw = Math.max(1, Math.round(w * scale)), sh = Math.max(1, Math.round(h * scale));
            if (image == null || image.getWidth() != sw || image.getHeight() != sh) {
                setImage(Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888));
                target = new Canvas(image);
            }
            dirty = false;
            lastRevision = current;
            // One traversal paints the union of visible controls and a guard band for
            // filter taps and small transforms. Offscreen rows add no capture area.
            regions.rewind();
            for (int i = 0; i < clients.size(); i++) {
                GlassBackdrop client = clients.get(i);
                View v = client.view;
                if (v.getWindowVisibility() != View.VISIBLE || !v.isShown()
                        || !v.getGlobalVisibleRect(client.visible)) {
                    client.sampled.setEmpty();
                    continue;
                }
                v.getLocationOnScreen(client.location);
                int pad = Math.round(12 * client.density);
                int x = client.location[0] - location[0], y = client.location[1] - location[1];
                client.sampled.set(x - pad, y - pad, x + v.getWidth() + pad, y + v.getHeight() + pad);
                regions.addRect(client.sampled.left, client.sampled.top, client.sampled.right,
                        client.sampled.bottom, Path.Direction.CW);
            }
            target.save();
            target.scale(sw / (float) w, sh / (float) h);
            target.clipPath(regions);
            target.drawColor(background);
            capturing = true;
            try {
                source.draw(target);
            } finally {
                capturing = false;
                target.restore();
            }
            version++;
        }
    }

    @RequiresApi(33)
    private static final class Optics {
        private static String program;
        private static final Shader EMPTY = new LinearGradient(0, 0, 1, 0,
                Color.TRANSPARENT, Color.TRANSPARENT, Shader.TileMode.CLAMP);
        private final RuntimeShader shader;

        Optics(View owner) {
            if (program == null) {
                try (java.io.InputStream in = owner.getResources().openRawResource(R.raw.liquid_glass);
                     java.util.Scanner scanner = new java.util.Scanner(in, "UTF-8")) {
                    program = scanner.useDelimiter("\\A").next();
                } catch (java.io.IOException error) {
                    throw new IllegalStateException(error);
                }
            }
            shader = new RuntimeShader(program);
        }

        void clear() { shader.setInputShader("scene", EMPTY); }

        void render(Canvas canvas, Paint paint, RectF box, float radius, Material material,
                    Scene source, int x, int y, float density, boolean dark, int tint, float zoom,
                    float lightX, float lightY, float energy, float trail) {
            shader.setFloatUniform("trail", trail);
            shader.setInputShader("scene", source.texture);
            shader.setFloatUniform("mapping", x, y, source.image.getWidth() / (float) source.source.getWidth(),
                    source.image.getHeight() / (float) source.source.getHeight());
            shader.setFloatUniform("box", box.centerX(), box.centerY(), box.width() / 2, box.height() / 2);
            float band = Math.max(1, Math.min(14 * density, Math.min(box.width(), box.height()) * .26f));
            shader.setFloatUniform("optical", radius, band, Math.min(material.bend * density, band), zoom);
            shader.setFloatUniform("light", lightX, lightY, energy, density);
            shader.setFloatUniform("tint", Color.red(tint) / 255f, Color.green(tint) / 255f,
                    Color.blue(tint) / 255f, material.frost);
            shader.setFloatUniform("finish", dark ? 1 : 0, material.blur * density,
                    material == Material.LENS ? 1 : .25f, dark ? DARK_GLINT : LIGHT_GLINT);
            paint.setColor(Color.WHITE);
            paint.setShader(shader);
            canvas.drawRoundRect(box, radius, radius, paint);
            paint.setShader(null);
        }
    }

    @RequiresApi(31)
    private static final class Frost {
        private final RenderNode node = new RenderNode("Foody glass diffusion");
        private final Matrix transform = new Matrix();
        private final Paint sampler = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final float edge;
        private final Path aperture = new Path();
        private final RectF innerBox = new RectF();
        private long version = -1;
        private int left, top;

        Frost(float density) {
            edge = 3 * density;
            node.setRenderEffect(RenderEffect.createBlurEffect(edge, edge, Shader.TileMode.CLAMP));
        }

        void render(Canvas c, Scene scene, View view, int x, int y, RectF box, float radius, float zoom) {
            int w = view.getWidth(), h = view.getHeight();
            if (version != scene.version || left != x || top != y || node.getWidth() != w
                    || node.getHeight() != h || !node.hasDisplayList()) {
                node.setPosition(0, 0, w, h);
                Canvas recording = node.beginRecording(w, h);
                scene.matrix(transform, x, y);
                recording.drawBitmap(scene.image, transform, sampler);
                node.endRecording();
                version = scene.version;
                left = x;
                top = y;
            }
            // Two concentric zoom levels approximate a more strongly bent bezel.
            c.save();
            c.scale(zoom + .12f, zoom + .12f, box.centerX(), box.centerY());
            c.drawRenderNode(node);
            c.restore();
            c.save();
            innerBox.set(box);
            innerBox.inset(edge, edge);
            aperture.rewind();
            float innerRadius = Math.max(0, radius - edge);
            aperture.addRoundRect(innerBox, innerRadius, innerRadius, Path.Direction.CW);
            c.clipPath(aperture);
            c.scale(zoom, zoom, box.centerX(), box.centerY());
            c.drawRenderNode(node);
            c.restore();
        }

        void release() { node.discardDisplayList(); }
    }
}
