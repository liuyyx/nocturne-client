package nocturne;

import java.util.List;
import nocturne.world.Trajectory;

/**
 * Forge 1.8.9 adapter for the shared WorldPresenter. All reflection and GL work
 * stays in this package; the presenter only sees capability interfaces.
 */
final class WorldBindings implements WorldCapabilities.Context,
        WorldCapabilities.ScanOrigin, WorldCapabilities.TickDriver, WorldCapabilities.Camera,
        WorldCapabilities.Player, WorldCapabilities.Projectiles, WorldCapabilities.Entities,
        WorldCapabilities.BlockRay, WorldCapabilities.Render, WorldCapabilities.World,
        WorldCapabilities.SettingsView, WorldCapabilities.RuntimeReporter {
    private final WorldOverlay overlay;
    private final Settings settings;

    WorldBindings(WorldOverlay overlay, Settings settings) {
        this.overlay = overlay;
        this.settings = settings;
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public WorldCapabilities.Camera camera() {
        return this;
    }

    @Override
    public WorldCapabilities.Entities entities() {
        return this;
    }

    @Override
    public WorldCapabilities.BlockRay blocks() {
        return this;
    }

    @Override
    public WorldCapabilities.Render render() {
        return this;
    }

    @Override
    public WorldCapabilities.Player player() {
        return this;
    }

    @Override
    public WorldCapabilities.World world() {
        return this;
    }

    @Override
    public double eyeX() {
        return overlay.sharedCameraX();
    }

    @Override
    public double eyeY() {
        return overlay.sharedCameraY();
    }

    @Override
    public double eyeZ() {
        return overlay.sharedCameraZ();
    }

    @Override
    public float yaw() {
        return overlay.sharedViewYaw();
    }

    @Override
    public float pitch() {
        return overlay.sharedViewPitch();
    }

    @Override
    public float fov() {
        return overlay.sharedFov();
    }

    @Override
    public int thirdPersonView() {
        return overlay.sharedThirdPersonView();
    }

    @Override
    public WorldCapabilities.ScanOrigin scanOrigin() {
        return this;
    }

    @Override
    public double scanX() {
        return overlay.sharedScanX();
    }

    @Override
    public double scanY() {
        return overlay.sharedScanY();
    }

    @Override
    public double scanZ() {
        return overlay.sharedScanZ();
    }

    @Override
    public WorldCapabilities.TickDriver tickDriver() {
        return this;
    }

    @Override
    public WorldCapabilities.Projectiles projectiles() {
        return this;
    }

    @Override
    public boolean ended(Trajectory.Kind kind) {
        return overlay.sharedProjectileEnded(kind);
    }

    @Override
    public boolean oreScanOnTick() {
        return true;
    }

    @Override
    public String trajDisabledMessage() {
        return "[Nocturne] world feature traj=false preview cleared";
    }

    @Override
    public double eyeX(float partial) {
        return overlay.sharedPlayerEyeX(partial);
    }

    @Override
    public double eyeY(float partial) {
        return overlay.sharedPlayerEyeY(partial);
    }

    @Override
    public double eyeZ(float partial) {
        return overlay.sharedPlayerEyeZ(partial);
    }

    @Override
    public double x() {
        return overlay.sharedPlayerX();
    }

    @Override
    public double y() {
        return overlay.sharedPlayerY();
    }

    @Override
    public double z() {
        return overlay.sharedPlayerZ();
    }

    @Override
    public float yaw(float partial) {
        return overlay.sharedPlayerYaw(partial);
    }

    @Override
    public float pitch(float partial) {
        return overlay.sharedPlayerPitch(partial);
    }

    @Override
    public Trajectory.Kind mainHandKind() {
        return overlay.sharedHeldKind();
    }

    @Override
    public List<WorldCapabilities.EntityView> entities(float partial) {
        return overlay.sharedEntities(partial);
    }

    @Override
    public WorldCapabilities.RayHit raycast(Object world, double x0, double y0, double z0,
            double x1, double y1, double z1) {
        return overlay.sharedRaycast(world, x0, y0, z0, x1, y1, z1);
    }

    @Override
    public int blockId(Object world, int x, int y, int z) {
        return overlay.sharedBlockId(world, x, y, z);
    }

    @Override
    public boolean isAir(Object world, int x, int y, int z) {
        return overlay.sharedIsAir(world, x, y, z);
    }

    @Override
    public boolean solid(Object world, int x, int y, int z) {
        return overlay.sharedSolid(world, x, y, z);
    }

    @Override
    public String blockName(Object world, int x, int y, int z) {
        return overlay.sharedBlockName(world, x, y, z);
    }

    @Override
    public void project(double x, double y, double z) {
        // Shared WorldPresenter uses CPU ReferenceProjection.bounds; no GL projection is needed.
    }

    @Override
    public void outline(int x, int y, int w, int h, int color) {
        overlay.sharedOutline(x, y, w, h, color);
    }

    @Override
    public void outline(int x, int y, int w, int h, int color, int width) {
        overlay.sharedOutline(x, y, w, h, color, width);
    }

    @Override
    public void line(int x0, int y0, int x1, int y1, int color, int width) {
        overlay.sharedLine(x0, y0, x1, y1, color, width);
    }

    @Override
    public void centered(String text, int x, int y, int color) {
        overlay.sharedCentered(text, x, y, color);
    }

    @Override
    public void fill(int x, int y, int w, int h, int color) {
        overlay.sharedFill(x, y, w, h, color);
    }

    @Override
    public int textWidth(String text) {
        return overlay.sharedTextWidth(text);
    }

    @Override
    public int fontHeight() {
        return overlay.sharedFontHeight();
    }

    @Override
    public Object worldObject() {
        return overlay.sharedWorldObject();
    }

    @Override
    public long generation() {
        return overlay.sharedGeneration();
    }
}
