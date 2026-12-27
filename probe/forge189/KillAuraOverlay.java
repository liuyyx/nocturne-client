package nocturne;

import nocturne.combat.KillAura;
import nocturne.world.Esp2D;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_LINES;
import static org.lwjgl.opengl.GL11.GL_LINE_LOOP;
import static org.lwjgl.opengl.GL11.GL_LINE_STRIP;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.glBegin;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glColor4ub;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glEnd;
import static org.lwjgl.opengl.GL11.glLineWidth;
import static org.lwjgl.opengl.GL11.glVertex2i;

// Forge 1.8.9 P11.1 Kill Aura 宿主适配；纯逻辑在 nocturne.combat.KillAura。
// Forge 1.8.9 P11.1 Kill Aura host adapter; pure logic lives in nocturne.combat.KillAura.
final class KillAuraOverlay {
    private final Object game;
    private final Field worldField;
    private final Field playerField;
    private final Field screenField;
    private final Settings settings;
    private final Method local;
    private final Field controllerField;
    private final Field entitiesField;
    private final Field posX;
    private final Field posY;
    private final Field posZ;
    private final Field width;
    private final Field height;
    private final Field dead;
    private final Field hurtTime;
    private final Field riding;
    private final Field yaw;
    private final Field pitch;
    private final Method health;
    private final Method invisible;
    private final Method canSee;
    private final Method eyeHeight;
    private final Method usingItem;
    private final Method spectator;
    private final Method swing;
    private final Method attack;
    private final Method entityId;
    private final Class<?> living;
    private final Class<?> armorStand;
    private final Class<?> playerClass;
    private final Class<?> villager;
    private final Class<?> waterMob;
    private final Class<?> animal;
    private final Class<?> ambient;
    private final Class<?> monster;
    private final KillAura model;
    private final boolean debug;
    private final Map<Long, Object> entities = new HashMap<Long, Object>();
    private final Map<Long, Float> lastHealth = new HashMap<Long, Float>();
    private final Map<Long, DeobfEffect> deobfEffects = new LinkedHashMap<Long, DeobfEffect>();
    private final double[] reference = new double[6];
    private boolean enabled = true;
    private boolean keyHeld;
    private String state = "";
    private Object lastWorld;
    private long lastTargetId = Long.MIN_VALUE;
    private long currentTargetId = Long.MIN_VALUE;
    private long lastDebugLog;

    KillAuraOverlay(Object game, Field worldField, Field playerField, Field screenField,
                    Settings settings, Method local)
            throws ReflectiveOperationException {
        this.game = game;
        this.worldField = worldField;
        this.playerField = playerField;
        this.screenField = screenField;
        this.settings = settings;
        this.local = local;
        Class<?> mc = game.getClass();
        controllerField = mc.getField("field_71442_b");
        entitiesField = worldField.getType().getField("field_72996_f");
        Class<?> entity = Class.forName("net.minecraft.entity.Entity");
        living = Class.forName("net.minecraft.entity.EntityLivingBase");
        armorStand = Class.forName("net.minecraft.entity.item.EntityArmorStand");
        playerClass = Class.forName("net.minecraft.entity.player.EntityPlayer");
        villager = Class.forName("net.minecraft.entity.passive.EntityVillager");
        waterMob = Class.forName("net.minecraft.entity.passive.EntityWaterMob");
        animal = Class.forName("net.minecraft.entity.passive.EntityAnimal");
        ambient = Class.forName("net.minecraft.entity.passive.EntityAmbientCreature");
        monster = Class.forName("net.minecraft.entity.monster.EntityMob");
        posX = entity.getField("field_70165_t");
        posY = entity.getField("field_70163_u");
        posZ = entity.getField("field_70161_v");
        width = entity.getField("field_70130_N");
        height = entity.getField("field_70131_O");
        dead = entity.getField("field_70128_L");
        hurtTime = living.getField("field_70737_aN");
        riding = entity.getField("field_70154_o");
        yaw = entity.getField("field_70177_z");
        pitch = entity.getField("field_70125_A");
        health = living.getMethod("func_110143_aJ");
        invisible = entity.getMethod("func_82150_aj");
        eyeHeight = entity.getMethod("func_70047_e");
        canSee = playerClass.getMethod("func_70685_l", entity);
        usingItem = playerClass.getMethod("func_71039_bw");
        Method spec = null;
        try {
            spec = playerClass.getMethod("func_175149_v");
        } catch (NoSuchMethodException ignored) {
            // 旧版无旁观者入口时按非旁观者处理。
        }
        spectator = spec;
        swing = living.getMethod("func_71038_i");
        Class<?> controller = Class.forName("net.minecraft.client.multiplayer.PlayerControllerMP");
        attack = controller.getMethod("func_78764_a", playerClass, entity);
        entityId = entity.getMethod("func_145782_y");
        // settings 存在时禁用 legacy env 配置，由 syncConfig 应用 GUI 值。
        // With settings, skip legacy env config; syncConfig applies GUI values.
        model = new KillAura(settings == null ? configure() : new KillAura.Config());
        debug = envBool("NOCTURNE_KA_DEBUG", false);
        enabled = settings == null ? true : settings.flag("killAura", false);
        syncConfig();
    }

