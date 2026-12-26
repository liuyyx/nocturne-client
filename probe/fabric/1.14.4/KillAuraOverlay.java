package nocturne;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.*;
import nocturne.combat.KillAura;
import nocturne.world.Esp2D;
import org.lwjgl.glfw.GLFW;

// Fabric 1.14.4 Kill Aura 宿主适配；纯逻辑在 nocturne.combat.KillAura。
// Fabric 1.14.4 Kill Aura host adapter; pure logic lives in nocturne.combat.KillAura.
final class KillAuraOverlay {
    private static final int ESP_COLOR = 0xFFFF85A1;

    private final Settings settings;
    private final Host host;
    private final KillAura model;
    private final Map<Long, class_1297> entities = new HashMap<>();
    private final Map<Long, Float> lastHealth = new HashMap<>();
    private final double[] bounds = new double[6];
    private boolean enabled;
    private String state = "";
    private class_638 lastWorld;
    private long lastTargetId = Long.MIN_VALUE;
    private long currentTargetId = Long.MIN_VALUE;

    KillAuraOverlay(Settings settings, Host host) {
        this.settings = settings;
        this.host = host;
        this.model = new KillAura(new KillAura.Config());
        syncConfig();
        this.enabled = settings.flag("killAura", false);
    }

    private void syncConfig() {
        KillAura.Config config = model.config();
        double range = settings.number("killAuraRange", 4);
        config.searchRange = range;
        config.aimRange = Math.min(3.0, range);
        config.cps = settings.number("killAuraCps", 12);
        config.players = settings.flag("killAuraPlayers", true);
        config.mobs = settings.flag("killAuraMobs", true);
        config.animals = settings.flag("killAuraAnimals", true);
        config.esp = settings.flag("killAuraEsp", true);
    }

    private static String runtimeToken(String state) {
        if ("active".equals(state)) {
            return "active";
        }
        if ("idle".equals(state)) {
            return "idle";
        }
        if ("paused:screen".equals(state)) {
            return "paused-screen";
        }
        if ("paused:inactive".equals(state)) {
            return "paused-inactive";
        }
        if ("paused:dead".equals(state) || "paused:spectator".equals(state)
                || "paused:vehicle".equals(state) || "paused:riding".equals(state)
                || "paused:use".equals(state) || "paused:using".equals(state)
                || "unsupported".equals(state)) {
            return "paused-world";
        }
        return null;
    }

    private void transition(String next) {
        if (!next.equals(state)) {
            state = next;
            System.out.println("[Nocturne] killaura state=" + state);
            settings.runtime("killAura", runtimeToken(state));
        }
    }

    private void clearTarget() {
        if (currentTargetId != Long.MIN_VALUE) {
            System.out.println("[Nocturne] killaura target cleared id=" + currentTargetId);
        }
        lastTargetId = Long.MIN_VALUE;
        currentTargetId = Long.MIN_VALUE;
    }

