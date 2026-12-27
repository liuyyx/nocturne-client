package nocturne;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nocturne.combat.KillAura;
import nocturne.world.Esp2D;

/** Shared Kill Aura presenter; depends only on KillAuraCapabilities and pure models. */
public final class KillAuraPresenter {
    private static final int ESP_COLOR = 0xFFFF85A1;

    private final KillAuraCapabilities.SettingsView settings;
    private final KillAuraCapabilities.PlayerView player;
    private final KillAuraCapabilities.Entities entities;
    private final KillAuraCapabilities.Attack attack;
    private final KillAuraCapabilities.Render render;
    private final KillAuraCapabilities.Camera camera;
    private final KillAuraCapabilities.RuntimeReporter runtime;
    private final KillAuraCapabilities.Log log;
    private final KillAuraCapabilities.WorldView world;
    private final KillAuraCapabilities.ScreenView screen;
    private final KillAuraCapabilities.WindowView window;
    private final KillAura model;
    private final Map<Long, KillAuraCapabilities.EntityView> currentEntities = new HashMap<>();
    private final Map<Long, Float> lastHealth = new HashMap<>();
    private final double[] bounds = new double[6];
    private boolean enabled;
    private String state = "";
    private Object lastWorld;
    private long lastTargetId = Long.MIN_VALUE;
    private long currentTargetId = Long.MIN_VALUE;

    public KillAuraPresenter(KillAuraCapabilities.Context context) {
        this.settings = context.settings();
        this.player = context.player();
        this.entities = context.entities();
        this.attack = context.attack();
        this.render = context.render();
        this.camera = context.camera();
        this.runtime = context.runtime();
        this.log = context.log();
        this.world = context.world();
        this.screen = context.screen();
        this.window = context.window();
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
        config.villagers = settings.flag("killAuraVillagers", false);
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
            log.info("[Nocturne] killaura state=" + state);
            runtime.runtime("killAura", runtimeToken(state));
        }
    }

    private void clearTarget() {
        if (currentTargetId != Long.MIN_VALUE) {
            log.info("[Nocturne] killaura target cleared id=" + currentTargetId);
        }
        lastTargetId = Long.MIN_VALUE;
        currentTargetId = Long.MIN_VALUE;
    }

    public void tick() {
        boolean next = settings.flag("killAura", false);
        if (next != enabled) {
            enabled = next;
            model.reset();
            clearTarget();
            log.info("[Nocturne] killaura enabled=" + enabled);
        }
        Object level = world.worldObject();
        boolean playerPresent = player.present();
        if (level != null && playerPresent && !world.singleplayer()) {
            transition("unsupported");
            model.reset();
            clearTarget();
            lastWorld = null;
            currentEntities.clear();
            lastHealth.clear();
            entities.clear();
            return;
        }
        if (level != lastWorld) {
            lastWorld = level;
            model.reset();
            currentEntities.clear();
            lastHealth.clear();
            entities.clear();
            clearTarget();
            log.info("[Nocturne] killaura world changed");
        }
        if (!enabled) {
            transition("disabled");
            return;
        }
        syncConfig();
        KillAura.Config config = model.config();
        if (level == null || !playerPresent) {
            transition("idle");
            model.reset();
            clearTarget();
            return;
        }
        if (screen.screenOpen()) {
            transition("paused:screen");
            model.reset();
            clearTarget();
            return;
        }
        if (!window.focused()) {
            transition("paused:inactive");
            model.reset();
            clearTarget();
            return;
        }
        if (player.dead()) {
            transition("paused:dead");
            model.reset();
            clearTarget();
            return;
        }
        if (player.spectator()) {
            transition("paused:spectator");
            model.reset();
            clearTarget();
            return;
        }
        if (player.inVehicle()) {
            transition("paused:vehicle");
            model.reset();
            clearTarget();
            return;
        }
        if (config.pauseOnEat && player.usingItem()) {
            transition("paused:use");
            model.reset();
            clearTarget();
            return;
        }
        transition("active");
        long now = System.currentTimeMillis();
        double[] eye = player.eye();
        float playerYaw = player.playerYaw();
        float playerPitch = player.playerPitch();
        currentEntities.clear();
        List<KillAura.Target> targets = new ArrayList<KillAura.Target>();
        for (KillAuraCapabilities.EntityView entity : entities.entities(1.0f)) {
            if (!entity.living || entity.fixture || entity.self) {
                continue;
            }
            long id = entity.id;
            float hp = entity.health;
            boolean alive = hp > 0.0f;
            targets.add(new KillAura.Target(id, entity.category, entity.x, entity.y, entity.z,
                    entity.width, entity.height, hp, alive, entity.invisible, false));
            currentEntities.put(id, entity);
            Float previous = lastHealth.get(id);
            if (previous != null && previous.floatValue() != hp && hp > 0.0f) {
                log.info("[Nocturne] killaura damage id=" + id + " health=" + hp);
            }
            lastHealth.put(id, hp);
        }
        model.select(targets, eye[0], eye[1], eye[2], playerYaw, playerPitch);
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
            log.info("[Nocturne] killaura target id=" + target.id
                    + " category=" + target.category + " health=" + target.health
                    + " distance=" + distance + " candidates=" + model.candidates().size()
                    + " esp=" + (config.esp ? config.espMode : "OFF"));
        }
        currentTargetId = target.id;
        KillAuraCapabilities.EntityView entity = currentEntities.get(target.id);
        KillAura.Aim goal = model.aim(target, eye[0], eye[1], eye[2]);
        KillAura.Aim turned = model.approach(playerYaw, playerPitch, goal, now);
        player.setRotation(turned.yaw, turned.pitch);
        boolean aimed = model.aimed(turned, goal);
        boolean visible = entity != null && distance <= config.aimRange
                && entities.visible(target.id);
        boolean hitReady = !config.hitSelect || attack.hitSelectReady(target.id);
        if (!model.canAttack(now, 1.0f, aimed && visible && hitReady)) {
            return;
        }
        if (entity == null || !attack.available()) {
            return;
        }
        float before = attack.health(target.id);
        attack.attack(target.id);
        if (config.swingHand) {
            attack.swingMainHand();
        }
        model.recordAttack(now);
        float after = attack.health(target.id);
        log.info("[Nocturne] killaura attack id=" + target.id
                + " before=" + before + " after=" + after);
    }

    public void renderEsp() {
        if (!enabled) {
            return;
        }
        KillAura.Config config = model.config();
        if (!config.esp || screen.screenOpen()) {
            return;
        }
        KillAuraCapabilities.EntityView entity = currentEntities.get(currentTargetId);
        if (entity == null) {
            return;
        }
        double[] pos = entities.position(entity.id, camera.partial());
        if (pos == null) {
            return;
        }
        double radius = entity.width / 2.0;
        double size = entity.height;
        double[] projected = ReferenceProjection.bounds(camera.width(), camera.height(),
                camera.fov(), camera.eyeX(), camera.eyeY(), camera.eyeZ(), camera.yaw(),
                camera.pitch(), pos[0], pos[1], pos[2], radius, size, render.fontHeight(), bounds);
        if (projected == null) {
            return;
        }
        int[] box = Esp2D.clip(projected[0], projected[1], projected[2], projected[3],
                camera.width(), camera.height());
        if (box == null) {
            return;
        }
        render.outline(box[0], box[1], box[2] - box[0], box[3] - box[1], ESP_COLOR);
    }
}
