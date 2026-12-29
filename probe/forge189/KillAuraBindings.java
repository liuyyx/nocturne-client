package nocturne;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nocturne.combat.KillAura;
import org.lwjgl.opengl.Display;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_LINE_LOOP;
import static org.lwjgl.opengl.GL11.GL_LINES;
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

/**
 * Forge 1.8.9 reflection adapter for the shared KillAuraPresenter.
 * All Minecraft reflection and GL work stays here; the presenter only sees
 * KillAuraCapabilities interfaces and pure combat model data.
 */
final class KillAuraBindings implements KillAuraCapabilities.Context,
        KillAuraCapabilities.SettingsView, KillAuraCapabilities.PlayerView,
        KillAuraCapabilities.Entities, KillAuraCapabilities.Attack,
        KillAuraCapabilities.Render, KillAuraCapabilities.Camera,
        KillAuraCapabilities.RuntimeReporter, KillAuraCapabilities.Log,
        KillAuraCapabilities.WorldView, KillAuraCapabilities.ScreenView,
        KillAuraCapabilities.WindowView {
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
    private final Field prevPosX;
    private final Field prevPosY;
    private final Field prevPosZ;
    private final Field posWidth;
    private final Field posHeight;
    private final Field deadField;
    private final Field hurtTimeField;
    private final Field ridingField;
    private final Field yawField;
    private final Field pitchField;
    private final Method healthMethod;
    private final Method invisibleMethod;
    private final Method canSeeMethod;
    private final Method eyeHeightMethod;
    private final Method usingItemMethod;
    private final Method spectatorMethod;
    private final Method swingMethod;
    private final Method attackMethod;
    private final Method entityIdMethod;
    private final Class<?> living;
    private final Class<?> armorStand;
    private final Class<?> playerClass;
    private final Class<?> villager;
    private final Class<?> waterMob;
    private final Class<?> animal;
    private final Class<?> ambient;
    private final Class<?> monster;
    private final Map<Long, Object> handles = new HashMap<Long, Object>();

    private int frameWidth;
    private int frameHeight;
    private float framePartial;
    private float frameFov;
    private double frameEyeX;
    private double frameEyeY;
    private double frameEyeZ;
    private float frameYaw;
    private float framePitch;

    KillAuraBindings(Object game, Field worldField, Field playerField, Field screenField,
            Settings settings, Method local) throws ReflectiveOperationException {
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
        prevPosX = entity.getField("field_70142_S");
        prevPosY = entity.getField("field_70137_T");
        prevPosZ = entity.getField("field_70136_U");
        posWidth = entity.getField("field_70130_N");
        posHeight = entity.getField("field_70131_O");
        deadField = entity.getField("field_70128_L");
        hurtTimeField = living.getField("field_70737_aN");
        ridingField = entity.getField("field_70154_o");
        yawField = entity.getField("field_70177_z");
        pitchField = entity.getField("field_70125_A");
        healthMethod = living.getMethod("func_110143_aJ");
        invisibleMethod = entity.getMethod("func_82150_aj");
        eyeHeightMethod = entity.getMethod("func_70047_e");
        canSeeMethod = playerClass.getMethod("func_70685_l", entity);
        usingItemMethod = playerClass.getMethod("func_71039_bw");
        Method spectator = null;
        try {
            spectator = playerClass.getMethod("func_175149_v");
        } catch (NoSuchMethodException ignored) {
            // 旧版无旁观者入口时按非旁观者处理。
            // Older mappings without a spectator entry are treated as non-spectator.
        }
        spectatorMethod = spectator;
        swingMethod = living.getMethod("func_71038_i");
        Class<?> controller =
                Class.forName("net.minecraft.client.multiplayer.PlayerControllerMP");
        attackMethod = controller.getMethod("func_78764_a", playerClass, entity);
        entityIdMethod = entity.getMethod("func_145782_y");
    }

    /** Product gating: env/fixture modes stay on the legacy overlay path. */
    static boolean productMode(boolean hasSettings, Map<String, String> env) {
        return hasSettings && !legacyEnvMode(env);
    }

    static boolean legacyEnvMode(Map<String, String> env) {
        if (env == null) {
            return false;
        }
        if (nonEmpty(env.get("NOCTURNE_KILLAURA")) || nonEmpty(env.get("NOCTURNE_FIXTURE"))) {
            return true;
        }
        for (String key : env.keySet()) {
            if (key != null && key.startsWith("NOCTURNE_KA_") && nonEmpty(env.get(key))) {
                return true;
            }
        }
        return false;
    }

    private static boolean nonEmpty(String value) {
        return value != null && !value.isEmpty();
    }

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
        return settings.flag(id, fallback);
    }

    @Override
    public int number(String id, int fallback) {
        return settings.number(id, fallback);
    }

    @Override
    public boolean present() {
        return get(playerField, game) != null;
    }

    @Override
    public double[] eye() {
        Object player = get(playerField, game);
        if (player == null) {
            return new double[] {0.0, 0.0, 0.0};
        }
        return new double[] {number(posX, player), number(posY, player)
                + number(eyeHeightMethod, player), number(posZ, player)};
    }

    @Override
    public float playerYaw() {
        Object player = get(playerField, game);
        return player == null ? 0.0f : (float) number(yawField, player);
    }

    @Override
    public float playerPitch() {
        Object player = get(playerField, game);
        return player == null ? 0.0f : (float) number(pitchField, player);
    }

    @Override
    public void setRotation(float yaw, float pitch) {
        Object player = get(playerField, game);
        if (player != null) {
            put(yawField, player, yaw);
            put(pitchField, player, pitch);
        }
    }

    @Override
    public boolean usingItem() {
        Object player = get(playerField, game);
        return player != null && Boolean.TRUE.equals(call(usingItemMethod, player));
    }

    @Override
    public boolean spectator() {
        Object player = get(playerField, game);
        return player != null && spectatorMethod != null
                && Boolean.TRUE.equals(call(spectatorMethod, player));
    }

    @Override
    public boolean inVehicle() {
        Object player = get(playerField, game);
        return player != null && get(ridingField, player) != null;
    }

    @Override
    public boolean dead() {
        Object player = get(playerField, game);
        return player == null || number(healthMethod, player) <= 0.0f;
    }

    @Override
    public float health() {
        Object player = get(playerField, game);
        return player == null ? 0.0f : (float) number(healthMethod, player);
    }

    @Override
    public int hitSelectTicks() {
        Object player = get(playerField, game);
        return player == null ? 0 : (int) number(hurtTimeField, player);
    }

    @Override
    public void swingMainHand() {
        Object player = get(playerField, game);
        if (player != null) {
            call(swingMethod, player);
        }
    }

    @Override
    public List<KillAuraCapabilities.EntityView> entities(float partial) {
        handles.clear();
        List<KillAuraCapabilities.EntityView> result =
                new ArrayList<KillAuraCapabilities.EntityView>();
        Object level = get(worldField, game);
        Object player = get(playerField, game);
        if (level == null || player == null) {
            return result;
        }
        try {
            for (Object entity : (List<?>) entitiesField.get(level)) {
                if (!living.isInstance(entity) || armorStand.isInstance(entity)
                        || entity == player) {
                    continue;
                }
                long id = ((Number) entityIdMethod.invoke(entity)).longValue();
                float hp = ((Number) healthMethod.invoke(entity)).floatValue();
                boolean alive = !deadField.getBoolean(entity) && hp > 0.0f;
                result.add(new KillAuraCapabilities.EntityView(id, category(entity), true,
                        false, false, playerClass.isInstance(entity),
                        interpolate(prevPosX, posX, entity, partial),
                        interpolate(prevPosY, posY, entity, partial),
                        interpolate(prevPosZ, posZ, entity, partial),
                        ((Number) posWidth.get(entity)).doubleValue(),
                        ((Number) posHeight.get(entity)).doubleValue(), hp,
                        Boolean.TRUE.equals(invisibleMethod.invoke(entity)), alive,
                        hurtTimeField.getInt(entity)));
                handles.put(id, entity);
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("killaura scan failed", error);
        }
        return result;
    }

    @Override
    public void clear() {
        handles.clear();
    }

    @Override
    public boolean visible(long entityId) {
        Object entity = handles.get(entityId);
        Object player = get(playerField, game);
        if (entity == null || player == null) {
            return false;
        }
        return Boolean.TRUE.equals(call2(canSeeMethod, player, entity));
    }

    @Override
    public double[] position(long entityId, float partial) {
        Object entity = handles.get(entityId);
        if (entity == null) {
            return null;
        }
        return new double[] {
            interpolate(prevPosX, posX, entity, partial),
            interpolate(prevPosY, posY, entity, partial),
            interpolate(prevPosZ, posZ, entity, partial)
        };
    }

    @Override
    public boolean available() {
        return get(controllerField, game) != null;
    }

    @Override
    public float health(long entityId) {
        Object entity = handles.get(entityId);
        return entity == null ? 0.0f : (float) number(healthMethod, entity);
    }

    @Override
    public void attack(long entityId) {
        Object entity = handles.get(entityId);
        Object player = get(playerField, game);
        Object controller = get(controllerField, game);
        if (entity == null || player == null || controller == null) {
            return;
        }
        call2(attackMethod, controller, player, entity);
    }

    @Override
    public boolean hitSelectReady(long entityId) {
        Object entity = handles.get(entityId);
        if (!playerClass.isInstance(entity)) {
            return true;
        }
        Object player = get(playerField, game);
        if (player == null) {
            return false;
        }
        return number(hurtTimeField, entity) <= 1 || number(hurtTimeField, player) >= 6;
    }

    @Override
    public void outline(int x, int y, int w, int h, int color) {
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) 76);
        glLineWidth(2.0f);
        glBegin(GL_LINE_LOOP);
        glVertex2i(x, y);
        glVertex2i(x + w, y);
        glVertex2i(x + w, y + h);
        glVertex2i(x, y + h);
        glEnd();
    }

    @Override
    public int fontHeight() {
        return 8;
    }

    @Override
    public void esp(int x, int y, int w, int h, KillAura.Config config, long now) {
        if (config == null) {
            return;
        }
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        switch (config.espMode) {
            case CAPTURE_MARK:
                drawCaptureMark(x, y, x + w, y + h, config, now);
                break;
            case FIREFLY:
                drawFirefly(x, y, x + w, y + h, config, now);
                break;
            case CIRCLE:
                drawCircle(x, y, x + w, y + h, config, now);
                break;
            case DEOBF:
            default:
                // 产品共享路径覆盖 CIRCLE/CAPTURE_MARK/FIREFLY；DEOBF 保留在 legacy env 路径。
                // Shared product path covers CIRCLE/CAPTURE_MARK/FIREFLY; DEOBF stays on legacy env path.
                outline(x, y, w, h, config.espSecond);
                break;
        }
    }

    private static void drawCircle(int x1, int y1, int x2, int y2,
            KillAura.Config config, long now) {
        int cx = (x1 + x2) / 2;
        int cy = y2 - Math.max(4, (y2 - y1) / 6);
        double rx = Math.max(8.0, (x2 - x1) * 0.5 * (config.circleRadius / 0.75));
        double ry = Math.max(4.0, (y2 - y1) * 0.16);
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
        glVertex2i(cx - (int) Math.round(rx * pulse), y1 + (y2 - y1) / 3);
        glVertex2i(cx + (int) Math.round(rx * pulse), cy);
        glVertex2i(cx + (int) Math.round(rx * pulse), y1 + (y2 - y1) / 3);
        glEnd();
    }

    private static void drawCaptureMark(int x1, int y1, int x2, int y2,
            KillAura.Config config, long now) {
        double time = now * 0.001;
        double rotation = -((time * config.espRotationSpeed * 60.0) % 360.0);
        double size = Math.max(10.0, Math.min(x2 - x1, y2 - y1)
                * 0.65 * (config.espSize / 1.2));
        double cx = (x1 + x2) / 2.0;
        double cy = (y1 + y2) / 2.0;
        int[] xs = new int[4];
        int[] ys = new int[4];
        for (int i = 0; i < 4; i++) {
            double angle = Math.toRadians(rotation + i * 90.0);
            xs[i] = (int) Math.round(cx + Math.cos(angle) * size);
            ys[i] = (int) Math.round(cy + Math.sin(angle) * size);
        }
        glLineWidth(2.0f);
        for (int i = 0; i < 4; i++) {
            float wave = (float) ((Math.sin(i * Math.PI * 0.5
                    + time * config.espWaveSpeed) + 1.0) * 0.5);
            color(blend(config.espMain, config.espSecond, wave), 1.0f);
            glBegin(GL_LINES);
            glVertex2i(xs[i], ys[i]);
            glVertex2i(xs[(i + 1) % 4], ys[(i + 1) % 4]);
            glEnd();
        }
    }

    private static void drawFirefly(int x1, int y1, int x2, int y2,
            KillAura.Config config, long now) {
        double time = now * 0.001;
        double cx = (x1 + x2) / 2.0;
        double cy = (y1 + y2) / 2.0;
        double rx = Math.max(10.0, (x2 - x1) * 0.65 * (config.espSize / 1.2));
        double ry = Math.max(6.0, (y2 - y1) * 0.55 * (config.espSize / 1.2));
        glLineWidth(1.5f);
        for (int layer = 0; layer < 3; layer++) {
            float wave = (float) ((Math.sin(time * config.espWaveSpeed + layer) + 1.0)
                    * 0.5);
            color(blend(config.espMain, config.espSecond, wave), 0.85f);
            glBegin(GL_LINE_STRIP);
            for (int i = 0; i <= 18; i++) {
                double angle = Math.PI * 2.0 * i / 18.0
                        + time * (0.8 + layer * 0.35);
                double wobble = 0.75 + 0.25 * Math.sin(
                        time * config.espWaveSpeed * 2.0 + i + layer);
                glVertex2i((int) Math.round(cx + Math.cos(angle) * rx * wobble),
                        (int) Math.round(cy + Math.sin(angle) * ry * wobble));
            }
            glEnd();
        }
    }

    private static void color(int argb, float alphaFactor) {
        int alpha = (int) Math.round(((argb >>> 24) & 255) * clamp(alphaFactor));
        glColor4ub((byte) ((argb >> 16) & 255), (byte) ((argb >> 8) & 255),
                (byte) (argb & 255), (byte) alpha);
    }

    static int blend(int first, int second, float amount) {
        float t = clamp(amount);
        int red = Math.round(((first >> 16) & 255) * (1.0f - t)
                + ((second >> 16) & 255) * t);
        int green = Math.round(((first >> 8) & 255) * (1.0f - t)
                + ((second >> 8) & 255) * t);
        int blue = Math.round((first & 255) * (1.0f - t) + (second & 255) * t);
        return (first & 0xFF000000) | (red << 16) | (green << 8) | blue;
    }

    static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    @Override
    public int width() {
        return frameWidth;
    }

    @Override
    public int height() {
        return frameHeight;
    }

    @Override
    public float partial() {
        return framePartial;
    }

    @Override
    public float fov() {
        return frameFov;
    }

    @Override
    public double eyeX() {
        return frameEyeX;
    }

    @Override
    public double eyeY() {
        return frameEyeY;
    }

    @Override
    public double eyeZ() {
        return frameEyeZ;
    }

    @Override
    public float yaw() {
        return frameYaw;
    }

    @Override
    public float pitch() {
        return framePitch;
    }

    void setFrameCamera(int width, int height, float partial, float fov,
            double eyeX, double eyeY, double eyeZ, float yaw, float pitch) {
        frameWidth = width;
        frameHeight = height;
        framePartial = partial;
        frameFov = fov;
        frameEyeX = eyeX;
        frameEyeY = eyeY;
        frameEyeZ = eyeZ;
        frameYaw = yaw;
        framePitch = pitch;
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }

    @Override
    public Object worldObject() {
        return get(worldField, game);
    }

    @Override
    public boolean singleplayer() {
        return Boolean.TRUE.equals(call(local, game));
    }

    @Override
    public boolean screenOpen() {
        return get(screenField, game) != null;
    }

    @Override
    public boolean focused() {
        return Display.isActive();
    }

    private KillAura.Category category(Object entity) {
        return categoryOf(playerClass.isInstance(entity), villager.isInstance(entity),
                waterMob.isInstance(entity), animal.isInstance(entity),
                ambient.isInstance(entity), monster.isInstance(entity));
    }

    /** Mirrors legacy Forge classification order including WATER and AMBIENT. */
    static KillAura.Category categoryOf(boolean player, boolean villager, boolean water,
            boolean animal, boolean ambient, boolean monster) {
        if (player) {
            return KillAura.Category.PLAYER;
        }
        if (villager) {
            return KillAura.Category.VILLAGER;
        }
        if (water) {
            return KillAura.Category.WATER;
        }
        if (animal) {
            return KillAura.Category.ANIMAL;
        }
        if (ambient) {
            return KillAura.Category.AMBIENT;
        }
        if (monster) {
            return KillAura.Category.MONSTER;
        }
        return KillAura.Category.OTHER;
    }

    private double interpolate(Field previous, Field current, Object target, float partial) {
        try {
            double start = previous.getDouble(target);
            return start + (current.getDouble(target) - start) * partial;
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("killaura position failed", error);
        }
    }

    private static Object get(Field field, Object target) {
        if (target == null) {
            return null;
        }
        try {
            return field.get(target);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("killaura field " + field.getName() + " failed",
                    error);
        }
    }

    private static double number(Field field, Object target) {
        return ((Number) get(field, target)).doubleValue();
    }

    private static double number(Method method, Object target) {
        return ((Number) call(method, target)).doubleValue();
    }

    private static void put(Field field, Object target, float value) {
        try {
            field.setFloat(target, value);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("killaura field write failed", error);
        }
    }

    private static Object call(Method method, Object target) {
        try {
            return method.invoke(target);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("killaura call " + method.getName() + " failed",
                    error);
        }
    }

    private static Object call2(Method method, Object target, Object first) {
        try {
            return method.invoke(target, first);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("killaura call " + method.getName() + " failed",
                    error);
        }
    }

    private static Object call2(Method method, Object target, Object first, Object second) {
        try {
            return method.invoke(target, first, second);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("killaura call " + method.getName() + " failed",
                    error);
        }
    }
}
