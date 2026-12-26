package nocturne;

import java.io.IOException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class Host extends Markers implements ClientModInitializer {
    private final Minecraft game = Minecraft.getInstance();
    private final double[] reference = new double[6];
    private GuiGraphicsExtractor gui;
    private FrameLog frameLog;
    private Object previousWorld;
    private long worldGeneration;
    private long frameNumber;
    private boolean fixtureHeld;

    public void onInitializeClient() {
        try {
            frameLog = FrameLog.open(settings == null || System.getenv("NOCTURNE_FRAMES") != null);
        } catch (IOException e) {
            throw new RuntimeException("Unable to create frame log", e);
        }
        if (settings != null) {
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!client.hasSingleplayerServer() || client.level == null || client.player == null) {
                    settings.leaveWorld(client.level == null || client.player == null
                            ? Settings.WorldState.NOT_READY : Settings.WorldState.UNSUPPORTED);
                }
            });
        }
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nocturne", "markers"), (context, tick) -> {
            if (!game.hasSingleplayerServer() || game.level == null || game.player == null) {
                return;
            }
            int width = context.guiWidth();
            int height = context.guiHeight();
            float t = tick.getGameTimeDeltaPartialTick(false);
            // 26.1 使用 getMainCamera()；26.2 起改名为 mainCamera()。
            // 26.1 exposes getMainCamera(); 26.2 renamed it to mainCamera().
            Camera camera = game.gameRenderer.getMainCamera();
            Vec3 cameraPosition = camera.position();
            float fov = camera.getFov();
            float yaw = camera.yRot();
            float pitch = camera.xRot();
            if (game.level != previousWorld) {
                // 世界对象变化时递增身份，避免跨世界复用同一代帧。
                // Increment the identity when the world object changes so frames never cross worlds.
                previousWorld = game.level;
                worldGeneration++;
            }
            begin(width, height);
            gui = context;
            try {
                pollFixtureReset();
                frameLog.begin(worldGeneration, ++frameNumber, width, height, fov, t,
                        cameraPosition.x, cameraPosition.y, cameraPosition.z, yaw, pitch,
                        probe.config.CameraView.fromHost(game.options.getCameraType()));
                boolean first = true;
                for (Entity entity : game.level.entitiesForRendering()) {
                    if (!(entity instanceof ArmorStand) || entity.getCustomName() == null) {
                        continue;
                    }
                    String name = entity.getCustomName().getString();
                    if (!fixture(name)) {
                        continue;
                    }
                    boolean visible = game.player.hasLineOfSight(entity);
                    Vec3 p = entity.getPosition(t);
                    double radius = entity.getBbWidth() / 2;
                    double size = entity.getBbHeight();
                    double[] measured = visible
                            ? draw(name, p.x, p.y, p.z, radius, size) : null;
                    double[] truth = ReferenceProjection.bounds(width, height, fov,
                            cameraPosition.x, cameraPosition.y, cameraPosition.z, yaw, pitch,
                            p.x, p.y, p.z, radius, size, fontHeight(), reference);
                    frameLog.target(first, entity.getUUID().toString(), name, visible, measured, truth);
                    first = false;
                }
                frameLog.commit();
            } finally {
                gui = null;
            }
        });
    }

    private void pollFixtureReset() {
        // 26.2 仍使用 GLFW；26.3 起改用 SDL 键盘状态。
        // 26.2 still uses GLFW; 26.3+ switched to SDL keyboard state.
        boolean down = GLFW.glfwGetKey(game.getWindow().handle(), GLFW.GLFW_KEY_F8) == GLFW.GLFW_PRESS
                && (settings == null || "1".equals(System.getenv("NOCTURNE_FIXTURE")));
        if (down && !fixtureHeld) {
            game.player.connection.sendCommand("tp @p 0.5 4 0.5 0 0");
            System.out.println("[Nocturne] Fixture reset requested");
        }
        fixtureHeld = down;
    }

    void project(double x, double y, double z) {
        Vec3 p = game.gameRenderer.projectPointToScreen(new Vec3(x, y, z));
        projected(p.x, p.y, p.z);
    }

    void outline(int x, int y, int w, int h, int color) {
        gui.outline(x, y, w, h, (color & 0xffffff) | 0x4c000000);
    }

    private float nameScaleFactor() {
        return (settings == null ? 100 : settings.nameScale()) / 100f;
    }

    int fontHeight() {
        return Math.max(1, Math.round(9 * nameScaleFactor()));
    }

    void centered(String text, int x, int y, int color) {
        float factor = nameScaleFactor();
        var pose = gui.pose();
        pose.pushMatrix();
        pose.translate(x, y - fontHeight());
        pose.scale(factor, factor);
        gui.text(game.font, text, -game.font.width(text) / 2, 0, color | 0xff000000);
        pose.popMatrix();
    }
}