    private void syncConfig() {
        if (settings == null) {
            return;
        }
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

    private static KillAura.Config configure() {
        KillAura.Config config = new KillAura.Config();
        config.pauseOnEat = envBool("NOCTURNE_KA_PAUSE_EAT", config.pauseOnEat);
        config.hitSelect = envBool("NOCTURNE_KA_HITSELECT", config.hitSelect);
        String mode = System.getenv("NOCTURNE_KA_MODE");
        if ("1.9".equals(mode) || "1.9+".equals(mode)) {
            config.mode = KillAura.AttackMode.V1_9_PLUS;
        }
        if ("SWITCH".equalsIgnoreCase(System.getenv("NOCTURNE_KA_TARGET"))) {
            config.targetMode = KillAura.TargetMode.SWITCH;
        }
        config.switchDelay = envInt("NOCTURNE_KA_SWITCH_MS", config.switchDelay);
        String priority = System.getenv("NOCTURNE_KA_PRIORITY");
        if (priority != null) {
            try {
                config.priority = KillAura.Priority.valueOf(priority.toUpperCase());
            } catch (IllegalArgumentException ignored) {
                // 非法值保留默认，便于离线测试暴露配置错误。
                System.err.println("[Nocturne] killaura invalid priority: " + priority);
            }
        }
        config.searchRange = envDouble("NOCTURNE_KA_SEARCH", config.searchRange);
        config.aimRange = envDouble("NOCTURNE_KA_AIM", config.aimRange);
        config.fov = envDouble("NOCTURNE_KA_FOV", config.fov);
        config.rotationSpeed = envDouble("NOCTURNE_KA_SPEED", config.rotationSpeed);
        config.cps = envInt("NOCTURNE_KA_CPS", config.cps);
        config.players = envBool("NOCTURNE_KA_PLAYERS", config.players);
        config.mobs = envBool("NOCTURNE_KA_MOBS", config.mobs);
        config.animals = envBool("NOCTURNE_KA_ANIMALS", config.animals);
        config.villagers = envBool("NOCTURNE_KA_VILLAGERS", config.villagers);
        config.ambient = envBool("NOCTURNE_KA_AMBIENT", config.ambient);
        config.water = envBool("NOCTURNE_KA_WATER", config.water);
        config.others = envBool("NOCTURNE_KA_OTHERS", config.others);
        config.invisible = envBool("NOCTURNE_KA_INVISIBLE", config.invisible);
        config.swingHand = envBool("NOCTURNE_KA_SWING", config.swingHand);
        config.esp = envBool("NOCTURNE_KA_ESP", config.esp);
        String espMode = System.getenv("NOCTURNE_KA_ESP_MODE");
        if (espMode != null) {
            try {
                config.espMode = KillAura.EspMode.valueOf(espMode.replace('-', '_').toUpperCase());
            } catch (IllegalArgumentException ignored) {
                System.err.println("[Nocturne] killaura invalid esp mode: " + espMode);
            }
        }
        config.espSize = envDouble("NOCTURNE_KA_ESP_SIZE", config.espSize);
        config.circleRadius = envDouble("NOCTURNE_KA_CIRCLE", config.circleRadius);
        config.deobfSize = envDouble("NOCTURNE_KA_DEOBF_SIZE", config.deobfSize);
        config.deobfSpins = envDouble("NOCTURNE_KA_DEOBF_SPINS", config.deobfSpins);
        config.deobfWobble = envDouble("NOCTURNE_KA_DEOBF_WOBBLE", config.deobfWobble);
        config.deobfFlyHeight = envDouble("NOCTURNE_KA_DEOBF_FLY", config.deobfFlyHeight);
        config.espMain = envColor("NOCTURNE_KA_ESP_MAIN", config.espMain);
        config.espSecond = envColor("NOCTURNE_KA_ESP_SECOND", config.espSecond);
        return config;
    }

    private static int envColor(String key, int fallback) {
        String value = System.getenv(key);
        if (value == null) {
            return fallback;
        }
        try {
            String hex = value.startsWith("#") ? value.substring(1) : value;
            return (int) Long.parseLong(hex, 16);
        } catch (NumberFormatException error) {
            return fallback;
        }
    }

    private static boolean envBool(String key, boolean fallback) {
        String value = System.getenv(key);
        return value == null ? fallback : "1".equals(value) || "true".equalsIgnoreCase(value);
    }

    private static double envDouble(String key, double fallback) {
        String value = System.getenv(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException error) {
            return fallback;
        }
    }

    private static int envInt(String key, int fallback) {
        String value = System.getenv(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException error) {
            return fallback;
        }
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
            if (settings != null) {
                settings.runtime("killAura", runtimeToken(state));
            }
        }
    }

