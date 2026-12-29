package nocturne;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nocturne.combat.KillAura;

/** Pure Java 8 checks for the shared KillAuraPresenter using a fake host. */
public final class KillAuraPresenterTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class FakeHost implements KillAuraCapabilities.Context,
            KillAuraCapabilities.SettingsView, KillAuraCapabilities.PlayerView,
            KillAuraCapabilities.Entities, KillAuraCapabilities.Attack,
            KillAuraCapabilities.Render, KillAuraCapabilities.Camera,
            KillAuraCapabilities.RuntimeReporter, KillAuraCapabilities.Log,
            KillAuraCapabilities.WorldView, KillAuraCapabilities.ScreenView,
            KillAuraCapabilities.WindowView {
        final Map<String, Boolean> flags = new HashMap<String, Boolean>();
        final Map<String, Integer> numbers = new HashMap<String, Integer>();
        final List<KillAuraCapabilities.EntityView> entities =
                new ArrayList<KillAuraCapabilities.EntityView>();
        final Set<Long> hidden = new HashSet<Long>();
        final List<String> logs = new ArrayList<String>();
        final List<String> runtime = new ArrayList<String>();
        final Object world = new Object();
        boolean singleplayer = true;
        boolean present = true;
        boolean screenOpen;
        boolean focused = true;
        boolean usingItem;
        boolean spectator;
        boolean inVehicle;
        boolean dead;
        float playerHealth = 20.0f;
        int hitSelectTicks;
        double eyeX;
        double eyeY = 1.62;
        double eyeZ;
        float yaw;
        float pitch;
        int width = 800;
        int height = 600;
        float partial = 1.0f;
        float fov = 70.0f;
        int attackCalls;
        long lastAttackId = Long.MIN_VALUE;
        int swingCalls;
        int rotationCalls;
        float rotationYaw;
        float rotationPitch;
        boolean hitSelectReady = true;
        int cleared;
        boolean overrideEsp = true;
        int espCalls;
        int outlineCalls;
        int lastOutlineColor;
        KillAura.Config lastEspConfig;
        long lastEspNow;

        @Override
        public KillAuraCapabilities.SettingsView settings() {
            return this;
        }

        @Override
        public KillAuraCapabilities.PlayerView player() {
            return this;
        }

        @Override
        public KillAuraCapabilities.Entities entities() {
            return this;
        }

        @Override
        public KillAuraCapabilities.Attack attack() {
            return this;
        }

        @Override
        public KillAuraCapabilities.Render render() {
            return this;
        }

        @Override
        public KillAuraCapabilities.Camera camera() {
            return this;
        }

        @Override
        public KillAuraCapabilities.RuntimeReporter runtime() {
            return this;
        }

        @Override
        public KillAuraCapabilities.Log log() {
            return this;
        }

        @Override
        public KillAuraCapabilities.WorldView world() {
            return this;
        }

        @Override
        public KillAuraCapabilities.ScreenView screen() {
            return this;
        }

        @Override
        public KillAuraCapabilities.WindowView window() {
            return this;
        }

        @Override
        public boolean flag(String id, boolean fallback) {
            Boolean value = flags.get(id);
            return value == null ? fallback : value;
        }

        @Override
        public int number(String id, int fallback) {
            Integer value = numbers.get(id);
            return value == null ? fallback : value;
        }

        @Override
        public boolean present() {
            return present;
        }

        @Override
        public double[] eye() {
            return new double[] {eyeX, eyeY, eyeZ};
        }

        @Override
        public float playerYaw() {
            return yaw;
        }

        @Override
        public float playerPitch() {
            return pitch;
        }

        @Override
        public void setRotation(float nextYaw, float nextPitch) {
            rotationCalls++;
            rotationYaw = nextYaw;
            rotationPitch = nextPitch;
            yaw = nextYaw;
            pitch = nextPitch;
        }

        @Override
        public boolean usingItem() {
            return usingItem;
        }

        @Override
        public boolean spectator() {
            return spectator;
        }

        @Override
        public boolean inVehicle() {
            return inVehicle;
        }

        @Override
        public boolean dead() {
            return dead;
        }

        @Override
        public float health() {
            return playerHealth;
        }

        @Override
        public int hitSelectTicks() {
            return hitSelectTicks;
        }

        @Override
        public void swingMainHand() {
            swingCalls++;
        }

        @Override
        public List<KillAuraCapabilities.EntityView> entities(float partial) {
            return entities;
        }

        @Override
        public void clear() {
            cleared++;
        }

        @Override
        public boolean visible(long entityId) {
            return !hidden.contains(entityId);
        }

        @Override
        public double[] position(long entityId, float partial) {
            for (KillAuraCapabilities.EntityView entity : entities) {
                if (entity.id == entityId) {
                    return new double[] {entity.x, entity.y, entity.z};
                }
            }
            return null;
        }

        @Override
        public boolean available() {
            return true;
        }

        @Override
        public float health(long entityId) {
            for (KillAuraCapabilities.EntityView entity : entities) {
                if (entity.id == entityId) {
                    return entity.health;
                }
            }
            return 0.0f;
        }

        @Override
        public void attack(long entityId) {
            attackCalls++;
            lastAttackId = entityId;
        }

        @Override
        public boolean hitSelectReady(long entityId) {
            return hitSelectReady;
        }

        @Override
        public void outline(int x, int y, int w, int h, int color) {
            outlineCalls++;
            lastOutlineColor = color;
        }

        @Override
        public int fontHeight() {
            return 9;
        }

        @Override
        public void esp(int x, int y, int w, int h, KillAura.Config config, long now) {
            if (overrideEsp) {
                espCalls++;
                lastEspConfig = config;
                lastEspNow = now;
            } else {
                KillAuraCapabilities.Render.super.esp(x, y, w, h, config, now);
            }
        }

        @Override
        public int width() {
            return width;
        }

        @Override
        public int height() {
            return height;
        }

        @Override
        public float partial() {
            return partial;
        }

        @Override
        public float fov() {
            return fov;
        }

        @Override
        public double eyeX() {
            return eyeX;
        }

        @Override
        public double eyeY() {
            return eyeY;
        }

        @Override
        public double eyeZ() {
            return eyeZ;
        }

        @Override
        public float yaw() {
            return yaw;
        }

        @Override
        public float pitch() {
            return pitch;
        }

        @Override
        public void runtime(String id, String token) {
            runtime.add(id + "=" + token);
        }

        @Override
        public void info(String message) {
            logs.add(message);
        }

        @Override
        public Object worldObject() {
            return world;
        }

        @Override
        public boolean singleplayer() {
            return singleplayer;
        }

        @Override
        public boolean screenOpen() {
            return screenOpen;
        }

        @Override
        public boolean focused() {
            return focused;
        }
    }

    private static KillAuraCapabilities.EntityView entity(long id, KillAura.Category category,
            double x, double y, double z, float hp, boolean alive) {
        return new KillAuraCapabilities.EntityView(id, category, true, false, false,
                category == KillAura.Category.PLAYER, x, y, z, 0.6, 1.8, hp, false,
                alive, 0);
    }

    private static boolean hasLog(FakeHost host, String prefix) {
        for (String line : host.logs) {
            if (line.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static void testConfigAttackAndEsp() {
        FakeHost host = new FakeHost();
        host.flags.put("killAura", true);
        host.flags.put("killAuraPlayers", false);
        host.flags.put("killAuraMobs", false);
        host.flags.put("killAuraAnimals", false);
        host.flags.put("killAuraVillagers", true);
        host.flags.put("killAuraEsp", true);
        host.numbers.put("killAuraRange", 7);
        host.numbers.put("killAuraCps", 9);
        host.entities.add(entity(42, KillAura.Category.VILLAGER, 0, 0, 2, 20, true));
        KillAuraPresenter presenter = new KillAuraPresenter(host);
        presenter.tick();
        check(host.attackCalls == 1 && host.lastAttackId == 42, "configured villager attack");
        check(host.swingCalls == 1, "swing main hand after attack");
        check(host.rotationCalls == 1 && Math.abs(host.rotationYaw) < 0.01,
                "rotation applied");
        check(host.cleared >= 1, "entities clear invoked on world change");
        check(hasLog(host, "[Nocturne] killaura state=active"), "active state log");
        check(hasLog(host, "[Nocturne] killaura target id=42"), "target log");
        check(hasLog(host, "[Nocturne] killaura attack id=42"), "attack log");
        check(hasLog(host, "[Nocturne] killaura world changed"), "world changed log");
        presenter.renderEsp();
        check(host.espCalls == 1, "esp hook called");
        check(host.lastEspConfig != null, "esp config passed");
        check(host.lastEspConfig.searchRange == 7.0, "range mapping");
        check(host.lastEspConfig.aimRange == 3.0, "aim range capped");
        check(host.lastEspConfig.cps == 9, "cps mapping");
        check(!host.lastEspConfig.players && !host.lastEspConfig.mobs
                && !host.lastEspConfig.animals && host.lastEspConfig.villagers,
                "target category mappings");
        check(host.lastEspConfig.esp && host.lastEspConfig.espMode == KillAura.EspMode.CIRCLE,
                "esp defaults");
        check(host.lastEspNow > 0L, "esp frame time");
    }

    private static void testDefaultEspLegacyBehavior() {
        FakeHost host = new FakeHost();
        host.overrideEsp = false;
        host.flags.put("killAura", true);
        host.entities.add(entity(7, KillAura.Category.MONSTER, 0, 0, 2, 20, true));
        KillAuraPresenter presenter = new KillAuraPresenter(host);
        presenter.tick();
        presenter.renderEsp();
        check(host.espCalls == 0 && host.outlineCalls == 1,
                "default Render.esp falls back to outline");
        check(host.lastOutlineColor == 0xFFFF85A1, "legacy ESP color unchanged");
    }

    private static void testAliveFlagAndVisibility() {
        FakeHost deadHost = new FakeHost();
        deadHost.flags.put("killAura", true);
        deadHost.entities.add(entity(1, KillAura.Category.MONSTER, 0, 0, 2, 20, false));
        deadHost.entities.add(entity(2, KillAura.Category.MONSTER, 0, 0, 2, 0, true));
        KillAuraPresenter deadPresenter = new KillAuraPresenter(deadHost);
        deadPresenter.tick();
        check(deadHost.attackCalls == 0, "alive=false and hp<=0 targets skipped");
        check(!hasLog(deadHost, "[Nocturne] killaura target"), "no target for dead entity");

        FakeHost savedHost = new FakeHost();
        savedHost.flags.put("killAura", true);
        savedHost.entities.add(entity(3, KillAura.Category.MONSTER, 0, 0, 2, 20, true));
        savedHost.hidden.add(3L);
        KillAuraPresenter savedPresenter = new KillAuraPresenter(savedHost);
        savedPresenter.tick();
        check(savedHost.attackCalls == 0, "invisible/occluded target not attacked");
        savedHost.hidden.clear();
        savedHost.hitSelectReady = false;
        savedHost.entities.clear();
        savedHost.entities.add(entity(4, KillAura.Category.PLAYER, 0, 0, 2, 20, true));
        savedHost.flags.put("killAura", true);
        savedPresenter.tick();
        check(savedHost.attackCalls == 0, "hitSelect gate blocks attack");
        savedHost.hitSelectReady = true;
        savedPresenter.tick();
        check(savedHost.attackCalls == 1 && savedHost.lastAttackId == 4,
                "ready target attacks after aliveness/visibility checks");
    }

    private static void testDisableAndPauseCleanup() {
        FakeHost host = new FakeHost();
        host.flags.put("killAura", true);
        host.entities.add(entity(11, KillAura.Category.MONSTER, 0, 0, 2, 20, true));
        KillAuraPresenter presenter = new KillAuraPresenter(host);
        presenter.tick();
        presenter.renderEsp();
        check(host.attackCalls == 1 && host.espCalls == 1, "initial attack and esp");
        host.flags.put("killAura", false);
        presenter.tick();
        presenter.renderEsp();
        check(hasLog(host, "[Nocturne] killaura state=disabled"), "disabled state log");
        check(host.attackCalls == 1, "disabled module does not attack");
        check(host.espCalls == 1, "disabled module does not render esp");
        host.flags.put("killAura", true);
        presenter.tick();
        check(hasLog(host, "[Nocturne] killaura enabled=true"), "re-enable log");
        check(host.attackCalls == 2, "re-enabled module attacks after reset");

        host.screenOpen = true;
        presenter.tick();
        check(hasLog(host, "[Nocturne] killaura state=paused:screen"), "screen pause");
        check(host.runtime.contains("killAura=paused-screen"), "screen runtime token");
        host.screenOpen = false;
        host.dead = true;
        presenter.tick();
        check(hasLog(host, "[Nocturne] killaura state=paused:dead"), "dead pause");
        check(host.runtime.contains("killAura=paused-world"), "paused-world token");
        host.dead = false;
        host.focused = false;
        presenter.tick();
        check(hasLog(host, "[Nocturne] killaura state=paused:inactive"), "focus pause");
        check(host.runtime.contains("killAura=paused-inactive"), "inactive token");
    }

    private static void testUnsupportedAndEmptyWorld() {
        FakeHost host = new FakeHost();
        host.flags.put("killAura", true);
        host.singleplayer = false;
        host.entities.add(entity(1, KillAura.Category.MONSTER, 0, 0, 2, 20, true));
        KillAuraPresenter presenter = new KillAuraPresenter(host);
        presenter.tick();
        check(hasLog(host, "[Nocturne] killaura state=unsupported"), "unsupported state");
        check(host.attackCalls == 0, "unsupported does not attack");
        check(host.runtime.contains("killAura=paused-world"), "unsupported token");
        host.singleplayer = true;
        presenter.tick();
        check(hasLog(host, "[Nocturne] killaura state=active"), "recovers to active");
        host.present = false;
        presenter.tick();
        check(hasLog(host, "[Nocturne] killaura state=idle"), "absent player idle");
        check(host.runtime.contains("killAura=idle"), "idle token");
    }

    public static void main(String[] args) {
        testConfigAttackAndEsp();
        testDefaultEspLegacyBehavior();
        testAliveFlagAndVisibility();
        testDisableAndPauseCleanup();
        testUnsupportedAndEmptyWorld();
        System.out.println("KillAuraPresenterTest passed: " + checks + " checks");
    }
}
