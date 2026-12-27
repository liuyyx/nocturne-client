package nocturne;

import nocturne.world.Esp2D;
import nocturne.world.NameTagStyle;

/**
 * Shared name-tag presenter for Forge 1.8.9 and Fabric 1.21.1.
 * Pure Java 8; depends only on capabilities and pure projection/style helpers.
 */
public final class NameTagPresenter {
    private final NameTagCapabilities.SettingsView settings;
    private final NameTagCapabilities.WorldView world;
    private final NameTagCapabilities.Camera camera;
    private final NameTagCapabilities.Entities entities;
    private final NameTagCapabilities.Render render;
    private final NameTagCapabilities.Runtime runtime;
    private final NameTagCapabilities.Log log;
    private final double[] bounds = new double[6];
    private final NameTagCapabilities.EntityVisitor visitor = new NameTagCapabilities.EntityVisitor() {
        @Override
        public void visit(NameTagCapabilities.EntityView entity) {
            drawEntity(entity);
        }
    };

    private boolean enabled;
    private boolean loggedEnabled;
    private boolean runtimeKnown;
    private String lastRuntimeToken;
    private boolean stateCleared = true;
    private long lastGeneration = Long.MIN_VALUE;
    private boolean lastInWorld;
    private long frames;
    private int drawn;
    private int lastFontHeight;
    private float lastScale;

    private int frameWidth;
    private int frameHeight;
    private float frameFov;
    private double frameEyeX;
    private double frameEyeY;
    private double frameEyeZ;
    private float frameYaw;
    private float framePitch;
    private int frameFontHeight;
    private float frameScale;

    public NameTagPresenter(NameTagCapabilities.Context context) {
        if (context == null) {
            throw new IllegalArgumentException("context");
        }
        this.settings = require(context.settings(), "settings");
        this.world = require(context.world(), "world");
        this.camera = require(context.camera(), "camera");
        this.entities = require(context.entities(), "entities");
        this.render = require(context.render(), "render");
        this.runtime = context.runtime();
        this.log = context.log();
        boolean initial = settings.namesEnabled();
        this.enabled = initial;
        this.loggedEnabled = initial;
    }

    private static <T> T require(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException("missing capability: " + name);
        }
        return value;
    }

    /** Adapter-provided world state entry point. */
    public void tick() {
        update(world.inWorld(), world.generation());
    }

    /** Adapter-provided world state + per-frame render entry point. */
    public void render(float partial) {
        render(world.inWorld(), world.generation(), partial);
    }

    /**
     * Update runtime/log/state without touching entities, projection, or render.
     */
    public void update(boolean inWorld, long generation) {
        boolean namesOn = settings.namesEnabled();
        boolean generationChanged = lastGeneration != Long.MIN_VALUE
                && generation != lastGeneration;
        if (generationChanged) {
            clearState();
            reportRuntime(null);
        }
        lastGeneration = generation;
        lastInWorld = inWorld;
        enabled = namesOn;
        if (namesOn != loggedEnabled) {
            loggedEnabled = namesOn;
            if (log != null) {
                log.line("[Nocturne] world feature names=" + namesOn);
            }
        }
        if (!inWorld || !namesOn) {
            if (!stateCleared) {
                clearState();
            }
            reportRuntime(null);
            return;
        }
        stateCleared = false;
        reportRuntime("active");
    }

    /**
     * Per-frame path: disabled/left world exits before camera/entity/render access.
     */
    public void render(boolean inWorld, long generation, float partial) {
        update(inWorld, generation);
        if (!enabled || !lastInWorld) {
            return;
        }
        int percent = settings.nameScalePercent();
        if (percent < 50) {
            percent = 50;
        } else if (percent > 200) {
            percent = 200;
        }
        float scale = percent / 100f;
        int fontHeight = Math.max(1, Math.round(camera.baseFontHeight() * percent / 100f));
        int width = camera.width();
        int height = camera.height();
        if (width <= 0 || height <= 0) {
            return;
        }
        frameWidth = width;
        frameHeight = height;
        frameFov = camera.fov();
        frameEyeX = camera.eyeX();
        frameEyeY = camera.eyeY();
        frameEyeZ = camera.eyeZ();
        frameYaw = camera.viewYaw();
        framePitch = camera.viewPitch();
        frameFontHeight = fontHeight;
        frameScale = scale;
        lastFontHeight = fontHeight;
        lastScale = scale;
        frames++;
        drawn = 0;
        entities.forEach(partial, visitor);
    }

    private void drawEntity(NameTagCapabilities.EntityView entity) {
        if (entity == null || entity.self()) {
            return;
        }
        if (!entity.living() && !entity.fixture()) {
            return;
        }
        Esp2D.Visibility visibility = entity.visible()
                ? Esp2D.Visibility.VISIBLE : Esp2D.Visibility.OCCLUDED;
        if (!Esp2D.renderable(visibility, true)) {
            return;
        }
        String rawName = entity.name() == null ? "" : entity.name();
        String label = rawName.isEmpty() ? "Entity" : NameTagStyle.display(rawName);
        double[] projected = ReferenceProjection.bounds(frameWidth, frameHeight, frameFov,
                frameEyeX, frameEyeY, frameEyeZ, frameYaw, framePitch,
                entity.x(), entity.y(), entity.z(), entity.width() / 2.0, entity.height(),
                frameFontHeight, bounds);
        if (projected == null) {
            return;
        }
        int[] clip = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                frameWidth, frameHeight);
        if (clip == null) {
            return;
        }
        int x = (int) Math.round(projected[4]);
        int baseline = (int) Math.round(projected[5]) + frameFontHeight;
        render.centered(label, x, baseline, NameTagStyle.DEFAULT_COLOR, frameScale);
        drawn++;
    }

    private void clearState() {
        stateCleared = true;
        drawn = 0;
    }

    private void reportRuntime(String token) {
        if (runtimeKnown && (token == null
                ? lastRuntimeToken == null : token.equals(lastRuntimeToken))) {
            return;
        }
        runtimeKnown = true;
        lastRuntimeToken = token;
        if (runtime != null) {
            runtime.report("names", token);
        }
    }

    /** Forge RenderLivingEvent cancellation decision; no MC types. */
    public boolean shouldCancelVanillaName(boolean living, String rawName) {
        return enabled && lastInWorld && (living || NameTagStyle.isFixture(rawName));
    }

    public boolean isEnabled() {
        return enabled && lastInWorld;
    }

    public long lastGeneration() {
        return lastGeneration;
    }

    public int lastFontHeight() {
        return lastFontHeight;
    }

    public float lastScale() {
        return lastScale;
    }

    public long frames() {
        return frames;
    }

    public int drawn() {
        return drawn;
    }
}