    private void clearTarget() {
        if (currentTargetId != Long.MIN_VALUE) {
            System.out.println("[Nocturne] killaura target cleared id=" + currentTargetId);
        }
        lastTargetId = Long.MIN_VALUE;
        currentTargetId = Long.MIN_VALUE;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) throws ReflectiveOperationException {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        KillAura.Config config = model.config();
        if (!config.esp || config.espMode != KillAura.EspMode.DEOBF) {
            deobfEffects.clear();
        }
        boolean playing = screenField.get(game) == null && worldField.get(game) != null
                && playerField.get(game) != null;
        if (settings != null) {
            boolean next = settings.flag("killAura", false);
            if (next != enabled) {
                enabled = next;
                model.reset();
                clearTarget();
                deobfEffects.clear();
                System.out.println("[Nocturne] killaura enabled=" + enabled);
            }
            syncConfig();
        } else {
            boolean down = playing && Keyboard.isKeyDown(Keyboard.KEY_K);
            if (down && !keyHeld) {
                enabled = !enabled;
                model.reset();
                clearTarget();
                deobfEffects.clear();
                System.out.println("[Nocturne] killaura enabled=" + enabled);
            }
            keyHeld = down;
        }
        Object level = worldField.get(game);
        Object player = playerField.get(game);
        if (level != null && player != null && !(Boolean) local.invoke(game)) {
            transition("unsupported");
            model.reset();
            clearTarget();
            lastWorld = null;
            entities.clear();
            lastHealth.clear();
            deobfEffects.clear();
            return;
        }
        if (level != lastWorld) {
            lastWorld = level;
            model.reset();
            entities.clear();
            lastHealth.clear();
            deobfEffects.clear();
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
        if (screenField.get(game) != null) {
            transition("paused:screen");
            model.reset();
            clearTarget();
            return;
        }
        if (!Display.isActive()) {
            transition("paused:inactive");
            model.reset();
            clearTarget();
            return;
        }
        if ((Float) health.invoke(player) <= 0.0f) {
            transition("paused:dead");
            model.reset();
            clearTarget();
            return;
        }
        if (spectator != null && (Boolean) spectator.invoke(player)) {
            transition("paused:spectator");
            model.reset();
            clearTarget();
            return;
        }
        if (riding.get(player) != null) {
            transition("paused:vehicle");
            model.reset();
            clearTarget();
            return;
        }
        if (config.pauseOnEat && (Boolean) usingItem.invoke(player)) {
            transition("paused:use");
            model.reset();
            clearTarget();
            return;
        }
        transition("active");
        long now = System.currentTimeMillis();
        if (config.esp && config.espMode == KillAura.EspMode.DEOBF) {
            pruneDeobf(now);
        }
        double eyeY = posY.getDouble(player) + (Float) eyeHeight.invoke(player);
        float playerYaw = yaw.getFloat(player);
        float playerPitch = pitch.getFloat(player);
        entities.clear();
        List<KillAura.Target> targets = new ArrayList<KillAura.Target>();
        for (Object entity : (List<?>) entitiesField.get(level)) {
            if (!living.isInstance(entity) || armorStand.isInstance(entity) || entity == player) {
                continue;
            }
            long id = ((Integer) entityId.invoke(entity)).longValue();
            entities.put(id, entity);
            KillAura.Category category = category(entity);
            float hp = (Float) health.invoke(entity);
            boolean deadFlag = dead.getBoolean(entity);
            targets.add(new KillAura.Target(id, category, posX.getDouble(entity),
                    posY.getDouble(entity), posZ.getDouble(entity), width.getFloat(entity),
                    height.getFloat(entity), hp, !deadFlag && hp > 0.0f,
                    (Boolean) invisible.invoke(entity), false));
            Float previous = lastHealth.get(id);
            if (previous != null && previous != hp && hp > 0.0f) {
                System.out.println("[Nocturne] killaura damage id=" + id + " health=" + hp);
            }
            lastHealth.put(id, hp);
        }
        model.select(targets, posX.getDouble(player), eyeY, posZ.getDouble(player),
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
        Object entity = entities.get(target.id);
        KillAura.Aim goal = model.aim(target, posX.getDouble(player), eyeY,
                posZ.getDouble(player));
        KillAura.Aim turned = model.approach(playerYaw, playerPitch, goal, now);
        yaw.setFloat(player, turned.yaw);
        pitch.setFloat(player, turned.pitch);
        boolean aimed = model.aimed(turned, goal);
        boolean visible = entity != null && distance <= model.config().aimRange
                && (Boolean) canSee.invoke(player, entity);
        boolean hitReady = !model.config().hitSelect
                || !playerClass.isInstance(entity)
                || hurtTime.getInt(entity) <= 1
                || hurtTime.getInt(player) >= 6;
        if (!model.canAttack(now, 1.0f, aimed && visible && hitReady)) {
            if (debug && now - lastDebugLog >= 1000L) {
                lastDebugLog = now;
                System.out.println("[Nocturne] killaura wait aimed=" + aimed
                        + " visible=" + visible + " hitReady=" + hitReady
                        + " distance=" + distance + " target=" + target.id);
            }
            return;
        }
        Object controller = controllerField.get(game);
        float before = (Float) health.invoke(entity);
        attack.invoke(controller, player, entity);
        if (config.swingHand) {
            swing.invoke(player);
        }
        model.recordAttack(now);
        if (config.esp && config.espMode == KillAura.EspMode.DEOBF) {
            markDeobf(target.id, entity, now);
        }
        float after = (Float) health.invoke(entity);
        System.out.println("[Nocturne] killaura attack id=" + target.id
                + " before=" + before + " after=" + after);
    }

    void renderEsp(Object player, int w, int h, FloatBuffer view, FloatBuffer projection)
            throws ReflectiveOperationException {
        KillAura.Config config = model.config();
        if (!config.esp || screenField.get(game) != null) {
            return;
        }
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        if (config.espMode == KillAura.EspMode.DEOBF) {
            drawDeobf(player, w, h, config, view, projection);
        } else {
            drawTargetEsp(player, w, h, config, view, projection);
        }
    }

    private void drawTargetEsp(Object player, int w, int h, KillAura.Config config,
                               FloatBuffer view, FloatBuffer projection)
            throws ReflectiveOperationException {
        Object entity = entities.get(currentTargetId);
        if (entity == null) {
            return;
        }
        double[] bounds = bounds(player, posX.getDouble(entity), posY.getDouble(entity),
                posZ.getDouble(entity), width.getFloat(entity) / 2.0,
                height.getFloat(entity), w, h, view, projection);
        if (bounds == null) {
            return;
        }
        int[] box = Esp2D.clip(bounds[0], bounds[1], bounds[2], bounds[3], w, h);
        if (box == null) {
            return;
        }
        long now = System.currentTimeMillis();
        switch (config.espMode) {
            case CAPTURE_MARK:
                drawCaptureMark(box, config, now);
                break;
            case FIREFLY:
                drawFirefly(box, config, now);
                break;
            case CIRCLE:
            default:
                drawCircle(box, config, now);
                break;
        }
    }

    private double[] bounds(Object player, double x, double y, double z,
                            double radius, double size, int w, int h,
                            FloatBuffer view, FloatBuffer projection)
            throws ReflectiveOperationException {
        double cx = posX.getDouble(player);
        double cy = posY.getDouble(player) + (Float) eyeHeight.invoke(player);
        double cz = posZ.getDouble(player);
        return ReferenceProjection.boundsMatrix(w, h, projection, view,
                x - cx, y - cy, z - cz, radius, size, 8, reference);
    }

    private void drawCircle(int[] box, KillAura.Config config, long now) {
        int cx = (box[0] + box[2]) / 2;
        int cy = box[3] - Math.max(4, (box[3] - box[1]) / 6);
        double rx = Math.max(8.0, (box[2] - box[0]) * 0.5 * (config.circleRadius / 0.75));
        double ry = Math.max(4.0, (box[3] - box[1]) * 0.16);
        float pulse = 0.75f + 0.25f * (float) Math.sin(now * 0.006 * config.espWaveSpeed);
        glLineWidth(2.0f);
        color(config.espMain, 0.9f);
        glBegin(GL_LINE_LOOP);
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0 * i / 48.0;
            glVertex2i((int) Math.round(cx + Math.cos(angle) * rx * pulse),
                    (int) Math.round(cy + Math.sin(angle) * ry * pulse));
        }
        glEnd();
        color(config.espSecond, 0.7f);
        glBegin(GL_LINE_LOOP);
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0 * i / 48.0;
            glVertex2i((int) Math.round(cx + Math.cos(angle) * rx * 0.65),
                    (int) Math.round(cy + Math.sin(angle) * ry * 0.65));
        }
        glEnd();
        color(config.espSecond, 0.5f);
        glBegin(GL_LINES);
        glVertex2i(cx - (int) Math.round(rx * pulse), cy);
        glVertex2i(cx - (int) Math.round(rx * pulse), box[1] + (box[3] - box[1]) / 3);
        glVertex2i(cx + (int) Math.round(rx * pulse), cy);
        glVertex2i(cx + (int) Math.round(rx * pulse), box[1] + (box[3] - box[1]) / 3);
        glEnd();
    }