    void tick(class_310 game) {
        KillAura.Config config = model.config();
        boolean next = settings.flag("killAura", false);
        if (next != enabled) {
            enabled = next;
            model.reset();
            clearTarget();
            System.out.println("[Nocturne] killaura enabled=" + enabled);
        }
        syncConfig();
        class_638 level = game.field_1687;
        class_1657 player = game.field_1724;
        if (level != null && player != null && !game.method_1542()) {
            transition("unsupported");
            model.reset();
            clearTarget();
            lastWorld = null;
            entities.clear();
            lastHealth.clear();
            return;
        }
        if (level != lastWorld) {
            lastWorld = level;
            model.reset();
            entities.clear();
            lastHealth.clear();
            clearTarget();
            System.out.println("[Nocturne] killaura world changed");
        }
        if (!enabled) {
            transition("disabled");
            return;
        }
        if (level == null || player == null) {
            transition("idle");
            model.reset();
            clearTarget();
            return;
        }
        if (game.field_1755 != null) {
            transition("paused:screen");
            model.reset();
            clearTarget();
            return;
        }
        // 1.14.4 窗口字段为 field_1704（无 method_22683，javap 核对）。
        // 1.14.4 window is field_1704 (no method_22683, javap verified).
        if (GLFW.glfwGetWindowAttrib(game.field_1704.method_4490(), GLFW.GLFW_FOCUSED)
                != GLFW.GLFW_TRUE) {
            transition("paused:inactive");
            model.reset();
            clearTarget();
            return;
        }
        if (player.method_6032() <= 0.0f) {
            transition("paused:dead");
            model.reset();
            clearTarget();
            return;
        }
        if (player.method_7325()) {
            transition("paused:spectator");
            model.reset();
            clearTarget();
            return;
        }
        if (player.method_5854() != null) {
            transition("paused:vehicle");
            model.reset();
            clearTarget();
            return;
        }
        if (config.pauseOnEat && player.method_6115()) {
            transition("paused:use");
            model.reset();
            clearTarget();
            return;
        }
        transition("active");
        long now = System.currentTimeMillis();
        class_243 eye = player.method_5836(1.0f);
        float playerYaw = player.field_6031;
        float playerPitch = player.field_5965;
        entities.clear();
        List<KillAura.Target> targets = new ArrayList<KillAura.Target>();
        for (class_1297 entity : level.method_18112()) {
            if (!(entity instanceof class_1309) || entity instanceof class_1531 || entity == player) {
                continue;
            }
            class_1309 living = (class_1309) entity;
            long id = entity.method_5628();
            class_243 p = entity.method_19538();
            float hp = living.method_6032();
            boolean alive = hp > 0.0f;
            targets.add(new KillAura.Target(id, category(entity), p.field_1352, p.field_1351,
                    p.field_1350, entity.method_17681(), entity.method_17682(), hp, alive,
                    entity.method_5681(), false));
            entities.put(id, entity);
            Float previous = lastHealth.get(id);
            if (previous != null && previous.floatValue() != hp && hp > 0.0f) {
                System.out.println("[Nocturne] killaura damage id=" + id + " health=" + hp);
            }
            lastHealth.put(id, hp);
        }
        model.select(targets, eye.field_1352, eye.field_1351, eye.field_1350,
                playerYaw, playerPitch);
        KillAura.Target target = model.choose(now);
        if (target == null) {
            clearTarget();
            return;
        }
        double distance = Double.MAX_VALUE;
        for (KillAura.Candidate candidate : model.candidates()) {
            if (candidate.target.id == target.id) {
                distance = candidate.distance;
                break;
            }
        }
        if (target.id != lastTargetId) {
            lastTargetId = target.id;
            currentTargetId = target.id;
            System.out.println("[Nocturne] killaura target id=" + target.id
                    + " category=" + target.category + " health=" + target.health
                    + " distance=" + distance + " candidates=" + model.candidates().size()
                    + " esp=" + (config.esp ? config.espMode : "OFF"));
        }
        currentTargetId = target.id;
        class_1297 entity = entities.get(target.id);
        KillAura.Aim goal = model.aim(target, eye.field_1352, eye.field_1351, eye.field_1350);
        KillAura.Aim turned = model.approach(playerYaw, playerPitch, goal, now);
        // 1.14.4 公开字段：field_6031 = yaw，field_5965 = pitch（javap 核对）。
        // 1.14.4 public fields: field_6031 = yaw, field_5965 = pitch (javap verified).
        player.field_6031 = turned.yaw;
        player.field_5965 = turned.pitch;
        boolean aimed = model.aimed(turned, goal);
        boolean visible = entity != null && distance <= config.aimRange
                && player.method_6057(entity);
        boolean hitReady = !config.hitSelect
                || !(entity instanceof class_1657)
                || entity.field_6008 <= 1
                || player.field_6008 >= 6;
        if (!model.canAttack(now, 1.0f, aimed && visible && hitReady)) {
            return;
        }
        if (entity == null || game.field_1761 == null) {
            return;
        }
        class_1309 living = (class_1309) entity;
        float before = living.method_6032();
        game.field_1761.method_2918(player, entity);
        if (config.swingHand) {
            player.method_6104(class_1268.field_5808);
        }
        model.recordAttack(now);
        float after = living.method_6032();
        System.out.println("[Nocturne] killaura attack id=" + target.id
                + " before=" + before + " after=" + after);
    }

    void renderEsp(class_310 game, int width, int height, float fov,
                   double cx, double cy, double cz, float yaw, float pitch, float partial) {
        KillAura.Config config = model.config();
        if (!config.esp || game.field_1755 != null) {
            return;
        }
        class_1297 entity = entities.get(currentTargetId);
        if (entity == null) {
            return;
        }
        class_243 p = lerpPos(entity, partial);
        double radius = entity.method_17681() / 2.0;
        double size = entity.method_17682();
        double[] projected = ReferenceProjection.bounds(width, height, fov,
                cx, cy, cz, yaw, pitch, p.field_1352, p.field_1351, p.field_1350,
                radius, size, host.fontHeight(), bounds);
        if (projected == null) {
            return;
        }
        int[] box = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                width, height);
        if (box == null) {
            return;
        }
        host.outline(box[0], box[1], box[2] - box[0], box[3] - box[1], ESP_COLOR);
    }

    // 1.14.4 无 method_30950(float)，按上一 tick 位置与当前坐标线性插值。
    // 1.14.4 has no method_30950(float); linearly interpolate previous-tick and current positions.
    private static class_243 lerpPos(class_1297 entity, float partial) {
        class_243 current = entity.method_19538();
        return new class_243(
                entity.field_6014 + (current.field_1352 - entity.field_6014) * partial,
                entity.field_6036 + (current.field_1351 - entity.field_6036) * partial,
                entity.field_5969 + (current.field_1350 - entity.field_5969) * partial);
    }

    private static KillAura.Category category(class_1297 entity) {
        if (entity instanceof class_1657) {
            return KillAura.Category.PLAYER;
        }
        if (entity instanceof class_1646) {
            return KillAura.Category.VILLAGER;
        }
        if (entity instanceof class_1429) {
            return KillAura.Category.ANIMAL;
        }
        if (entity instanceof class_1569) {
            return KillAura.Category.MONSTER;
        }
        return KillAura.Category.OTHER;
    }
}
