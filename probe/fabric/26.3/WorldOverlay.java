package nocturne;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import nocturne.world.Esp2D;
import nocturne.world.NameTagStyle;

// Fabric 26.3 产品世界层适配：names / worldEsp；复用纯模型与 Host 绘制。
final class WorldOverlay {
    private final Settings settings;
    private final Host host;
    private final double[] bounds = new double[6];

    WorldOverlay(Settings settings, Host host) {
        this.settings = settings;
        this.host = host;
    }

    void render(Minecraft game, int width, int height, float fov,
                double cx, double cy, double cz, float yaw, float pitch, float partial) {
        boolean namesOn = settings.flag("names", false);
        boolean espOn = settings.flag("worldEsp", false);
        settings.runtime("names", namesOn ? "active" : null);
        settings.runtime("worldEsp", espOn ? "active" : null);
        if (!namesOn && !espOn) {
            return;
        }
        int fontHeight = host.fontHeight();
        for (Entity entity : game.level.entitiesForRendering()) {
            if (entity == game.player) {
                continue;
            }
            String rawName = entity.getName() == null ? "" : entity.getName().getString();
            boolean living = entity instanceof LivingEntity;
            boolean fixture = entity instanceof ArmorStand
                    && (Markers.fixture(rawName) || NameTagStyle.isFixture(rawName));
            if (!living && !fixture) {
                continue;
            }
            Vec3 p = entity.getPosition(partial);
            double radius = entity.getBbWidth() / 2.0;
            double size = entity.getBbHeight();
            double[] projected = ReferenceProjection.bounds(width, height, fov,
                    cx, cy, cz, yaw, pitch, p.x, p.y, p.z, radius, size, fontHeight, bounds);
            if (projected == null) {
                continue;
            }
            int[] clip = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                    width, height);
            if (clip == null) {
                continue;
            }
            Esp2D.Visibility visibility = game.player.hasLineOfSight(entity)
                    ? Esp2D.Visibility.VISIBLE : Esp2D.Visibility.OCCLUDED;
            if (espOn && Esp2D.renderable(visibility, true)) {
                host.outline(clip[0], clip[1], clip[2] - clip[0], clip[3] - clip[1],
                        NameTagStyle.DEFAULT_COLOR);
            }
            if (namesOn && visibility == Esp2D.Visibility.VISIBLE) {
                String label = rawName.isEmpty() ? "Entity" : NameTagStyle.display(rawName);
                int x = (int) Math.round(projected[4]);
                int baseline = (int) Math.round(projected[5] + fontHeight);
                host.centered(label, x, baseline, NameTagStyle.DEFAULT_COLOR);
            }
        }
    }
}
