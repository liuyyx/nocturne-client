package nocturne;

import java.util.List;
import nocturne.combat.KillAura;

/** Host-independent Kill Aura capabilities and pure data transfer objects. */
public final class KillAuraCapabilities {
    private KillAuraCapabilities() {
    }

    public interface Context {
        SettingsView settings();

        PlayerView player();

        Entities entities();

        Attack attack();

        Render render();

        Camera camera();

        RuntimeReporter runtime();

        Log log();

        WorldView world();

        ScreenView screen();

        WindowView window();
    }

    public interface SettingsView {
        boolean flag(String id, boolean fallback);

        int number(String id, int fallback);
    }

    public interface PlayerView {
        boolean present();

        double[] eye();

        float playerYaw();

        float playerPitch();

        void setRotation(float yaw, float pitch);

        boolean usingItem();

        boolean spectator();

        boolean inVehicle();

        boolean dead();

        float health();

        int hitSelectTicks();

        void swingMainHand();
    }

    public interface Entities {
        List<EntityView> entities(float partial);

        void clear();

        boolean visible(long entityId);

        double[] position(long entityId, float partial);
    }

    public static final class EntityView {
        public final long id;
        public final KillAura.Category category;
        public final boolean living;
        public final boolean fixture;
        public final boolean self;
        public final boolean player;
        public final double x;
        public final double y;
        public final double z;
        public final double width;
        public final double height;
        public final float health;
        public final boolean invisible;
        public final boolean alive;
        public final int hitSelectTicks;

        public EntityView(long id, KillAura.Category category, boolean living, boolean fixture,
                boolean self, boolean player, double x, double y, double z, double width,
                double height, float health, boolean invisible, boolean alive,
                int hitSelectTicks) {
            this.id = id;
            this.category = category;
            this.living = living;
            this.fixture = fixture;
            this.self = self;
            this.player = player;
            this.x = x;
            this.y = y;
            this.z = z;
            this.width = width;
            this.height = height;
            this.health = health;
            this.invisible = invisible;
            this.alive = alive;
            this.hitSelectTicks = hitSelectTicks;
        }
    }

    public interface Attack {
        boolean available();

        float health(long entityId);

        void attack(long entityId);

        void swingMainHand();

        boolean hitSelectReady(long entityId);
    }

    public interface Render {
        void outline(int x, int y, int w, int h, int color);

        int fontHeight();

        /** Optional host ESP renderer; legacy Fabric hosts keep the previous outline. */
        default void esp(int x, int y, int w, int h, KillAura.Config config, long now) {
            outline(x, y, w, h, 0xFFFF85A1);
        }
    }

    public interface Camera {
        int width();

        int height();

        float partial();

        float fov();

        double eyeX();

        double eyeY();

        double eyeZ();

        float yaw();

        float pitch();
    }

    public interface RuntimeReporter {
        void runtime(String id, String token);
    }

    public interface Log {
        void info(String message);
    }

    public interface WorldView {
        Object worldObject();

        boolean singleplayer();
    }

    public interface ScreenView {
        boolean screenOpen();
    }

    public interface WindowView {
        boolean focused();
    }
}
