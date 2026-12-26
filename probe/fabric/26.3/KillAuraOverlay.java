package nocturne;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import nocturne.combat.KillAura;
import nocturne.world.Esp2D;

// Fabric 26.3 Kill Aura 宿主适配；纯逻辑在 nocturne.combat.KillAura。
// Fabric 26.3 Kill Aura host adapter; pure logic lives in nocturne.combat.KillAura.
final class KillAuraOverlay {
    private static final int ESP_COLOR = 0xFFFF85A1;

    private final Settings settings;
    private final Host host;
    private final KillAura model;
    private final Map<Long, Entity> entities = new HashMap<>();
    private final Map<Long, Float> lastHealth = new HashMap<>();
    private final double[] bounds = new double[6];
    private boolean enabled;
    private String state = "";
    private Object lastWorld;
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

    void tick(Minecraft game) {
        KillAura.Config config = model.config();
        boolean next = settings.flag("killAura", false);
        if (next != enabled) {
            enabled = next;
            model.reset();
            clearTarget();
            System.out.println("[Nocturne] killaura enabled=" + enabled);
        }
        syncConfig();
        Object level = game.level;
        Player player = game.player;
        if (level != null && player != null && !game.hasSingleplayerServer()) {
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
        if (game.gui.screen() != null) {
            transition("paused:screen");
            model.reset();
            clearTarget();
            return;
        }
        if (!game.isWindowActive()) {
            transition("paused:inactive");
            model.reset();
            clearTarget();
            return;
        }
        if (player.getHealth() <= 0.0f) {
            transition("paused:dead");
            model.reset();
            clearTarget();
            return;
        }
        if (player.isSpectator()) {
            transition("paused:spectator");
            model.reset();
            clearTarget();
            return;
        }
        if (player.getVehicle() != null) {
            transition("paused:vehicle");
            model.reset();
            clearTarget();
            return;
        }
        if (config.pauseOnEat && player.isUsingItem()) {
            transition("paused:use");
            model.reset();
            clearTarget();
            return;
        }
        transition("active");
        long now = System.currentTimeMillis();
        Vec3 eye = player.getEyePosition(1.0f);
        float playerYaw = player.getYRot();
        float playerPitch = player.getXRot();
        entities.clear();
        List<KillAura.Target> targets = new ArrayList<KillAura.Target>();
        for (Entity entity : game.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity) || entity instanceof ArmorStand || entity == player) {
                continue;
            }
            LivingEntity living = (LivingEntity) entity;
            long id = entity.getId();
            float hp = living.getHealth();
            boolean alive = hp > 0.0f;
            targets.add(new KillAura.Target(id, category(entity), entity.getX(), entity.getY(),
                    entity.getZ(), entity.getBbWidth(), entity.getBbHeight(), hp, alive,
                    entity.isInvisible(), false));
            entities.put(id, entity);
            Float previous = lastHealth.get(id);
            if (previous != null && previous.floatValue() != hp && hp > 0.0f) {
                System.out.println("[Nocturne] killaura damage id=" + id + " health=" + hp);
            }
            lastHealth.put(id, hp);
        }
        model.select(targets, eye.x, eye.y, eye.z, playerYaw, playerPitch);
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
        Entity entity = entities.get(target.id);
        KillAura.Aim goal = model.aim(target, eye.x, eye.y, eye.z);
        KillAura.Aim turned = model.approach(playerYaw, playerPitch, goal, now);
        player.setYRot(turned.yaw);
        player.setXRot(turned.pitch);
        boolean aimed = model.aimed(turned, goal);
        boolean visible = entity != null && distance <= config.aimRange
                && player.hasLineOfSight(entity);
        boolean hitReady = !config.hitSelect
                || !(entity instanceof Player)
                || ((LivingEntity) entity).hurtTime <= 1
                || player.hurtTime >= 6;
        if (!model.canAttack(now, 1.0f, aimed && visible && hitReady)) {
            return;
        }
        if (entity == null || game.gameMode == null) {
            return;
        }
        LivingEntity living = (LivingEntity) entity;
        float before = living.getHealth();
        game.gameMode.attack(player, entity);
        if (config.swingHand) {
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        }
        model.recordAttack(now);
        float after = living.getHealth();
        System.out.println("[Nocturne] killaura attack id=" + target.id
                + " before=" + before + " after=" + after);
    }

    void renderEsp(Minecraft game, int width, int height, float fov,
                   double cx, double cy, double cz, float yaw, float pitch, float partial) {
        KillAura.Config config = model.config();
        if (!config.esp || game.gui.screen() != null) {
            return;
        }
        Entity entity = entities.get(currentTargetId);
        if (entity == null) {
            return;
        }
        Vec3 p = entity.getPosition(partial);
        double radius = entity.getBbWidth() / 2.0;
        double size = entity.getBbHeight();
        double[] projected = ReferenceProjection.bounds(width, height, fov,
                cx, cy, cz, yaw, pitch, p.x, p.y, p.z, radius, size,
                host.fontHeight(), bounds);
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

    private static KillAura.Category category(Entity entity) {
        if (entity instanceof Player) {
            return KillAura.Category.PLAYER;
        }
        if (entity instanceof Villager) {
            return KillAura.Category.VILLAGER;
        }
        if (entity instanceof Animal) {
            return KillAura.Category.ANIMAL;
        }
        if (entity instanceof Monster) {
            return KillAura.Category.MONSTER;
        }
        return KillAura.Category.OTHER;
    }
}