    private void drawCaptureMark(int[] box, KillAura.Config config, long now) {
        double time = now * 0.001;
        double rotation = -((time * config.espRotationSpeed * 60.0) % 360.0);
        double size = Math.max(10.0, Math.min(box[2] - box[0], box[3] - box[1])
                * 0.65 * (config.espSize / 1.2));
        double cx = (box[0] + box[2]) / 2.0;
        double cy = (box[1] + box[3]) / 2.0;
        int[] xs = new int[4];
        int[] ys = new int[4];
        for (int i = 0; i < 4; i++) {
            double angle = Math.toRadians(rotation + i * 90.0);
            xs[i] = (int) Math.round(cx + Math.cos(angle) * size);
            ys[i] = (int) Math.round(cy + Math.sin(angle) * size);
        }
        glLineWidth(2.0f);
        for (int i = 0; i < 4; i++) {
            float wave = (float) ((Math.sin(i * Math.PI * 0.5 + time * config.espWaveSpeed) + 1.0) * 0.5);
            color(blend(config.espMain, config.espSecond, wave), 1.0f);
            glBegin(GL_LINES);
            glVertex2i(xs[i], ys[i]);
            glVertex2i(xs[(i + 1) % 4], ys[(i + 1) % 4]);
            glEnd();
        }
    }

