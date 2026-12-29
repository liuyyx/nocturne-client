package nocturne;

import net.minecraft.client.Minecraft;

/** Fabric 26.3 name-tag adapter; reuses WorldBindings entity/camera data. */
final class NameTagBindings implements NameTagCapabilities.Context,
        NameTagCapabilities.SettingsView, NameTagCapabilities.WorldView,
        NameTagCapabilities.Camera, NameTagCapabilities.Entities,
        NameTagCapabilities.Render, NameTagCapabilities.Runtime,
        NameTagCapabilities.Log {
    private final Host host;
    private final Minecraft game;
    private final WorldBindings worldBindings;
    private final Settings settings;

    NameTagBindings(Host host, Minecraft game, WorldBindings worldBindings,
            Settings settings) {
        this.host = host;
        this.game = game;
        this.worldBindings = worldBindings;
        this.settings = settings;
    }

    @Override
    public NameTagCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public NameTagCapabilities.WorldView world() {
        return this;
    }

    @Override
    public NameTagCapabilities.Camera camera() {
        return this;
    }

    @Override
    public NameTagCapabilities.Entities entities() {
        return this;
    }

    @Override
    public NameTagCapabilities.Render render() {
        return this;
    }

    @Override
    public NameTagCapabilities.Runtime runtime() {
        return this;
    }

    @Override
    public NameTagCapabilities.Log log() {
        return this;
    }

    @Override
    public boolean namesEnabled() {
        return settings.flag("names", false);
    }

    @Override
    public int nameScalePercent() {
        return settings.nameScale();
    }

    @Override
    public boolean inWorld() {
        return game.hasSingleplayerServer() && game.level != null && game.player != null;
    }

    @Override
    public long generation() {
        return host.generation();
    }

    @Override
    public int width() {
        return host.currentWidth();
    }

    @Override
    public int height() {
        return host.currentHeight();
    }

    @Override
    public float fov() {
        return host.currentFov();
    }

    @Override
    public double eyeX() {
        return host.originX();
    }

    @Override
    public double eyeY() {
        return host.originY();
    }

    @Override
    public double eyeZ() {
        return host.originZ();
    }

    @Override
    public float viewYaw() {
        return host.currentYaw();
    }

    @Override
    public float viewPitch() {
        return host.currentPitch();
    }

    @Override
    public int baseFontHeight() {
        return game.font == null ? 9 : Math.max(1, game.font.lineHeight);
    }

    @Override
    public void forEach(float partial, NameTagCapabilities.EntityVisitor visitor) {
        worldBindings.forEachNameTagEntity(partial, visitor);
    }

    @Override
    public void centered(String text, int x, int baseline, int color, float scale) {
        host.centeredScaled(text, x, baseline, color, scale);
    }

    @Override
    public void report(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void line(String message) {
        // Fabric 26.3 keeps its existing Host log set; switch logs are Forge semantics.
    }
}
