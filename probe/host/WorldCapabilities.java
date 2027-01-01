package nocturne;

import java.util.List;
import nocturne.world.Trajectory;

/** Host-independent world-layer capabilities and pure data transfer objects. */
public final class WorldCapabilities {
    private WorldCapabilities() {
    }

    public interface Context {
        Camera camera();

        Entities entities();

        BlockRay blocks();

        Render render();

        Player player();

        World world();

        ScanOrigin scanOrigin();

        default TickDriver tickDriver() {
            return null;
        }

        default String trajDisabledMessage() {
            return "[Nocturne] traj preview cleared (disabled)";
        }

        default Projectiles projectiles() {
            return null;
        }
    }

    /** Host-owned projectile lifecycle signal; default hosts keep preview behavior unchanged. */
    public interface Projectiles {
        /** True once after a tracked projectile of kind hit, landed, or disappeared. */
        boolean ended(Trajectory.Kind kind);

        /** Called while no throwable is held so hosts can reset baseline tracking. */
        default void inactive() {
        }
    }

    public interface TickDriver {
        boolean oreScanOnTick();
    }

    public interface ScanOrigin {
        double scanX();

        double scanY();

        double scanZ();
    }

    public interface SettingsView {
        boolean flag(String id, boolean fallback);
    }

    public interface RuntimeReporter {
        void runtime(String id, String token);
    }

    public interface World {
        Object worldObject();

        long generation();
    }

    public interface Camera {
        double eyeX();

        double eyeY();

        double eyeZ();

        float yaw();

        float pitch();

        float fov();

        int thirdPersonView();
    }

    public interface Player {
        double eyeX(float partial);

        double eyeY(float partial);

        double eyeZ(float partial);

        double x();

        double y();

        double z();

        float yaw(float partial);

        float pitch(float partial);

        Trajectory.Kind mainHandKind();
    }

    public static final class EntityView {
        public final long id;
        public final String name;
        public final boolean living;
        public final boolean fixture;
        public final boolean self;
        public final double x;
        public final double y;
        public final double z;
        public final double width;
        public final double height;
        public final boolean visible;

        public EntityView(long id, String name, boolean living, boolean fixture, boolean self,
                double x, double y, double z, double width, double height, boolean visible) {
            this.id = id;
            this.name = name == null ? "" : name;
            this.living = living;
            this.fixture = fixture;
            this.self = self;
            this.x = x;
            this.y = y;
            this.z = z;
            this.width = width;
            this.height = height;
            this.visible = visible;
        }
    }

    public interface Entities {
        List<EntityView> entities(float partial);
    }

    public static final class RayHit {
        public final int blockX;
        public final int blockY;
        public final int blockZ;
        public final double x;
        public final double y;
        public final double z;
        public final String axis;

        public RayHit(int blockX, int blockY, int blockZ,
                double x, double y, double z, String axis) {
            this.blockX = blockX;
            this.blockY = blockY;
            this.blockZ = blockZ;
            this.x = x;
            this.y = y;
            this.z = z;
            this.axis = axis == null ? "NONE" : axis;
        }
    }

    public interface BlockRay {
        /** Raycast from start to end; null means clear/no hit (including HitResult MISS). */
        RayHit raycast(Object world, double x0, double y0, double z0,
                double x1, double y1, double z1);

        int blockId(Object world, int x, int y, int z);

        boolean isAir(Object world, int x, int y, int z);

        boolean solid(Object world, int x, int y, int z);

        String blockName(Object world, int x, int y, int z);
    }

    public interface Render {
        void project(double x, double y, double z);

        void outline(int x, int y, int w, int h, int color);

        default void outline(int x, int y, int w, int h, int color, int width) {
            outline(x, y, w, h, color);
        }

        default void line(int x0, int y0, int x1, int y1, int color, int width) {
            outline(x1 - 1, y1 - 1, 2, 2, color);
        }

        void centered(String text, int x, int y, int color);

        void fill(int x, int y, int w, int h, int color);

        int textWidth(String text);

        int fontHeight();
    }
}