    private void drawFirefly(int[] box, KillAura.Config config, long now) {
        double time = now * 0.001;
        double cx = (box[0] + box[2]) / 2.0;
        double cy = (box[1] + box[3]) / 2.0;
        double rx = Math.max(10.0, (box[2] - box[0]) * 0.65 * (config.espSize / 1.2));
        double ry = Math.max(6.0, (box[3] - box[1]) * 0.55 * (config.espSize / 1.2));
        glLineWidth(1.5f);
        for (int layer = 0; layer < 3; layer++) {
            float wave = (float) ((Math.sin(time * config.espWaveSpeed + layer) + 1.0) * 0.5);
            color(blend(config.espMain, config.espSecond, wave), 0.85f);
            glBegin(GL_LINE_STRIP);
            for (int i = 0; i <= 18; i++) {
                double angle = Math.PI * 2.0 * i / 18.0 + time * (0.8 + layer * 0.35);
                double wobble = 0.75 + 0.25 * Math.sin(time * config.espWaveSpeed * 2.0 + i + layer);
                glVertex2i((int) Math.round(cx + Math.cos(angle) * rx * wobble),
                        (int) Math.round(cy + Math.sin(angle) * ry * wobble));
            }
            glEnd();
        }
    }

    private void drawDeobf(Object player, int w, int h, KillAura.Config config,
                           FloatBuffer view, FloatBuffer projection)
            throws ReflectiveOperationException {
        long now = System.currentTimeMillis();
        for (DeobfEffect effect : deobfEffects.values()) {
            double[] bounds = bounds(player, effect.x, effect.y, effect.z,
                    effect.width / 2.0, effect.height, w, h, view, projection);
            if (bounds == null) {
                continue;
            }
            int[] box = Esp2D.clip(bounds[0], bounds[1], bounds[2], bounds[3], w, h);
            if (box == null) {
                continue;
            }
            float fade = effect.killedAt < 0 ? 1.0f
                    : clamp(1.0f - (now - effect.killedAt) / 1800.0f);
            if (fade <= 0.0f) {
                continue;
            }
            color(config.espSecond, 0.85f * fade);
            glLineWidth(2.0f);
            glBegin(GL_LINE_LOOP);
            glVertex2i(box[0], box[1]);
            glVertex2i(box[2], box[1]);
            glVertex2i(box[2], box[3]);
            glVertex2i(box[0], box[3]);
            glEnd();
            double time = now * 0.001;
            double rotation = (time * config.deobfSpins * 60.0) % 360.0;
            double size = Math.max(10.0, Math.min(box[2] - box[0], box[3] - box[1])
                    * 0.5 * (config.deobfSize / 0.75));
            double cx = (box[0] + box[2]) / 2.0;
            double cy = box[1] - Math.max(12.0, (config.deobfFlyHeight - 1.0) * 6.0)
                    + Math.sin(time * config.espWaveSpeed) * config.deobfWobble * 4.0;
            int[] xs = new int[4];
            int[] ys = new int[4];
            for (int i = 0; i < 4; i++) {
                double angle = Math.toRadians(rotation + i * 90.0);
                xs[i] = (int) Math.round(cx + Math.cos(angle) * size);
                ys[i] = (int) Math.round(cy + Math.sin(angle) * size);
            }
            color(config.espMain, 0.9f * fade);
            glBegin(GL_LINES);
            for (int i = 0; i < 4; i++) {
                glVertex2i(xs[i], ys[i]);
                glVertex2i(xs[(i + 1) % 4], ys[(i + 1) % 4]);
            }
            glVertex2i(xs[0], ys[0]);
            glVertex2i(xs[2], ys[2]);
            glVertex2i(xs[1], ys[1]);
            glVertex2i(xs[3], ys[3]);
            glEnd();
        }
    }

