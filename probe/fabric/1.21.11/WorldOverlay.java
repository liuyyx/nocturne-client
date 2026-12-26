package nocturne;

import net.minecraft.*;
import nocturne.world.Esp2D;
import nocturne.world.NameTagStyle;

// Fabric 1.21.11 产品世界层适配：names / worldEsp；复用纯模型与 Host 绘制。
// Fabric 1.21.11 product world overlay for names / worldEsp; reuses pure models and Host drawing.
final class WorldOverlay {
    private final Settings settings;
    private final Host host;
    private final double[] bounds = new double[6];

    WorldOverlay(Settings settings, Host host) {
        this.settings = settings;
        this.host = host;
    }

    void render(class_310 game, int width, int height, float fov,
                double cx, double cy, double cz, float yaw, float pitch, float partial) {
        boolean namesOn = settings.flag("names", false);
        boolean espOn = settings.flag("worldEsp", false);
        settings.runtime("names", namesOn ? "active" : null);
        settings.runtime("worldEsp", espOn ? "active" : null);
        if (!namesOn && !espOn) {
            return;
        }
        int fontHeight = host.fontHeight();
        for (class_1297 entity : game.field_1687.method_18112()) {
            if (entity == game.field_1724) {
                continue;
            }
            String rawName = entity.method_5797() == null ? "" : entity.method_5797().getString();
            boolean living = entity instanceof class_1309;
            boolean fixture = entity instanceof class_1531
                    && (Markers.fixture(rawName) || NameTagStyle.isFixture(rawName));
            if (!living && !fixture) {
                continue;
            }
            class_243 p = entity.method_30950(partial);
            double radius = entity.method_17681() / 2.0;
            double size = entity.method_17682();
            double[] projected = ReferenceProjection.bounds(width, height, fov,
                    cx, cy, cz, yaw, pitch, p.field_1352, p.field_1351, p.field_1350,
                    radius, size, fontHeight, bounds);
            if (projected == null) {
                continue;
            }
            int[] clip = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                    width, height);
            if (clip == null) {
                continue;
            }
            Esp2D.Visibility visibility = game.field_1724.method_6057(entity)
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