    private void markDeobf(long id, Object entity, long now) throws ReflectiveOperationException {
        DeobfEffect effect = deobfEffects.get(id);
        if (effect == null || effect.killedAt >= 0) {
            effect = new DeobfEffect(id, now);
            deobfEffects.put(id, effect);
            System.out.println("[Nocturne] killaura deobf mark id=" + id);
        }
        captureEffect(effect, entity);
    }

    private void captureEffect(DeobfEffect effect, Object entity)
            throws ReflectiveOperationException {
        effect.x = posX.getDouble(entity);
        effect.y = posY.getDouble(entity);
        effect.z = posZ.getDouble(entity);
        effect.width = width.getFloat(entity);
        effect.height = height.getFloat(entity);
    }

    private void pruneDeobf(long now) throws ReflectiveOperationException {
        Iterator<Map.Entry<Long, DeobfEffect>> iterator = deobfEffects.entrySet().iterator();
        while (iterator.hasNext()) {
            DeobfEffect effect = iterator.next().getValue();
            Object entity = entities.get(effect.id);
            if (entity != null) {
                captureEffect(effect, entity);
                float hp = (Float) health.invoke(entity);
                if (dead.getBoolean(entity) || hp <= 0.0f) {
                    if (effect.killedAt < 0) {
                        effect.killedAt = now;
                    }
                }
            } else if (effect.killedAt < 0) {
                effect.killedAt = now;
            }
            if ((effect.killedAt >= 0 && now - effect.killedAt > 1800L)
                    || now - effect.startedAt > 10000L) {
                iterator.remove();
                System.out.println("[Nocturne] killaura deobf clear id=" + effect.id);
            }
        }
    }

    private static void color(int argb, float alphaFactor) {
        int alpha = (int) Math.round(((argb >>> 24) & 255) * clamp(alphaFactor));
        glColor4ub((byte) ((argb >> 16) & 255), (byte) ((argb >> 8) & 255),
                (byte) (argb & 255), (byte) alpha);
    }

    private static int blend(int first, int second, float amount) {
        float t = clamp(amount);
        int red = Math.round(((first >> 16) & 255) * (1.0f - t) + ((second >> 16) & 255) * t);
        int green = Math.round(((first >> 8) & 255) * (1.0f - t) + ((second >> 8) & 255) * t);
        int blue = Math.round((first & 255) * (1.0f - t) + (second & 255) * t);
        return (first & 0xFF000000) | (red << 16) | (green << 8) | blue;
    }

    private static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    private static final class DeobfEffect {
        private final long id;
        private final long startedAt;
        private long killedAt = -1L;
        private double x;
        private double y;
        private double z;
        private double width;
        private double height;

        private DeobfEffect(long id, long startedAt) {
            this.id = id;
            this.startedAt = startedAt;
        }
    }

    private KillAura.Category category(Object entity) {
        if (playerClass.isInstance(entity)) {
            return KillAura.Category.PLAYER;
        }
        if (villager.isInstance(entity)) {
            return KillAura.Category.VILLAGER;
        }
        if (waterMob.isInstance(entity)) {
            return KillAura.Category.WATER;
        }
        if (animal.isInstance(entity)) {
            return KillAura.Category.ANIMAL;
        }
        if (ambient.isInstance(entity)) {
            return KillAura.Category.AMBIENT;
        }
        if (monster.isInstance(entity)) {
            return KillAura.Category.MONSTER;
        }
        return KillAura.Category.OTHER;
    }
}
