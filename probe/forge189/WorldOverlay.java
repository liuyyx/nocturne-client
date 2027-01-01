package nocturne;

import nocturne.world.CameraClip;
import nocturne.world.Esp2D;
import nocturne.world.NameTagStyle;
import nocturne.world.OreCatalog;
import nocturne.world.Trajectory;
import nocturne.world.VisibleOres;

import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;

import static org.lwjgl.opengl.GL11.GL_ALL_ATTRIB_BITS;
import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_LIGHTING;
import static org.lwjgl.opengl.GL11.GL_LINE_LOOP;
import static org.lwjgl.opengl.GL11.GL_LINE_STRIP;
import static org.lwjgl.opengl.GL11.GL_MODELVIEW;
import static org.lwjgl.opengl.GL11.GL_MODELVIEW_MATRIX;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_PROJECTION;
import static org.lwjgl.opengl.GL11.GL_PROJECTION_MATRIX;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D;
import static org.lwjgl.opengl.GL11.GL_VIEWPORT;
import static org.lwjgl.opengl.GL11.glBegin;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glColor4ub;
import static org.lwjgl.opengl.GL11.glDepthMask;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glEnd;
import static org.lwjgl.opengl.GL11.glGetFloat;
import static org.lwjgl.opengl.GL11.glGetInteger;
import static org.lwjgl.opengl.GL11.glLineWidth;
import static org.lwjgl.opengl.GL11.glLoadIdentity;
import static org.lwjgl.opengl.GL11.glMatrixMode;
import static org.lwjgl.opengl.GL11.glOrtho;
import static org.lwjgl.opengl.GL11.glPopAttrib;
import static org.lwjgl.opengl.GL11.glPopMatrix;
import static org.lwjgl.opengl.GL11.glPushAttrib;
import static org.lwjgl.opengl.GL11.glPushMatrix;
import static org.lwjgl.opengl.GL11.glScaled;
import static org.lwjgl.opengl.GL11.glTranslated;
import static org.lwjgl.opengl.GL11.glVertex2i;

// Forge 1.8.9 P10 世界叠加适配层；纯模型在 nocturne.world 中。
// Forge 1.8.9 P10 world-overlay adapter; pure models live in nocturne.world.
final class WorldOverlay {
    private static final int ESP_ALPHA = 220;
    private static final int ORE_COLOR = 0xFFC857;
    private static final int TRAJ_COLOR = 0x60D8FF;

    private final Object game;
    private final Object font;
    private final Method draw;
    private final Method textWidth;
    private final Method bindTexture;
    private final Method resetColor;
    private final Field worldField;
    private final Field playerField;
    private final Method local;
    private final Field screenOpen;
    private final Settings settings;
    private final WorldBindings worldBindings;
    private final WorldPresenter worldPresenter;

    private final Class<?> stand;
    private final Class<?> living;
    private final Method cameraView;
    private final Field entities;
    private final Field width;
    private final Field height;
    private final Field[] previous = new Field[3];
    private final Field[] current = new Field[3];
    private final Field yaw;
    private final Field previousYaw;
    private final Field pitch;
    private final Field previousPitch;
    private final Method eyeHeight;
    private final Field[] motion = new Field[3];
    private final Method name;
    private final Method entityName;
    private final Object entityRenderer;
    private final Method fovMethod;
    private Object gameSettings;
    private Field thirdPersonViewField;
    private Field thirdPersonDistanceField;
    private Field thirdPersonDistanceTempField;

    private final Class<?> blockPosClass;
    private final java.lang.reflect.Constructor<?> blockPosCtor;
    private final Method getBlockState;
    private final Method getBlock;
    private final Method blockId;
    private final Method opaqueCube;
    private final Class<?> vec3Class;
    private final java.lang.reflect.Constructor<?> vecCtor;
    private final Method rayTrace;
    private final Method hitPos;
    private final Field hitVec;
    private final Field vecX;
    private final Field vecY;
    private final Field vecZ;
    private Method blockPosGetX;
    private Method blockPosGetY;
    private Method blockPosGetZ;
    private boolean rayAvailable;

    private final boolean namesFeature;
    private final boolean espFeature;
    private final boolean trajFeature;
    private final boolean oreFeature;
    private boolean namesOn;
    private boolean espOn;
    private boolean trajOn;
    private boolean oreOn;
    private final String[] runtimeTokens = new String[4];
    private final int tagColor;
    private final NameTagPresenter nameTagPresenter;
    private boolean externalNames;
    private final ForgeNameTagEntity nameTagEntity = new ForgeNameTagEntity();
    private Object nameTagWorld;
    private long nameTagGeneration;
    private boolean nameTagInWorld;
    private Object nameTagPlayer;
    private Object nameTagCameraEntity;
    private int nameTagWidth;
    private int nameTagHeight;
    private float nameTagFov;
    private double nameTagCx;
    private double nameTagCy;
    private double nameTagCz;
    private float nameTagYaw;
    private float nameTagPitch;
    private Object sharedWorld;
    private Object sharedLastWorld;
    private Object sharedPlayer;
    private Object sharedCameraEntity;
    private double sharedCameraX;
    private double sharedCameraY;
    private double sharedCameraZ;
    private float sharedViewYaw;
    private float sharedViewPitch;
    private float sharedFov;
    private double sharedScanX;
    private double sharedScanY;
    private double sharedScanZ;
    private long sharedWorldGeneration;
    private final VisibleOres visibleOres = new VisibleOres();
    private Set<OreCatalog.Ore> oreFilter = EnumSet.allOf(OreCatalog.Ore.class);
    private String lastOreLog = "";

    private final Map<String, Boolean> keys = new HashMap<>();
    private Object lastLevel;
    private long ticks;
    private long oreTicks;
    private boolean unavailableLogged;
    private boolean worldLogged;

    private final Trajectory.Preview preview = new Trajectory.Preview();
    private final boolean previewConfigured;
    private Trajectory.Kind previewKind;
    private final double[] previewPos;
    private final double[] previewMotion;
    private boolean previewNeedsAim;
    private long previewReadyTick;

    // 产品模式手持投掷物反射与轨迹日志去重。
    // Product-mode held throwable reflection and trajectory log dedupe.
    private Field playerInventory;
    private Field inventoryCurrent;
    private Field inventoryMain;
    private Method itemOfStack;
    private Class<?> bowItem;
    private Class<?> snowballItem;
    private Class<?> eggItem;
    private Class<?> enderPearlItem;
    private boolean productTrajAvailable;
    private Trajectory.Kind productLoggedKind;
    private boolean productClearedLogged;
    private Trajectory.Kind productAimKind;
    private double productAimX;
    private double productAimY;
    private double productAimZ;
    private float productAimYaw;
    private float productAimPitch;
    private Object collisionWorld;
    private Trajectory.Collision cachedCollision;

    private final Map<Object, Tracked> tracked = new IdentityHashMap<>();
    private int trackedSeq;
    private final Map<Object, Tracked> serverTracked = new IdentityHashMap<>();
    private int serverSeq;
    private long serverTicks;
    private final Map<Object, Trajectory.Kind> sharedProjectiles = new IdentityHashMap<>();
    private final Set<Object> sharedProjectileSeen = java.util.Collections.newSetFromMap(
            new IdentityHashMap<Object, Boolean>());
    private final Set<Trajectory.Kind> sharedProjectileEnded =
            EnumSet.noneOf(Trajectory.Kind.class);
    private boolean sharedProjectileBaseline;
    private Trajectory.Kind sharedLastHeldKind;
    private boolean arrowGroundFieldTried;
    private Field arrowGroundField;
    private boolean serverReflectionTried;
    private Object fmlHandler;
    private Method serverInstance;
    private Method serverWorldFor;
    private final double[] reference = new double[6];
    private final double[] matrixReference = new double[6];
    private final ClipRay clipRay = new ClipRay();

    // 产品解析投影同帧对齐诊断（NOCTURNE_WORLD_ALIGN=1）。
    // Product parsed-projection same-frame alignment diagnostics (NOCTURNE_WORLD_ALIGN=1).
    // 近裁剪面 0.05 + 安全余量 0.15，避免角点贴近近平面时误差爆炸。
    // Near plane 0.05 plus 0.15 safety margin, avoiding near-plane amplification.
    private static final double ALIGN_MIN_FORWARD = 0.2;

    private boolean align;
    private FileWriter alignWriter;
    private FloatBuffer alignView;
    private FloatBuffer alignProjection;
    private long alignFrame;
    private double alignEx;
    private double alignBaseY;
    private double alignEz;
    // 1.8.9 orientCamera 第一人称额外 translate(0,0,-0.1)；诊断矩阵输入补偿该偏移以对齐产品眼位相机。
    // 1.8.9 orientCamera adds translate(0,0,-0.1) in first person; compensate so the
    // diagnostic matrix input matches the product eye-position camera.
    private double alignOffsetX;
    private double alignOffsetY;
    private double alignOffsetZ;

    private static final class Tracked {
        int id;
        String kind;
        double x;
        double y;
        double z;
        long startTick;
        long lastTick;

        Tracked(int id, String kind, double x, double y, double z, long startTick) {
            this.id = id;
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
            this.startTick = startTick;
            this.lastTick = startTick;
        }
    }

    private final class ClipRay implements CameraClip.Ray {
        Object world;
        double ex;
        double ey;
        double ez;

        @Override
        public double hitDistance(double x0, double y0, double z0,
                                  double x1, double y1, double z1) {
            RayHit hit = ray(world, x0, y0, z0, x1, y1, z1);
            if (hit == null) {
                return Double.NaN;
            }
            double dx = hit.x - ex;
            double dy = hit.y - ey;
            double dz = hit.z - ez;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    private static final class RayHit {
        final double x;
        final double y;
        final double z;
        final Object pos;

        RayHit(double x, double y, double z, Object pos) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.pos = pos;
        }
    }

    WorldOverlay(Object game, Object font, Method draw, Method textWidth,
                 Method bindTexture, Method resetColor, Field worldField, Field playerField,
                 Method local, Field screenOpen, Settings settings) {
        this.game = game;
        this.font = font;
        this.draw = draw;
        this.textWidth = textWidth;
        this.bindTexture = bindTexture;
        this.resetColor = resetColor;
        this.worldField = worldField;
        this.playerField = playerField;
        this.local = local;
        this.screenOpen = screenOpen;
        this.settings = settings;

        align = "1".equals(System.getenv("NOCTURNE_WORLD_ALIGN"));
        if (align) {
            String alignDir = System.getenv("NOCTURNE_STATE");
            if (alignDir == null || alignDir.trim().isEmpty()) {
                align = false;
                System.err.println("[Nocturne] world-align disabled: NOCTURNE_STATE missing");
            } else {
                try {
                    alignView = org.lwjgl.BufferUtils.createFloatBuffer(16);
                    alignProjection = org.lwjgl.BufferUtils.createFloatBuffer(16);
                    alignWriter = new FileWriter(new File(alignDir, "world-align.jsonl"), true);
                } catch (IOException error) {
                    align = false;
                    System.err.println("[Nocturne] world-align disabled: " + error);
                }
            }
        }

        // 产品模式下禁用模块配置 env，保持默认值；仅回归 harness 读取。
        // In product mode ignore module-config envs and keep defaults; only the regression harness reads them.
        String featureEnv = settings == null ? System.getenv("NOCTURNE_WORLD_FEATURES") : null;
        Set<String> features = new HashSet<>();
        if (featureEnv == null || featureEnv.trim().isEmpty()) {
            features.add("names");
            features.add("esp");
            features.add("traj");
            features.add("ore");
        } else {
            for (String item : featureEnv.split(",")) {
                features.add(item.trim().toLowerCase());
            }
        }
        namesFeature = features.contains("names");
        espFeature = features.contains("esp");
        trajFeature = features.contains("traj");
        oreFeature = features.contains("ore");
        namesOn = settings == null ? namesFeature : settings.flag("names", false);
        espOn = settings == null ? espFeature : settings.flag("worldEsp", false);
        trajOn = settings == null ? trajFeature : settings.flag("worldTraj", false);
        oreOn = settings == null ? oreFeature : settings.flag("worldOre", false);

        tagColor = settings == null
                ? NameTagStyle.parseColor(System.getenv("NOCTURNE_TAG_COLOR"))
                : NameTagStyle.DEFAULT_COLOR;

        previewKind = settings == null ? parseKind(System.getenv("NOCTURNE_TRAJ_KIND")) : null;
        previewPos = settings == null ? parseTriple(System.getenv("NOCTURNE_TRAJ_POS")) : null;
        previewMotion = settings == null ? parseTriple(System.getenv("NOCTURNE_TRAJ_MOTION")) : null;
        previewConfigured = previewKind != null && previewPos != null && previewMotion != null;
        previewNeedsAim = true;

        String filterEnv = settings == null ? System.getenv("NOCTURNE_ORE_FILTER") : null;
        if (filterEnv != null && !filterEnv.trim().isEmpty()) {
            oreFilter = EnumSet.noneOf(OreCatalog.Ore.class);
            for (String item : filterEnv.split(",")) {
                for (OreCatalog.Ore ore : OreCatalog.Ore.values()) {
                    if (ore.id.equalsIgnoreCase(item.trim())) {
                        oreFilter.add(ore);
                    }
                }
            }
        }

        try {
            Class<?> entity = Class.forName("net.minecraft.entity.Entity");
            stand = Class.forName("net.minecraft.entity.item.EntityArmorStand");
            living = Class.forName("net.minecraft.entity.EntityLivingBase");
            Class<?> mc = Class.forName("net.minecraft.client.Minecraft");
            cameraView = mc.getMethod("func_175606_aa");
            entities = worldField.getType().getField("field_72996_f");
            name = entity.getMethod("func_95999_t");
            Method foundEntityName = firstMethod(entity, "func_70005_c_");
            if (foundEntityName == null) {
                foundEntityName = firstMethod(entity, "getName");
            }
            entityName = foundEntityName;
            width = entity.getField("field_70130_N");
            height = entity.getField("field_70131_O");
            String[] last = {"field_70142_S", "field_70137_T", "field_70136_U"};
            String[] now = {"field_70165_t", "field_70163_u", "field_70161_v"};
            for (int i = 0; i < 3; i++) {
                previous[i] = entity.getField(last[i]);
                current[i] = entity.getField(now[i]);
            }
            yaw = entity.getField("field_70177_z");
            previousYaw = entity.getField("field_70126_B");
            pitch = entity.getField("field_70125_A");
            previousPitch = entity.getField("field_70127_C");
            eyeHeight = entity.getMethod("func_70047_e");
            String[] motionNames = {"field_70159_w", "field_70181_x", "field_70179_y"};
            for (int i = 0; i < 3; i++) {
                try {
                    motion[i] = entity.getField(motionNames[i]);
                } catch (NoSuchFieldException ignored) {
                    motion[i] = null;
                }
            }
            entityRenderer = mc.getField("field_71460_t").get(game);
            Method foundFov = null;
            for (Method method : entityRenderer.getClass().getDeclaredMethods()) {
                if (method.getName().equals("func_78481_a")) {
                    method.setAccessible(true);
                    foundFov = method;
                }
            }
            fovMethod = foundFov;
            try {
                gameSettings = game.getClass().getField("field_71474_y").get(game);
                thirdPersonViewField = gameSettings.getClass().getField("field_74320_O");
            } catch (ReflectiveOperationException ignored) {
                // 缺失时按第一人称处理；映射差异下保持安全。
                // Missing field falls back to first-person; stay safe across mappings.
                gameSettings = null;
                thirdPersonViewField = null;
            }
            thirdPersonDistanceField = optionalField(entityRenderer.getClass(),
                    "field_78490_B", "thirdPersonDistance");
            thirdPersonDistanceTempField = optionalField(entityRenderer.getClass(),
                    "field_78491_C", "thirdPersonDistanceTemp");

            blockPosClass = Class.forName("net.minecraft.util.BlockPos");
            blockPosCtor = blockPosClass.getConstructor(int.class, int.class, int.class);
            blockPosGetX = firstMethodAny(blockPosClass, "getX", "func_177958_n");
            blockPosGetY = firstMethodAny(blockPosClass, "getY", "func_177956_o");
            blockPosGetZ = firstMethodAny(blockPosClass, "getZ", "func_177952_p");
            getBlockState = firstMethod(worldField.getType(), "func_180495_p", blockPosClass);
            Class<?> stateClass = Class.forName("net.minecraft.block.state.IBlockState");
            getBlock = findMethod(stateClass, "net.minecraft.block.Block", 0);
            Class<?> blockClass = Class.forName("net.minecraft.block.Block");
            blockId = findMethod(blockClass, "int", 1, blockClass);
            blockId.setAccessible(true);
            Method foundOpaque = firstMethod(blockClass, "func_149662_c");
            if (foundOpaque == null) {
                foundOpaque = firstMethod(blockClass, "isOpaqueCube");
            }
            opaqueCube = foundOpaque;
            vec3Class = Class.forName("net.minecraft.util.Vec3");
            java.lang.reflect.Constructor<?> foundVecCtor = null;
            for (java.lang.reflect.Constructor<?> ctor : vec3Class.getDeclaredConstructors()) {
                Class<?>[] params = ctor.getParameterTypes();
                if (params.length == 3 && params[0] == double.class
                        && params[1] == double.class && params[2] == double.class) {
                    ctor.setAccessible(true);
                    foundVecCtor = ctor;
                    break;
                }
            }
            vecCtor = foundVecCtor;
            rayTrace = firstMethod(worldField.getType(), "func_72933_a", vec3Class, vec3Class);
            Class<?> hitClass = Class.forName("net.minecraft.util.MovingObjectPosition");
            hitPos = findMethod(hitClass, "net.minecraft.util.BlockPos", 0);
            Field foundVec = null;
            for (Field field : hitClass.getDeclaredFields()) {
                if (field.getType() == vec3Class) {
                    field.setAccessible(true);
                    foundVec = field;
                    break;
                }
            }
            hitVec = foundVec;
            List<Field> doubles = new ArrayList<>();
            for (Field field : vec3Class.getDeclaredFields()) {
                if (field.getType() == double.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    doubles.add(field);
                }
            }
            Field foundX = null;
            Field foundY = null;
            Field foundZ = null;
            for (Field field : doubles) {
                String fieldName = field.getName();
                if (fieldName.endsWith("_a") || fieldName.equals("xCoord")
                        || fieldName.endsWith("xCoord")) {
                    foundX = field;
                } else if (fieldName.endsWith("_b") || fieldName.equals("yCoord")
                        || fieldName.endsWith("yCoord")) {
                    foundY = field;
                } else if (fieldName.endsWith("_c") || fieldName.equals("zCoord")
                        || fieldName.endsWith("zCoord")) {
                    foundZ = field;
                }
            }
            vecX = foundX;
            vecY = foundY;
            vecZ = foundZ;
            rayAvailable = fovMethod != null && hitVec != null && vecCtor != null
                    && vecX != null && vecY != null && vecZ != null
                    && rayTrace != null && hitPos != null && getBlockState != null
                    && getBlock != null && blockId != null && opaqueCube != null;
            if (!rayAvailable) {
                System.err.println("[Nocturne] world reflection incomplete: "
                        + "getBlockState=" + getBlockState + " getBlock=" + getBlock
                        + " blockId=" + blockId + " opaque=" + opaqueCube
                        + " vecCtor=" + vecCtor + " rayTrace=" + rayTrace
                        + " hitPos=" + hitPos + " hitVec=" + hitVec
                        + " vecFields=" + doubles.size());
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("World overlay reflection unavailable", error);
        }
        try {
            Class<?> playerType = Class.forName("net.minecraft.entity.player.EntityPlayer");
            Field inv = playerType.getField("field_71071_by");
            Class<?> invType = inv.getType();
            Field slot = invType.getField("field_70461_c");
            Field main = invType.getField("field_70462_a");
            Method item = Class.forName("net.minecraft.item.ItemStack").getMethod("func_77973_b");
            bowItem = optionalClass("net.minecraft.item.ItemBow");
            snowballItem = optionalClass("net.minecraft.item.ItemSnowball");
            eggItem = optionalClass("net.minecraft.item.ItemEgg");
            enderPearlItem = optionalClass("net.minecraft.item.ItemEnderPearl");
            playerInventory = inv;
            inventoryCurrent = slot;
            inventoryMain = main;
            itemOfStack = item;
            productTrajAvailable = true;
        } catch (ReflectiveOperationException error) {
            // 反射缺失只禁用产品轨迹，不影响 WorldOverlay 构造。
            // Missing reflection only disables product trajectory, never WorldOverlay construction.
            System.err.println("[Nocturne] product trajectory unavailable: " + error);
            productTrajAvailable = false;
        }
        nameTagPresenter = settings == null ? null : new NameTagPresenter(new ForgeNameTagAdapter());
        if (settings != null && !align) {
            worldBindings = new WorldBindings(this, settings);
            worldPresenter = new WorldPresenter(worldBindings, worldBindings, worldBindings, false);
        } else {
            worldBindings = null;
            worldPresenter = null;
        }
    }

    void setExternalNames(boolean value) {
        externalNames = value;
    }

    void renderNames(float partial) {
        if (nameTagPresenter != null) {
            nameTagPresenter.render(partial);
        }
    }

    void clearNames() {
        if (nameTagPresenter != null) {
            nameTagPresenter.update(false, nameTagGeneration);
        }
    }

    private static Method firstMethodAny(Class<?> owner, String... names) {
        for (String name : names) {
            try {
                Method method = owner.getMethod(name);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
                // Try next mapping name.
            }
        }
        return null;
    }

    private static Class<?> optionalClass(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException ignored) {
            return null;
        }
    }

    private static Method firstMethod(Class<?> owner, String name, Class<?>... params) {
        try {
            Method method = owner.getMethod(name, params);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException error) {
            return null;
        }
    }

    private static Method findMethod(Class<?> owner, String returnType, int arity,
                                     Class<?>... params) {
        for (Method method : owner.getMethods()) {
            if (method.getParameterTypes().length != arity) continue;
            if (params.length > 0) {
                Class<?>[] actual = method.getParameterTypes();
                boolean match = true;
                for (int i = 0; i < params.length; i++) {
                    if (actual[i] != params[i]) {
                        match = false;
                        break;
                    }
                }
                if (!match) continue;
            }
            if (method.getReturnType().getName().equals(returnType)) {
                method.setAccessible(true);
                return method;
            }
        }
        return null;
    }

    private static Trajectory.Kind parseKind(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        try {
            return Trajectory.Kind.valueOf(token.trim().toUpperCase());
        } catch (IllegalArgumentException error) {
            return null;
        }
    }

    private static double[] parseTriple(String token) {
        if (token == null) {
            return null;
        }
        String[] parts = token.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new double[] {Double.parseDouble(parts[0].trim()),
                Double.parseDouble(parts[1].trim()), Double.parseDouble(parts[2].trim())};
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private boolean keyTap(String name, int code) {
        boolean down = Display.isActive();
        if (down) {
            try {
                down = screenOpen.get(game) == null;
            } catch (IllegalAccessException error) {
                down = false;
            }
        }
        down = down && Keyboard.isKeyDown(code);
        boolean was = keys.containsKey(name) && keys.get(name);
        keys.put(name, down);
        return down && !was;
    }

    private double position(Object entity, int axis, float t) throws IllegalAccessException {
        double start = previous[axis].getDouble(entity);
        return start + (current[axis].getDouble(entity) - start) * t;
    }

    private static Field optionalField(Class<?> type, String... names) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (String name : names) {
                try {
                    Field field = current.getDeclaredField(name);
                    field.setAccessible(true);
                    return field;
                } catch (NoSuchFieldException | SecurityException ignored) {
                    // 继续尝试下一个映射名或父类。
                    // Try the next mapping name or superclass.
                }
            }
        }
        return null;
    }

    private int thirdPersonView() {
        if (thirdPersonViewField == null || gameSettings == null) {
            return 0;
        }
        try {
            return thirdPersonViewField.getInt(gameSettings);
        } catch (IllegalAccessException ignored) {
            return 0;
        }
    }

    private double thirdPersonDistance(float t) {
        double distance = 4.0;
        if (thirdPersonDistanceField == null) {
            return distance;
        }
        try {
            distance = thirdPersonDistanceField.getFloat(entityRenderer);
            if (thirdPersonDistanceTempField != null) {
                double temp = thirdPersonDistanceTempField.getFloat(entityRenderer);
                distance = temp + (distance - temp) * t;
            }
        } catch (IllegalAccessException ignored) {
            return 4.0;
        }
        return distance > 0.0 ? distance : 4.0;
    }

    private static double[] cameraOffset(int view, float yaw, float pitch, double distance) {
        if (view <= 0 || distance <= 0.0) {
            return new double[] {0.0, 0.0, 0.0};
        }
        // 1.8.9 orientCamera：后视沿视线反向，前视（F5 两次）沿视线正向。
        // 1.8.9 orientCamera: back view moves against the look vector, front view (F5 twice) along it.
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double scale = (view == 2 ? 1.0 : -1.0) * distance;
        return new double[] {
            -Math.sin(yawRad) * Math.cos(pitchRad) * scale,
            -Math.sin(pitchRad) * scale,
            Math.cos(yawRad) * Math.cos(pitchRad) * scale
        };
    }

    private double[] cameraPosition(Object world, int view, double ex, double ey, double ez,
                                    float yaw, float pitch, float rayYaw, float rayPitch,
                                    float t) {
        if (view <= 0) {
            return new double[] {ex, ey, ez};
        }
        double distance = thirdPersonDistance(t);
        double[] offset = cameraOffset(view, yaw, pitch, distance);
        double ox = offset[0];
        double oy = offset[1];
        double oz = offset[2];
        if (rayAvailable) {
            // vanilla orientCamera 用当前 rotationYaw/Pitch 做碰撞射线，但相机最终按
            // 插值朝向放置；两者不能混用，否则快速转头时碰撞距离会偏离 GL 相机。
            // Vanilla casts collision rays with current rotationYaw/Pitch, then places
            // the camera using interpolated rotation; do not mix the two.
            double[] rayOffset = cameraOffset(view, rayYaw, rayPitch, distance);
            clipRay.world = world;
            clipRay.ex = ex;
            clipRay.ey = ey;
            clipRay.ez = ez;
            double hitDistance = CameraClip.distance(ex, ey, ez,
                    rayOffset[0], rayOffset[1], rayOffset[2], clipRay);
            double fullDistance = Math.sqrt(rayOffset[0] * rayOffset[0]
                    + rayOffset[1] * rayOffset[1] + rayOffset[2] * rayOffset[2]);
            if (fullDistance > 0.0 && hitDistance < fullDistance) {
                double ratio = hitDistance / fullDistance;
                ox *= ratio;
                oy *= ratio;
                oz *= ratio;
            }
        }
        return new double[] {ex + ox, ey + oy, ez + oz};
    }

    private Object player() throws IllegalAccessException {
        return playerField.get(game);
    }

    private Object level() throws IllegalAccessException {
        return worldField.get(game);
    }

    private Object blockPos(int x, int y, int z) throws ReflectiveOperationException {
        return blockPosCtor.newInstance(x, y, z);
    }

    private int blockIdAt(Object world, int x, int y, int z) {
        if (world == null) {
            return 0;
        }
        try {
            Object state = getBlockState.invoke(world, blockPos(x, y, z));
            Object block = getBlock.invoke(state);
            return (Integer) blockId.invoke(null, block);
        } catch (ReflectiveOperationException error) {
            disableRay(error);
            return 0;
        }
    }

    private boolean opaqueAt(Object world, int x, int y, int z) {
        try {
            Object state = getBlockState.invoke(world, blockPos(x, y, z));
            Object block = getBlock.invoke(state);
            return (Boolean) opaqueCube.invoke(block);
        } catch (ReflectiveOperationException error) {
            disableRay(error);
            return true;
        }
    }

    private boolean exposed(Object world, int x, int y, int z) {
        return !opaqueAt(world, x + 1, y, z) || !opaqueAt(world, x - 1, y, z)
                || !opaqueAt(world, x, y + 1, z) || !opaqueAt(world, x, y - 1, z)
                || !opaqueAt(world, x, y, z + 1) || !opaqueAt(world, x, y, z - 1);
    }

    private Object vec(double x, double y, double z) throws ReflectiveOperationException {
        return vecCtor.newInstance(x, y, z);
    }

    private RayHit ray(Object world, double x0, double y0, double z0,
                       double x1, double y1, double z1) {
        if (!rayAvailable || world == null) {
            return null;
        }
        try {
            Object start = vec(x0, y0, z0);
            Object end = vec(x1, y1, z1);
            Object hit = rayTrace.invoke(world, start, end);
            if (hit == null) {
                return null;
            }
            Object vector = hitVec.get(hit);
            Object pos = hitPos.invoke(hit);
            return new RayHit(vecX.getDouble(vector), vecY.getDouble(vector),
                    vecZ.getDouble(vector), pos);
        } catch (ReflectiveOperationException | NullPointerException error) {
            disableRay(error);
            return null;
        }
    }

    private void disableRay(Object error) {
        rayAvailable = false;
        if (!unavailableLogged) {
            unavailableLogged = true;
            System.err.println("[Nocturne] world raycast unavailable: " + error);
        }
    }

    private boolean clearLine(Object world, double x0, double y0, double z0,
                              double x1, double y1, double z1) {
        if (!rayAvailable) {
            return false;
        }
        return ray(world, x0, y0, z0, x1, y1, z1) == null;
    }

    private Esp2D.Visibility visibility(Object world, double cx, double cy, double cz,
                                        double tx, double ty, double tz, double radius, double size) {
        if (!rayAvailable) {
            return Esp2D.Visibility.UNKNOWN;
        }
        double[][] offsets = {
            {0, 0.5}, {0, 0.85}, {0, 0.15},
            {-0.5, 0.5}, {0.5, 0.5}, {0, 0.35}, {0, 0.65},
            {-0.35, 0.75}, {0.35, 0.75}
        };
        for (double[] offset : offsets) {
            double px = tx + offset[0] * radius * 2;
            double py = ty + offset[1] * size;
            if (clearLine(world, cx, cy, cz, px, py, tz)) {
                return Esp2D.Visibility.VISIBLE;
            }
        }
        return Esp2D.Visibility.OCCLUDED;
    }

    private boolean oreVisible(Object world, double cx, double cy, double cz, int x, int y, int z) {
        if (!rayAvailable) {
            return false;
        }
        RayHit hit = ray(world, cx, cy, cz, x + 0.5, y + 0.5, z + 0.5);
        if (hit == null) {
            return false;
        }
        try {
            return blockPos(x, y, z).equals(hit.pos);
        } catch (ReflectiveOperationException error) {
            disableRay(error);
            return false;
        }
    }

    @SubscribeEvent
    public void livingName(RenderLivingEvent.Specials.Pre event) {
        if (event == null || event.entity == null) {
            return;
        }
        if (nameTagPresenter != null) {
            if (!nameTagPresenter.isEnabled()) {
                return;
            }
        } else if (!namesOn) {
            return;
        }
        try {
            if (event.entity == player()) {
                return;
            }
            String nameValue = (String) name.invoke(event.entity);
            boolean shouldCancel = nameTagPresenter != null
                    ? nameTagPresenter.shouldCancelVanillaName(
                            living.isInstance(event.entity), nameValue)
                    : living.isInstance(event.entity) || NameTagStyle.isFixture(nameValue);
            if (shouldCancel) {
                event.setCanceled(true);
            }
        } catch (ReflectiveOperationException error) {
            disableRay(error);
        }
    }

    private void setNames(boolean next) {
        // 关闭再开启 names 时清除失败状态，与 Markers.setNames 一致。
        // Clear label failure on names off->on, matching Markers.setNames.
        if (!namesOn && next && settings != null) {
            settings.labelFailed(false);
        }
        if (namesOn != next) {
            namesOn = next;
            if (settings == null) {
                System.out.println("[Nocturne] world feature names=" + namesOn);
            }
        }
    }

    private void setEsp(boolean next) {
        if (espOn != next) {
            espOn = next;
            System.out.println("[Nocturne] world feature esp=" + espOn);
        }
    }

    private void setTraj(boolean next) {
        if (trajOn == next) {
            return;
        }
        trajOn = next;
        if (!trajOn) {
            preview.cancel();
            if (settings != null) {
                previewKind = null;
                productLoggedKind = null;
                productClearedLogged = false;
                productAimKind = null;
            }
            System.out.println("[Nocturne] world feature traj=false preview cleared");
        } else {
            previewNeedsAim = true;
            previewReadyTick = ticks + 20;
            System.out.println("[Nocturne] world feature traj=true");
        }
    }

    private void reportRuntime(int slot, String id, String token) {
        if (settings == null) {
            return;
        }
        String previous = runtimeTokens[slot];
        if (token == null ? previous == null : token.equals(previous)) {
            return;
        }
        runtimeTokens[slot] = token;
        settings.runtime(id, token);
    }

    private void logProductEnabledFeatures() {
        boolean names = settings != null && settings.flag("names", false);
        boolean esp = settings != null && settings.flag("worldEsp", false);
        boolean traj = settings != null && settings.flag("worldTraj", false);
        boolean ore = settings != null && settings.flag("worldOre", false);
        System.out.println("[Nocturne] world enabled features="
                + (names ? "names," : "") + (esp ? "esp," : "")
                + (traj ? "traj," : "") + (ore ? "ore" : "")
                + " scale=" + (settings == null ? 100 : settings.nameScale())
                + " color=" + String.format("%06x", tagColor));
    }

    private void setOre(boolean next) {
        if (oreOn == next) {
            return;
        }
        oreOn = next;
        if (!oreOn) {
            visibleOres.clear();
            lastMarks.clear();
            lastOreLog = "";
            System.out.println("[Nocturne] world feature ore=false cleared");
        } else {
            oreTicks = 0;
            System.out.println("[Nocturne] world feature ore=true");
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ticks++;
        try {
            Object world = level();
            Object player = player();
            boolean inWorld = world != null && player != null && (Boolean) local.invoke(game);
            if (worldPresenter != null) {
                if (settings != null) {
                    syncNameTagWorld(world, inWorld);
                    setNames(settings.flag("names", false));
                }
                if (nameTagPresenter != null) {
                    nameTagPresenter.tick();
                }
                if (!inWorld) {
                    clearSharedTickState();
                    worldPresenter.leaveWorld();
                    if (lastLevel != null) {
                        System.out.println("[Nocturne] world left; cleared world features");
                        lastLevel = null;
                    }
                    tracked.clear();
                    clearWorldCaches();
                    return;
                }
                syncSharedTickState(world, player);
                if (lastLevel != world) {
                    lastLevel = world;
                    worldPresenter.leaveWorld();
                    if (!worldLogged) {
                        worldLogged = true;
                        logProductEnabledFeatures();
                    } else {
                        System.out.println("[Nocturne] world entered; marks reset");
                    }
                    tracked.clear();
                    clearWorldCaches();
                }
                boolean esp = settings.flag("worldEsp", false);
                if (esp != espOn) {
                    espOn = esp;
                    System.out.println("[Nocturne] world feature esp=" + esp);
                }
                boolean traj = settings.flag("worldTraj", false);
                if (traj != trajOn) {
                    trajOn = traj;
                    if (traj) {
                        System.out.println("[Nocturne] world feature traj=true");
                    }
                }
                worldPresenter.tick();
                observeSharedProjectiles(world, player);
                return;
            }
            if (settings != null) {
                syncNameTagWorld(world, inWorld);
            }
            if (settings != null) {
                setNames(settings.flag("names", false));
                setEsp(settings.flag("worldEsp", false));
                setTraj(settings.flag("worldTraj", false));
                setOre(settings.flag("worldOre", false));
            } else {
                if (keyTap("z", Keyboard.KEY_Z)) {
                    setNames(!namesOn);
                }
                if (keyTap("x", Keyboard.KEY_X)) {
                    setEsp(!espOn);
                }
                if (keyTap("b", Keyboard.KEY_B)) {
                    setTraj(!trajOn);
                }
                if (keyTap("c", Keyboard.KEY_C)) {
                    setOre(!oreOn);
                }
                if (keyTap("v", Keyboard.KEY_V)) {
                    oreFilter = nextFilter(oreFilter);
                    oreTicks = 0;
                    System.out.println("[Nocturne] ore filter=" + filterName(oreFilter));
                }
            }
            if (nameTagPresenter != null) {
                nameTagPresenter.tick();
            }
            if (settings != null) {
                if (!inWorld) {
                    reportRuntime(1, "worldEsp", null);
                    reportRuntime(2, "worldOre", null);
                    reportRuntime(3, "worldTraj", null);
                } else {
                    reportRuntime(1, "worldEsp", espOn ? "active" : null);
                    reportRuntime(2, "worldOre", oreOn ? "active" : null);
                    reportRuntime(3, "worldTraj",
                            trajOn ? (preview.active() ? "active" : "idle") : null);
                }
            }
            if (!inWorld) {
                if (lastLevel != null) {
                    System.out.println("[Nocturne] world left; cleared world features");
                    lastLevel = null;
                    preview.cancel();
                    if (settings != null) {
                        previewKind = null;
                        productLoggedKind = null;
                        productClearedLogged = false;
                        productAimKind = null;
                    }
                    previewNeedsAim = true;
                    previewReadyTick = ticks + 20;
                    visibleOres.clear();
                    lastMarks.clear();
                    tracked.clear();
                    lastOreLog = "";
                }
                clearWorldCaches();
                return;
            }
            if (lastLevel != world) {
                lastLevel = world;
                if (!worldLogged) {
                    worldLogged = true;
                    System.out.println("[Nocturne] world enabled features="
                            + (namesOn ? "names," : "") + (espOn ? "esp," : "")
                            + (trajOn ? "traj," : "") + (oreOn ? "ore" : "")
                            + " scale=" + (settings == null ? 100 : settings.nameScale())
                            + " color=" + String.format("%06x", tagColor));
                } else {
                    System.out.println("[Nocturne] world entered; marks reset");
                }
                preview.cancel();
                previewKind = null;
                productLoggedKind = null;
                productClearedLogged = false;
                productAimKind = null;
                previewNeedsAim = true;
                previewReadyTick = ticks + 20;
                oreTicks = 0;
                visibleOres.clear();
                lastMarks.clear();
                lastOreLog = "";
                tracked.clear();
                clearWorldCaches();
            }
            Object camera = cameraView.invoke(game);
            if (camera == null) {
                camera = player;
            }
            float yawNow = yaw.getFloat(camera);
            float pitchNow = pitch.getFloat(camera);
            double py = current[1].getDouble(camera);
            double eye = (Float) eyeHeight.invoke(camera);
            double px = current[0].getDouble(camera);
            double pz = current[2].getDouble(camera);
            double eyeY = py + eye;
            if (trajOn && previewConfigured && previewNeedsAim && ticks >= previewReadyTick) {
                previewNeedsAim = false;
                if (!rayAvailable) {
                    preview.cancel();
                    System.out.println("[Nocturne] traj preview unavailable: no world raycast");
                } else {
                    preview.aim(previewKind, previewPos[0], previewPos[1], previewPos[2],
                            previewMotion[0], previewMotion[1], previewMotion[2],
                            collisionFor(world));
                    Trajectory.Result r = preview.result();
                    System.out.println("[Nocturne] traj preview kind=" + previewKind
                            + " axis=" + r.axis + " ticks=" + r.ticks
                            + " x=" + fmt(r.x) + " y=" + fmt(r.y) + " z=" + fmt(r.z));
                }
            }
            if (oreOn) {
                oreTicks++;
                if (oreTicks % 10 == 0) {
                    updateOres(world, px, eyeY, pz);
                }
            } else if (visibleOres.size() != 0) {
                visibleOres.clear();
            }
            trackProjectiles(world);
        } catch (ReflectiveOperationException error) {
            if (!unavailableLogged) {
                unavailableLogged = true;
                System.err.println("[Nocturne] world tick unavailable: " + error);
            }
        }
    }

    private Trajectory.Kind heldThrowable(Object player) {
        if (!productTrajAvailable || player == null) {
            return null;
        }
        try {
            Object inventory = playerInventory.get(player);
            int slot = inventoryCurrent.getInt(inventory);
            Object[] stacks = (Object[]) inventoryMain.get(inventory);
            if (slot < 0 || slot >= stacks.length || stacks[slot] == null) {
                return null;
            }
            Object item = itemOfStack.invoke(stacks[slot]);
            if (item == null) {
                return null;
            }
            if (bowItem != null && bowItem.isInstance(item)) {
                return Trajectory.Kind.ARROW;
            }
            if (snowballItem != null && snowballItem.isInstance(item)) {
                return Trajectory.Kind.SNOWBALL;
            }
            if (eggItem != null && eggItem.isInstance(item)) {
                return Trajectory.Kind.EGG;
            }
            if (enderPearlItem != null && enderPearlItem.isInstance(item)) {
                return Trajectory.Kind.ENDER_PEARL;
            }
            return null;
        } catch (ReflectiveOperationException | ClassCastException error) {
            System.err.println("[Nocturne] product trajectory read failed: " + error);
            productTrajAvailable = false;
            return null;
        }
    }

    private void updateProductPreview(Object world, Object player, double x, double y, double z,
                                      float yawNow, float pitchNow) {
        Trajectory.Kind held = heldThrowable(player);
        if (held != null) {
            previewKind = held;
            boolean changed = held != productAimKind
                    || Math.abs(x - productAimX) > 1e-4
                    || Math.abs(y - productAimY) > 1e-4
                    || Math.abs(z - productAimZ) > 1e-4
                    || Math.abs(yawNow - productAimYaw) > 0.01f
                    || Math.abs(pitchNow - productAimPitch) > 0.01f;
            if (changed) {
                // 1.8.9 投掷初速度：箭 3.0，其余 1.5。
                // 1.8.9 throw speed: arrow 3.0, others 1.5.
                double speed = held == Trajectory.Kind.ARROW ? 3.0 : 1.5;
                double yawRad = Math.toRadians(yawNow);
                double pitchRad = Math.toRadians(pitchNow);
                double mx = -Math.sin(yawRad) * Math.cos(pitchRad) * speed;
                double my = -Math.sin(pitchRad) * speed;
                double mz = Math.cos(yawRad) * Math.cos(pitchRad) * speed;
                // 产品路径 160 步，夹具仍用 400 步默认值。
                // Product path uses 160 steps; fixture keeps the 400-step default.
                preview.aim(held, x, y, z, mx, my, mz, collisionFor(world), 160);
                productAimKind = held;
                productAimX = x;
                productAimY = y;
                productAimZ = z;
                productAimYaw = yawNow;
                productAimPitch = pitchNow;
            }
            previewNeedsAim = false;
            productClearedLogged = false;
            if (held != productLoggedKind) {
                productLoggedKind = held;
                Trajectory.Result r = preview.result();
                if (r != null) {
                    System.out.println("[Nocturne] traj preview kind=" + held
                            + " axis=" + r.axis + " ticks=" + r.ticks
                            + " x=" + fmt(r.x) + " y=" + fmt(r.y) + " z=" + fmt(r.z));
                }
            }
            return;
        }
        previewKind = null;
        productLoggedKind = null;
        productAimKind = null;
        if (preview.active()) {
            preview.cancel();
            if (!productClearedLogged) {
                productClearedLogged = true;
                System.out.println("[Nocturne] traj preview cleared (no throwable held)");
            }
        }
    }

    // 跨 ±180 的 yaw 插值，避免 179 -> -179 时经过 0。
    // Yaw interpolation across ±180 so 179 -> -179 does not pass through 0.
    private static float lerpYaw(float prev, float cur, float t) {
        float delta = cur - prev;
        if (delta > 180.0f) {
            delta -= 360.0f;
        } else if (delta < -180.0f) {
            delta += 360.0f;
        }
        return prev + delta * t;
    }

    private static String fmt(double value) {
        return String.format(java.util.Locale.ROOT, "%.4f", value);
    }

    private static Set<OreCatalog.Ore> nextFilter(Set<OreCatalog.Ore> current) {
        if (current.size() == OreCatalog.Ore.values().length) {
            return EnumSet.of(OreCatalog.Ore.DIAMOND);
        }
        if (current.equals(EnumSet.of(OreCatalog.Ore.DIAMOND))) {
            return EnumSet.of(OreCatalog.Ore.COAL);
        }
        if (current.equals(EnumSet.of(OreCatalog.Ore.COAL))) {
            return EnumSet.noneOf(OreCatalog.Ore.class);
        }
        if (current.isEmpty()) {
            return EnumSet.of(OreCatalog.Ore.GOLD);
        }
        return EnumSet.allOf(OreCatalog.Ore.class);
    }

    private static String filterName(Set<OreCatalog.Ore> filter) {
        if (filter.isEmpty()) {
            return "none";
        }
        if (filter.size() == OreCatalog.Ore.values().length) {
            return "all";
        }
        StringBuilder text = new StringBuilder();
        for (OreCatalog.Ore ore : filter) {
            if (text.length() > 0) text.append("+");
            text.append(ore.id);
        }
        return text.toString();
    }

    private void updateOres(Object world, double eyeX, double eyeY, double eyeZ) {
        final Object levelRef = world;
        final double ex = eyeX;
        final double ey = eyeY;
        final double ez = eyeZ;
        int radius = 8;
        String envRadius = settings == null ? System.getenv("NOCTURNE_ORE_RADIUS") : null;
        if (envRadius != null) {
            try {
                radius = Math.max(2, Math.min(12, Integer.parseInt(envRadius.trim())));
            } catch (NumberFormatException ignored) {
            }
        }
        int cx = (int) Math.floor(ex);
        int cy = (int) Math.floor(ey);
        int cz = (int) Math.floor(ez);
        VisibleOres.View view = new VisibleOres.View() {
            @Override
            public int blockId(int x, int y, int z) {
                return blockIdAt(levelRef, x, y, z);
            }

            @Override
            public boolean exposed(int x, int y, int z) {
                return WorldOverlay.this.exposed(levelRef, x, y, z);
            }

            @Override
            public boolean rayVisible(int x, int y, int z) {
                return oreVisible(levelRef, ex, ey, ez, x, y, z);
            }
        };
        List<VisibleOres.Mark> marks = visibleOres.update(view, oreFilter, cx, cy, cz, radius);
        lastMarks.clear();
        lastMarks.addAll(marks);
        StringBuilder summary = new StringBuilder();
        for (VisibleOres.Mark mark : marks) {
            if (summary.length() > 0) summary.append(", ");
            summary.append(mark.x).append(',').append(mark.y).append(',').append(mark.z)
                    .append('=').append(mark.ore.id);
        }
        String log = "filter=" + filterName(oreFilter) + " marks=" + marks.size()
                + (summary.length() == 0 ? "" : " [" + summary + "]");
        if (!log.equals(lastOreLog)) {
            lastOreLog = log;
            System.out.println("[Nocturne] ores " + log);
        }
    }

    private void clearWorldCaches() {
        collisionWorld = null;
        cachedCollision = null;
        clearServerTracked();
        sharedProjectiles.clear();
        sharedProjectileSeen.clear();
        sharedProjectileEnded.clear();
        sharedProjectileBaseline = false;
        sharedLastHeldKind = null;
    }

    private void clearServerTracked() {
        synchronized (serverTracked) {
            serverTracked.clear();
        }
    }

    private Trajectory.Collision collisionFor(final Object world) {
        if (world == collisionWorld && cachedCollision != null) {
            return cachedCollision;
        }
        collisionWorld = world;
        cachedCollision = new Trajectory.Collision() {
            @Override
            public Trajectory.Hit cast(double x0, double y0, double z0,
                                       double x1, double y1, double z1) {
                RayHit hit = ray(world, x0, y0, z0, x1, y1, z1);
                if (hit == null) {
                    return null;
                }
                double dx = Math.abs(x1 - x0);
                double dy = Math.abs(y1 - y0);
                double dz = Math.abs(z1 - z0);
                double[] distance = {
                    Math.abs(hit.x - Math.rint(hit.x)),
                    Math.abs(hit.y - Math.rint(hit.y)),
                    Math.abs(hit.z - Math.rint(hit.z))
                };
                String axis = "X";
                int best = 0;
                if (distance[1] < distance[best]) best = 1;
                if (distance[2] < distance[best]) best = 2;
                if (distance[best] > 1e-3) {
                    if (dy >= dx && dy >= dz) best = 1;
                    else if (dz >= dx) best = 2;
                }
                axis = best == 0 ? "X" : best == 1 ? "Y" : "Z";
                return new Trajectory.Hit(hit.x, hit.y, hit.z, axis);
            }
        };
        return cachedCollision;
    }

    private void observeSharedProjectiles(Object world, Object player) {
        Trajectory.Kind held = heldThrowable(player);
        if (held != sharedLastHeldKind) {
            sharedLastHeldKind = held;
            sharedProjectiles.clear();
            sharedProjectileSeen.clear();
            sharedProjectileEnded.clear();
            sharedProjectileBaseline = false;
        }
        if (world == null) {
            return;
        }
        try {
            Map<Object, Trajectory.Kind> present = new IdentityHashMap<>();
            for (Object entity : (List<?>) entities.get(world)) {
                String kind = projectileKind(entity);
                if (kind != null) {
                    present.put(entity, Trajectory.Kind.valueOf(kind));
                }
            }
            if (!sharedProjectileBaseline) {
                sharedProjectileSeen.addAll(present.keySet());
                sharedProjectileBaseline = true;
                return;
            }
            Iterator<Map.Entry<Object, Trajectory.Kind>> iterator =
                    sharedProjectiles.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<Object, Trajectory.Kind> entry = iterator.next();
                Object entity = entry.getKey();
                Trajectory.Kind kind = entry.getValue();
                if (!present.containsKey(entity) || projectileLanded(entity, kind)) {
                    sharedProjectileEnded.add(kind);
                    iterator.remove();
                }
            }
            for (Map.Entry<Object, Trajectory.Kind> entry : present.entrySet()) {
                Object entity = entry.getKey();
                Trajectory.Kind kind = entry.getValue();
                if (sharedProjectileSeen.add(entity)) {
                    if (projectileLanded(entity, kind)) {
                        sharedProjectileEnded.add(kind);
                    } else {
                        sharedProjectiles.put(entity, kind);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException error) {
            // 投掷物探测失败不得影响世界渲染。
            // A projectile probe failure must not disable world rendering.
            sharedProjectileBaseline = false;
        }
    }

    private boolean projectileLanded(Object entity, Trajectory.Kind kind) {
        if (kind == Trajectory.Kind.ARROW) {
            if (!arrowGroundFieldTried) {
                arrowGroundFieldTried = true;
                try {
                    Field field = Class.forName(
                            "net.minecraft.entity.projectile.EntityArrow")
                            .getDeclaredField("field_70254_i");
                    field.setAccessible(true);
                    arrowGroundField = field;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    arrowGroundField = null;
                }
            }
            if (arrowGroundField != null) {
                try {
                    if (arrowGroundField.getBoolean(entity)) {
                        return true;
                    }
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    arrowGroundField = null;
                }
            }
        }
        try {
            if (motion[0] == null || motion[1] == null || motion[2] == null) {
                return false;
            }
            double mx = motion[0].getDouble(entity);
            double my = motion[1].getDouble(entity);
            double mz = motion[2].getDouble(entity);
            return Math.abs(mx) + Math.abs(my) + Math.abs(mz) < 0.25;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    boolean sharedProjectileEnded(Trajectory.Kind kind) {
        return kind != null && sharedProjectileEnded.remove(kind);
    }

    private static String projectileKind(Object entity) {
        String className = entity.getClass().getName();
        if (className.endsWith("EntitySnowball")) return "SNOWBALL";
        if (className.endsWith("EntityEgg")) return "EGG";
        if (className.endsWith("EntityEnderPearl")) return "ENDER_PEARL";
        if (className.endsWith("EntityArrow")) return "ARROW";
        return null;
    }

    private void trackProjectiles(Object world) throws ReflectiveOperationException {
        Set<Object> present = java.util.Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (Object entity : (List<?>) entities.get(world)) {
            String kind = projectileKind(entity);
            if (kind == null) {
                continue;
            }
            present.add(entity);
            double x = current[0].getDouble(entity);
            double y = current[1].getDouble(entity);
            double z = current[2].getDouble(entity);
            Tracked state = tracked.get(entity);
            if (state == null) {
                state = new Tracked(++trackedSeq, kind, x, y, z, ticks);
                tracked.put(entity, state);
                double mx = motion[0] == null ? 0 : motion[0].getDouble(entity);
                double my = motion[1] == null ? 0 : motion[1].getDouble(entity);
                double mz = motion[2] == null ? 0 : motion[2].getDouble(entity);
                System.out.println("[Nocturne] traj start id=" + state.id + " kind=" + kind
                        + " x=" + fmt(x) + " y=" + fmt(y) + " z=" + fmt(z)
                        + " mx=" + fmt(mx) + " my=" + fmt(my) + " mz=" + fmt(mz));
            } else {
                state.x = x;
                state.y = y;
                state.z = z;
            }
            state.lastTick = ticks;
        }
        Iterator<Map.Entry<Object, Tracked>> iterator = tracked.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Object, Tracked> entry = iterator.next();
            if (!present.contains(entry.getKey())) {
                Tracked state = entry.getValue();
                System.out.println("[Nocturne] traj end id=" + state.id + " kind=" + state.kind
                        + " x=" + fmt(state.x) + " y=" + fmt(state.y) + " z=" + fmt(state.z)
                        + " ticks=" + (state.lastTick - state.startTick));
                iterator.remove();
            }
        }
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) throws ReflectiveOperationException {
        if (event.phase != TickEvent.Phase.END || worldPresenter != null) {
            return;
        }
        serverTicks++;
        if (!serverReflectionTried) {
            serverReflectionTried = true;
            try {
                Class<?> fml = Class.forName("net.minecraftforge.fml.common.FMLCommonHandler");
                fmlHandler = fml.getMethod("instance").invoke(null);
                serverInstance = fml.getMethod("getMinecraftServerInstance");
                Object server = serverInstance.invoke(fmlHandler);
                Class<?> serverClass = Class.forName("net.minecraft.server.MinecraftServer");
                Method found = firstMethod(serverClass, "func_71218_a", int.class);
                if (found == null) {
                    for (Method method : serverClass.getMethods()) {
                        Class<?>[] params = method.getParameterTypes();
                        if (params.length == 1 && params[0] == int.class
                                && method.getReturnType().getName().endsWith("WorldServer")) {
                            found = method;
                            break;
                        }
                    }
                }
                serverWorldFor = found;
            } catch (ReflectiveOperationException error) {
                System.err.println("[Nocturne] server trajectory reflection unavailable: " + error);
                clearServerTracked();
                return;
            }
        }
        if (serverInstance == null || serverWorldFor == null || fmlHandler == null) {
            clearServerTracked();
            return;
        }
        Object server = serverInstance.invoke(fmlHandler);
        if (server == null) {
            clearServerTracked();
            return;
        }
        Object world = serverWorldFor.invoke(server, 0);
        if (world == null) {
            clearServerTracked();
            return;
        }
        synchronized (serverTracked) {
            Set<Object> present = java.util.Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
            for (Object entity : (List<?>) entities.get(world)) {
                String kind = projectileKind(entity);
                if (kind == null) {
                    continue;
                }
                present.add(entity);
                double x = current[0].getDouble(entity);
                double y = current[1].getDouble(entity);
                double z = current[2].getDouble(entity);
                Tracked state = serverTracked.get(entity);
                if (state == null) {
                    state = new Tracked(++serverSeq, kind, x, y, z, serverTicks);
                    serverTracked.put(entity, state);
                    System.out.println("[Nocturne] straj start id=" + state.id + " kind=" + kind
                            + " x=" + fmt(x) + " y=" + fmt(y) + " z=" + fmt(z));
                } else {
                    state.x = x;
                    state.y = y;
                    state.z = z;
                }
                state.lastTick = serverTicks;
            }
            Iterator<Map.Entry<Object, Tracked>> iterator = serverTracked.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<Object, Tracked> entry = iterator.next();
                if (!present.contains(entry.getKey())) {
                    Tracked state = entry.getValue();
                    System.out.println("[Nocturne] straj end id=" + state.id + " kind=" + state.kind
                            + " x=" + fmt(state.x) + " y=" + fmt(state.y) + " z=" + fmt(state.z)
                            + " ticks=" + (state.lastTick - state.startTick));
                    iterator.remove();
                }
            }
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent frame) {
        try {
            Object world = level();
            Object player = player();
            Object cameraEntity = cameraView.invoke(game);
            if (cameraEntity == null) {
                cameraEntity = player;
            }
            if (world == null || player == null || cameraEntity == null
                    || !(Boolean) local.invoke(game) || fovMethod == null) {
                return;
            }
            // glGetInteger needs the buffer position at zero; allocate fresh each frame.
            java.nio.IntBuffer buffer = org.lwjgl.BufferUtils.createIntBuffer(16);
            glGetInteger(GL_VIEWPORT, buffer);
            int[] previousViewport = new int[4];
            buffer.get(previousViewport);
            int w = previousViewport[2];
            int h = previousViewport[3];
            if (w <= 0 || h <= 0) {
                return;
            }
            if (align) {
                alignFrame++;
                alignView.clear();
                alignProjection.clear();
                glGetFloat(GL_MODELVIEW_MATRIX, alignView);
                glGetFloat(GL_PROJECTION_MATRIX, alignProjection);
            }
            float t = frame.partialTicks;
            double ex = position(cameraEntity, 0, t);
            double baseY = position(cameraEntity, 1, t);
            double ez = position(cameraEntity, 2, t);
            double ey = baseY + (Float) eyeHeight.invoke(cameraEntity);
            if (align) {
                alignEx = ex;
                alignBaseY = baseY;
                alignEz = ez;
            }
            float yawNow = lerpYaw(previousYaw.getFloat(cameraEntity),
                    yaw.getFloat(cameraEntity), t);
            float pitchNow = previousPitch.getFloat(cameraEntity)
                    + (pitch.getFloat(cameraEntity) - previousPitch.getFloat(cameraEntity)) * t;
            // 产品投掷物预览仍使用玩家自身眼位与朝向；相机实体只负责取景。
            // Product throwable preview still uses the player's eye/rotation; camera entity only frames.
            double playerX = ex;
            double playerY = ey;
            double playerZ = ez;
            float playerYaw = yawNow;
            float playerPitch = pitchNow;
            if (cameraEntity != player) {
                playerX = position(player, 0, t);
                playerY = position(player, 1, t) + (Float) eyeHeight.invoke(player);
                playerZ = position(player, 2, t);
                playerYaw = lerpYaw(previousYaw.getFloat(player), yaw.getFloat(player), t);
                playerPitch = previousPitch.getFloat(player)
                        + (pitch.getFloat(player) - previousPitch.getFloat(player)) * t;
            }
            int view = thirdPersonView();
            // 第三人称相机位置与 1.8.9 orientCamera 一致；第一人称保持相机实体眼位。
            // Third-person camera position matches 1.8.9 orientCamera; first-person keeps camera entity eye.
            double[] camera = cameraPosition(world, view, ex, ey, ez, yawNow, pitchNow,
                    yaw.getFloat(cameraEntity), pitch.getFloat(cameraEntity), t);
            double cx = camera[0];
            double cy = camera[1];
            double cz = camera[2];
            float viewYaw = yawNow;
            float viewPitch = pitchNow;
            if (view == 2) {
                // 前视相机位于玩家前方并回头看向玩家，投影朝向翻转 180。
                // Front camera sits ahead and looks back at the player, so projection flips 180.
                viewYaw = yawNow + 180.0F;
                viewPitch = -pitchNow;
            }
            if (align) {
                alignOffsetX = 0.0;
                alignOffsetY = 0.0;
                alignOffsetZ = 0.0;
                if (view == 0) {
                    // GL_MODELVIEW 以 render view entity 脚底为输入基准，orientCamera 已减
                    // eyeHeight；第一人称另有 -0.1 相机后移，产品 bounds 使用眼位相机，
                    // 故矩阵输入沿视线反向补偿 0.1。
                    // GL_MODELVIEW is feet-relative (orientCamera subtracts eyeHeight);
                    // first person adds a -0.1 camera pullback while product bounds uses
                    // the eye camera, so shift matrix input 0.1 opposite the look vector.
                    double yr = Math.toRadians(yawNow);
                    double pr = Math.toRadians(pitchNow);
                    alignOffsetX = 0.1 * Math.sin(yr) * Math.cos(pr);
                    alignOffsetY = 0.1 * Math.sin(pr);
                    alignOffsetZ = -0.1 * Math.cos(yr) * Math.cos(pr);
                }
            }
            float fov = fovMethod.getParameterCount() == 2
                    ? (Float) fovMethod.invoke(entityRenderer, t, true)
                    : (Float) fovMethod.invoke(entityRenderer, t);
            if (worldPresenter != null) {
                sharedWorld = world;
                sharedPlayer = player;
                sharedCameraEntity = cameraEntity;
                sharedCameraX = cx;
                sharedCameraY = cy;
                sharedCameraZ = cz;
                sharedViewYaw = viewYaw;
                sharedViewPitch = viewPitch;
                sharedFov = fov;
                sharedScanX = current[0].getDouble(cameraEntity);
                sharedScanY = current[1].getDouble(cameraEntity)
                        + (Float) eyeHeight.invoke(cameraEntity);
                sharedScanZ = current[2].getDouble(cameraEntity);
                if (world != sharedLastWorld) {
                    sharedLastWorld = world;
                    sharedWorldGeneration++;
                }
            }
            if (settings != null) {
                syncNameTagWorld(world, true);
                nameTagPlayer = player;
                nameTagCameraEntity = cameraEntity;
                nameTagWidth = w;
                nameTagHeight = h;
                nameTagFov = fov;
                nameTagCx = cx;
                nameTagCy = cy;
                nameTagCz = cz;
                nameTagYaw = viewYaw;
                nameTagPitch = viewPitch;
            }
            int texture = glGetInteger(GL_TEXTURE_BINDING_2D);
            glPushAttrib(GL_ALL_ATTRIB_BITS);
            glMatrixMode(GL_PROJECTION);
            glPushMatrix();
            glLoadIdentity();
            glOrtho(0, w, h, 0, -1, 1);
            glMatrixMode(GL_MODELVIEW);
            glPushMatrix();
            glLoadIdentity();
            try {
                glDisable(GL_LIGHTING);
                glDisable(GL_DEPTH_TEST);
                glDepthMask(false);
                glDisable(GL_CULL_FACE);
                int fontHeight = Math.max(1, Math.round(16 * tagFactor()));
                if (worldPresenter != null) {
                    worldPresenter.render(w, h, t);
                    if (!externalNames && nameTagPresenter != null) {
                        nameTagPresenter.render(t);
                    }
                } else {
                    if (oreOn) {
                        drawOres(w, h, fov, cx, cy, cz, viewYaw, viewPitch);
                    }
                    if (world != null && (settings == null || espOn || align)) {
                        drawEntities(world, cameraEntity, player, t, w, h, fov, cx, cy, cz,
                                viewYaw, viewPitch, fontHeight);
                    }
                    if (!externalNames && nameTagPresenter != null) {
                        nameTagPresenter.render(t);
                    }
                    if (settings != null && trajOn && rayAvailable) {
                        updateProductPreview(world, player, playerX, playerY - 0.1, playerZ,
                                playerYaw, playerPitch);
                    } else if (settings != null && trajOn && !rayAvailable && preview.active()) {
                        // 射线不可用时取消旧预览，避免继续绘制过期轨迹。
                        // Cancel stale preview when raycast is unavailable so old trajectory is not drawn.
                        preview.cancel();
                        previewKind = null;
                        productLoggedKind = null;
                        productClearedLogged = false;
                        productAimKind = null;
                    }
                    if (trajOn && preview.active() && preview.result() != null) {
                        drawPreview(w, h, fov, cx, cy, cz, viewYaw, viewPitch, fontHeight);
                    }
                }
            } finally {
                glPopMatrix();
                glMatrixMode(GL_PROJECTION);
                glPopMatrix();
                glMatrixMode(GL_MODELVIEW);
                glPopAttrib();
                bindTexture.invoke(null, texture);
                resetColor.invoke(null);
            }
        } catch (ReflectiveOperationException error) {
            if (!unavailableLogged) {
                unavailableLogged = true;
                System.err.println("[Nocturne] world render unavailable: " + error);
            }
        }
    }

    private float tagFactor() {
        int percent = settings == null ? 100 : settings.nameScale();
        return new NameTagStyle(tagColor, percent).factor();
    }

    private void drawEntities(Object world, Object cameraEntity, Object player, float t,
                              int w, int h, float fov, double cx, double cy, double cz,
                              float yawNow, float pitchNow, int fontHeight)
            throws ReflectiveOperationException {
        int alignCount = 0;
        int alignNulls = 0;
        int alignNear = 0;
        int alignOffscreen = 0;
        double alignMaxBox = 0.0;
        double alignMaxLabel = 0.0;
        boolean measure = align && (namesOn || espOn);
        for (Object target : (List<?>) entities.get(world)) {
            if (target == player || target == cameraEntity) {
                continue;
            }
            String label = (String) name.invoke(target);
            if ((label == null || label.isEmpty()) && entityName != null) {
                label = (String) entityName.invoke(target);
            }
            if (label == null || label.isEmpty()) {
                label = "Entity";
            }
            boolean fixture = stand.isInstance(target) && NameTagStyle.isFixture(label);
            if (!fixture && !living.isInstance(target)) {
                continue;
            }
            double tx = position(target, 0, t);
            double ty = position(target, 1, t);
            double tz = position(target, 2, t);
            double radius = width.getFloat(target) / 2;
            double size = height.getFloat(target);
            Esp2D.Visibility visibility = visibility(world, cx, cy, cz, tx, ty, tz, radius, size);
            double[] bounds = ReferenceProjection.bounds(w, h, fov, cx, cy, cz,
                    yawNow, pitchNow, tx, ty, tz, radius, size, fontHeight, reference);
            if (measure) {
                double[] matrix = ReferenceProjection.boundsMatrix(w, h, alignProjection, alignView,
                        tx - alignEx + alignOffsetX, ty - alignBaseY + alignOffsetY,
                        tz - alignEz + alignOffsetZ, radius, size, fontHeight, matrixReference);
                if (bounds == null || matrix == null) {
                    alignNulls++;
                } else if (!ReferenceProjection.clearOfNearPlane(cx, cy, cz, yawNow, pitchNow,
                        tx, ty, tz, radius, size, ALIGN_MIN_FORWARD)) {
                    alignNear++;
                } else if (!alignOnScreen(bounds, w, h)) {
                    // 屏幕外近侧角点会把 MathHelper 三角表与 double 三角的微小差异放大到
                    // 数百像素；只统计完整落在视口内的有效样本。
                    // Off-screen side corners amplify the tiny MathHelper-table vs double-trig
                    // difference into hundreds of pixels; only compare fully on-screen samples.
                    alignOffscreen++;
                } else {
                    alignCount++;
                    double boxError = Math.max(
                            Math.max(Math.abs(bounds[0] - matrix[0]), Math.abs(bounds[1] - matrix[1])),
                            Math.max(Math.abs(bounds[2] - matrix[2]), Math.abs(bounds[3] - matrix[3])));
                    double labelError = Math.max(Math.abs(bounds[4] - matrix[4]),
                            Math.abs(bounds[5] - matrix[5]));
                    if (boxError > alignMaxBox) {
                        alignMaxBox = boxError;
                    }
                    if (labelError > alignMaxLabel) {
                        alignMaxLabel = labelError;
                    }
                }
            }
            if (bounds == null) {
                continue;
            }
            // 裁剪失败时框与标签都不绘制。
            // Draw neither box nor label when clipping fails.
            int[] clip = Esp2D.clip(bounds[0], bounds[1], bounds[2], bounds[3], w, h);
            if (clip == null) {
                continue;
            }
            if (espOn && Esp2D.renderable(visibility, true)) {
                outline(clip[0], clip[1], clip[2] - clip[0], clip[3] - clip[1],
                        tagColor, ESP_ALPHA, 1);
            }
            if (settings == null && namesOn && visibility == Esp2D.Visibility.VISIBLE) {
                int x = (int) Math.round(bounds[4]);
                int baseline = (int) Math.round(bounds[5] + fontHeight);
                centered(NameTagStyle.display(label), x, baseline, 0xFF000000 | tagColor,
                        tagFactor(), true);
            }
        }
        if (align) {
            writeAlign(w, h, alignCount, alignMaxBox, alignMaxLabel, alignNulls, alignNear,
                    alignOffscreen);
        }
    }

    private static boolean alignOnScreen(double[] bounds, int w, int h) {
        return bounds[0] >= 0.0 && bounds[2] <= w
                && bounds[1] >= 0.0 && bounds[3] <= h
                && bounds[4] >= 0.0 && bounds[4] <= w
                && bounds[5] >= 0.0 && bounds[5] <= h;
    }

    private void writeAlign(int w, int h, int count, double maxBox, double maxLabel, int nulls,
                            int near, int offscreen) {
        if (!align || alignWriter == null) {
            return;
        }
        String line = "{\"frame\":" + alignFrame + ",\"view\":" + thirdPersonView()
                + ",\"w\":" + w + ",\"h\":" + h + ",\"count\":" + count
                + ",\"max_box\":" + maxBox + ",\"max_label\":" + maxLabel
                + ",\"nulls\":" + nulls + ",\"near\":" + near
                + ",\"offscreen\":" + offscreen + "}\n";
        try {
            alignWriter.write(line);
            alignWriter.flush();
        } catch (IOException error) {
            align = false;
            try {
                alignWriter.close();
            } catch (IOException ignored) {
                // 诊断已禁用，关闭失败忽略。
                // Diagnostics already disabled; ignore close failure.
            }
            alignWriter = null;
            System.err.println("[Nocturne] world-align disabled: " + error);
        }
    }

    private void drawOres(int w, int h, float fov, double cx, double cy, double cz,
                          float yawNow, float pitchNow) {
        if (lastMarks.isEmpty()) {
            return;
        }
        // VisibleOres exposes marks only through update; re-scan is unnecessary, draw from last list.
        for (VisibleOres.Mark mark : lastMarks) {
            double[] bounds = ReferenceProjection.bounds(w, h, fov, cx, cy, cz,
                    yawNow, pitchNow, mark.x + 0.5, mark.y, mark.z + 0.5, 0.5, 1.0, 8, reference);
            if (bounds == null) {
                continue;
            }
            int[] box = Esp2D.clip(bounds[0], bounds[1], bounds[2], bounds[3], w, h);
            if (box == null) {
                continue;
            }
            outline(box[0], box[1], box[2] - box[0], box[3] - box[1], ORE_COLOR, 230, 1);
            centered(mark.ore.label, (box[0] + box[2]) / 2, box[1] - 2,
                    0xFFFFE0A0, 0.5f, false);
        }
    }

    private final List<VisibleOres.Mark> lastMarks = new ArrayList<>();

    private void drawPreview(int w, int h, float fov, double cx, double cy, double cz,
                             float yawNow, float pitchNow, int fontHeight) {
        Trajectory.Result result = preview.result();
        if (result == null) {
            return;
        }
        List<double[]> path = result.path;
        int lastX = 0;
        int lastY = 0;
        boolean have = false;
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4ub((byte) 0x60, (byte) 0xD8, (byte) 0xFF, (byte) 255);
        glLineWidth(2);
        for (double[] point : path) {
            double[] b = ReferenceProjection.bounds(w, h, fov, cx, cy, cz,
                    yawNow, pitchNow, point[0], point[1], point[2], 0, 0, fontHeight, reference);
            if (b == null) {
                have = false;
                continue;
            }
            int x = (int) Math.round(b[4]);
            int y = (int) Math.round(b[5] + 12 + fontHeight);
            if (have && Math.abs(x - lastX) + Math.abs(y - lastY) > 0) {
                glBegin(org.lwjgl.opengl.GL11.GL_LINES);
                glVertex2i(lastX, lastY);
                glVertex2i(x, y);
                glEnd();
            }
            lastX = x;
            lastY = y;
            have = true;
        }
        double[] endBounds = ReferenceProjection.bounds(w, h, fov, cx, cy, cz,
                yawNow, pitchNow, result.x, result.y, result.z, 0.15, 0.15, fontHeight, reference);
        if (endBounds != null) {
            int[] end = Esp2D.clip(endBounds[0], endBounds[1], endBounds[2], endBounds[3], w, h);
            if (end != null) {
                outline(end[0], end[1], Math.max(2, end[2] - end[0]),
                        Math.max(2, end[3] - end[1]), TRAJ_COLOR, 255, 1);
            }
        }
    }

    private void outline(int x, int y, int w, int h, int color, int alpha, int lineWidth) {
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) alpha);
        glLineWidth(lineWidth);
        glBegin(GL_LINE_LOOP);
        glVertex2i(x, y);
        glVertex2i(x + w, y);
        glVertex2i(x + w, y + h);
        glVertex2i(x, y + h);
        glEnd();
    }

    private void clearSharedTickState() {
        sharedWorld = null;
        sharedPlayer = null;
        sharedCameraEntity = null;
        sharedLastWorld = null;
    }

    private void syncSharedTickState(Object world, Object player)
            throws ReflectiveOperationException {
        sharedWorld = world;
        sharedPlayer = player;
        if (world != sharedLastWorld) {
            sharedLastWorld = world;
            sharedWorldGeneration++;
        }
        Object camera = cameraView.invoke(game);
        if (camera == null) {
            camera = player;
        }
        sharedCameraEntity = camera;
        sharedScanX = current[0].getDouble(camera);
        sharedScanY = current[1].getDouble(camera) + (Float) eyeHeight.invoke(camera);
        sharedScanZ = current[2].getDouble(camera);
    }

    Object sharedWorldObject() {
        return sharedWorld;
    }

    long sharedGeneration() {
        return sharedWorldGeneration;
    }

    double sharedCameraX() {
        return sharedCameraX;
    }

    double sharedCameraY() {
        return sharedCameraY;
    }

    double sharedCameraZ() {
        return sharedCameraZ;
    }

    float sharedViewYaw() {
        return sharedViewYaw;
    }

    float sharedViewPitch() {
        return sharedViewPitch;
    }

    float sharedFov() {
        return sharedFov;
    }

    double sharedScanX() {
        return sharedScanX;
    }

    double sharedScanY() {
        return sharedScanY;
    }

    double sharedScanZ() {
        return sharedScanZ;
    }

    int sharedThirdPersonView() {
        return thirdPersonView();
    }

    Object sharedPlayerObject() {
        return sharedPlayer;
    }

    double sharedPlayerEyeX(float partial) {
        Object p = sharedPlayer;
        if (p == null) {
            return sharedCameraX;
        }
        try {
            return position(p, 0, partial);
        } catch (IllegalAccessException error) {
            return sharedCameraX;
        }
    }

    double sharedPlayerEyeY(float partial) {
        Object p = sharedPlayer;
        if (p == null) {
            return sharedCameraY;
        }
        try {
            return position(p, 1, partial) + (Float) eyeHeight.invoke(p);
        } catch (ReflectiveOperationException error) {
            return sharedCameraY;
        }
    }

    double sharedPlayerEyeZ(float partial) {
        Object p = sharedPlayer;
        if (p == null) {
            return sharedCameraZ;
        }
        try {
            return position(p, 2, partial);
        } catch (IllegalAccessException error) {
            return sharedCameraZ;
        }
    }

    double sharedPlayerX() {
        Object p = sharedPlayer;
        if (p == null) {
            return 0.0;
        }
        try {
            return current[0].getDouble(p);
        } catch (IllegalAccessException error) {
            return 0.0;
        }
    }

    double sharedPlayerY() {
        Object p = sharedPlayer;
        if (p == null) {
            return 0.0;
        }
        try {
            return current[1].getDouble(p);
        } catch (IllegalAccessException error) {
            return 0.0;
        }
    }

    double sharedPlayerZ() {
        Object p = sharedPlayer;
        if (p == null) {
            return 0.0;
        }
        try {
            return current[2].getDouble(p);
        } catch (IllegalAccessException error) {
            return 0.0;
        }
    }

    float sharedPlayerYaw(float partial) {
        Object p = sharedPlayer;
        if (p == null) {
            return sharedViewYaw;
        }
        try {
            return lerpYaw(previousYaw.getFloat(p), yaw.getFloat(p), partial);
        } catch (IllegalAccessException error) {
            return sharedViewYaw;
        }
    }

    float sharedPlayerPitch(float partial) {
        Object p = sharedPlayer;
        if (p == null) {
            return sharedViewPitch;
        }
        try {
            return previousPitch.getFloat(p)
                    + (pitch.getFloat(p) - previousPitch.getFloat(p)) * partial;
        } catch (IllegalAccessException error) {
            return sharedViewPitch;
        }
    }

    Trajectory.Kind sharedHeldKind() {
        return heldThrowable(sharedPlayer);
    }

    List<WorldCapabilities.EntityView> sharedEntities(float partial) {
        List<WorldCapabilities.EntityView> result = new ArrayList<>();
        Object world = sharedWorld;
        Object playerObj = sharedPlayer;
        Object cameraObj = sharedCameraEntity;
        if (world == null) {
            return result;
        }
        try {
            for (Object target : (List<?>) entities.get(world)) {
                if (target == playerObj || target == cameraObj) {
                    continue;
                }
                String label = (String) name.invoke(target);
                if ((label == null || label.isEmpty()) && entityName != null) {
                    label = (String) entityName.invoke(target);
                }
                if (label == null || label.isEmpty()) {
                    label = "Entity";
                }
                boolean fixture = stand.isInstance(target) && NameTagStyle.isFixture(label);
                boolean isLiving = living.isInstance(target);
                if (!fixture && !isLiving) {
                    continue;
                }
                double tx = position(target, 0, partial);
                double ty = position(target, 1, partial);
                double tz = position(target, 2, partial);
                double entityWidth = width.getFloat(target);
                double entityHeight = height.getFloat(target);
                boolean visible = visibility(world, sharedCameraX, sharedCameraY, sharedCameraZ,
                        tx, ty, tz, entityWidth / 2.0, entityHeight)
                        == Esp2D.Visibility.VISIBLE;
                result.add(new WorldCapabilities.EntityView(
                        System.identityHashCode(target), label, isLiving, fixture, false,
                        tx, ty, tz, entityWidth, entityHeight, visible));
            }
        } catch (ReflectiveOperationException error) {
            if (!unavailableLogged) {
                unavailableLogged = true;
                System.err.println("[Nocturne] world render unavailable: " + error);
            }
        }
        return result;
    }

    WorldCapabilities.RayHit sharedRaycast(Object world, double x0, double y0, double z0,
            double x1, double y1, double z1) {
        if (world == null || !rayAvailable) {
            throw new IllegalStateException("raycast unavailable");
        }
        RayHit hit = ray(world, x0, y0, z0, x1, y1, z1);
        if (!rayAvailable) {
            throw new IllegalStateException("raycast unavailable");
        }
        if (hit == null) {
            return null;
        }
        if (blockPosGetX == null || blockPosGetY == null || blockPosGetZ == null) {
            throw new IllegalStateException("raycast block position unavailable");
        }
        int bx = coordinate(hit.pos, blockPosGetX);
        int by = coordinate(hit.pos, blockPosGetY);
        int bz = coordinate(hit.pos, blockPosGetZ);
        double dx = Math.abs(x1 - x0);
        double dy = Math.abs(y1 - y0);
        double dz = Math.abs(z1 - z0);
        double[] distance = {
            Math.abs(hit.x - Math.rint(hit.x)),
            Math.abs(hit.y - Math.rint(hit.y)),
            Math.abs(hit.z - Math.rint(hit.z))
        };
        int best = 0;
        if (distance[1] < distance[best]) {
            best = 1;
        }
        if (distance[2] < distance[best]) {
            best = 2;
        }
        if (distance[best] > 1e-3) {
            if (dy >= dx && dy >= dz) {
                best = 1;
            } else if (dz >= dx) {
                best = 2;
            }
        }
        String axis = best == 0 ? "X" : best == 1 ? "Y" : "Z";
        return new WorldCapabilities.RayHit(bx, by, bz, hit.x, hit.y, hit.z, axis);
    }

    private static int coordinate(Object pos, Method method) {
        try {
            return ((Number) method.invoke(pos)).intValue();
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("raycast block position unavailable", error);
        }
    }

    int sharedBlockId(Object world, int x, int y, int z) {
        return blockIdAt(world, x, y, z);
    }

    boolean sharedIsAir(Object world, int x, int y, int z) {
        return sharedBlockId(world, x, y, z) == 0;
    }

    boolean sharedSolid(Object world, int x, int y, int z) {
        return opaqueAt(world, x, y, z);
    }

    String sharedBlockName(Object world, int x, int y, int z) {
        OreCatalog.Ore ore = OreCatalog.ore(sharedBlockId(world, x, y, z));
        if (ore == null) {
            return "";
        }
        switch (ore) {
            case COAL:
                return "coal_ore";
            case IRON:
                return "iron_ore";
            case GOLD:
                return "gold_ore";
            case DIAMOND:
                return "diamond_ore";
            case REDSTONE:
                return "redstone_ore";
            case LAPIS:
                return "lapis_ore";
            case EMERALD:
                return "emerald_ore";
            case QUARTZ:
                return "nether_quartz_ore";
            default:
                return "";
        }
    }

    void sharedOutline(int x, int y, int w, int h, int color) {
        sharedOutline(x, y, w, h, color, 1);
    }

    void sharedOutline(int x, int y, int w, int h, int color, int lineWidth) {
        int alpha = color == TRAJ_COLOR ? 255 : color == ORE_COLOR ? 230 : ESP_ALPHA;
        outline(x, y, w, h, color, alpha, lineWidth);
    }

    void sharedLine(int x0, int y0, int x1, int y1, int color, int width) {
        if (x0 == x1 && y0 == y1) {
            return;
        }
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) 255);
        glLineWidth(Math.max(1, Math.min(2, width)));
        glBegin(org.lwjgl.opengl.GL11.GL_LINES);
        glVertex2i(x0, y0);
        glVertex2i(x1, y1);
        glEnd();
    }

    void sharedCentered(String text, int x, int y, int color) {
        if (color == 0xFFFFE0A0) {
            centered(text, x, y, color, 0.5f, false);
            return;
        }
        centered(text, x, y, 0xFF000000 | (color & 0xFFFFFF), tagFactor(), true);
    }

    void sharedFill(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        int alpha = (color >>> 24) == 0 ? 255 : (color >>> 24);
        glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) alpha);
        glBegin(org.lwjgl.opengl.GL11.GL_QUADS);
        glVertex2i(x, y);
        glVertex2i(x + w, y);
        glVertex2i(x + w, y + h);
        glVertex2i(x, y + h);
        glEnd();
    }

    int sharedTextWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        try {
            return (Integer) textWidth.invoke(font, text);
        } catch (ReflectiveOperationException error) {
            return text.length() * 6;
        }
    }

    int sharedFontHeight() {
        return Math.max(1, Math.round(16 * tagFactor()));
    }

    private void syncNameTagWorld(Object world, boolean inWorld) {
        if (world != nameTagWorld) {
            nameTagWorld = world;
            nameTagGeneration++;
        }
        nameTagInWorld = inWorld;
    }

    private final class ForgeNameTagAdapter implements NameTagCapabilities.Context,
            NameTagCapabilities.SettingsView, NameTagCapabilities.WorldView,
            NameTagCapabilities.Camera, NameTagCapabilities.Entities,
            NameTagCapabilities.Render, NameTagCapabilities.Runtime,
            NameTagCapabilities.Log {
        @Override
        public NameTagCapabilities.SettingsView settings() {
            return this;
        }

        @Override
        public NameTagCapabilities.WorldView world() {
            return this;
        }

        @Override
        public NameTagCapabilities.Camera camera() {
            return this;
        }

        @Override
        public NameTagCapabilities.Entities entities() {
            return this;
        }

        @Override
        public NameTagCapabilities.Render render() {
            return this;
        }

        @Override
        public NameTagCapabilities.Runtime runtime() {
            return this;
        }

        @Override
        public NameTagCapabilities.Log log() {
            return this;
        }

        @Override
        public boolean namesEnabled() {
            return settings != null && settings.flag("names", false);
        }

        @Override
        public int nameScalePercent() {
            return settings == null ? 100 : settings.nameScale();
        }

        @Override
        public boolean inWorld() {
            return nameTagInWorld;
        }

        @Override
        public long generation() {
            return nameTagGeneration;
        }

        @Override
        public int width() {
            return nameTagWidth;
        }

        @Override
        public int height() {
            return nameTagHeight;
        }

        @Override
        public float fov() {
            return nameTagFov;
        }

        @Override
        public double eyeX() {
            return nameTagCx;
        }

        @Override
        public double eyeY() {
            return nameTagCy;
        }

        @Override
        public double eyeZ() {
            return nameTagCz;
        }

        @Override
        public float viewYaw() {
            return nameTagYaw;
        }

        @Override
        public float viewPitch() {
            return nameTagPitch;
        }

        @Override
        public int baseFontHeight() {
            return 16;
        }

        @Override
        public void forEach(float partial, NameTagCapabilities.EntityVisitor visitor) {
            Object world = nameTagWorld;
            if (world == null) {
                return;
            }
            try {
                for (Object target : (List<?>) entities.get(world)) {
                    String label = (String) name.invoke(target);
                    if ((label == null || label.isEmpty()) && entityName != null) {
                        label = (String) entityName.invoke(target);
                    }
                    if (label == null || label.isEmpty()) {
                        label = "Entity";
                    }
                    boolean livingEntity = living.isInstance(target);
                    boolean fixtureEntity = stand.isInstance(target)
                            && NameTagStyle.isFixture(label);
                    if (!livingEntity && !fixtureEntity) {
                        continue;
                    }
                    boolean self = target == nameTagPlayer || target == nameTagCameraEntity;
                    double tx = position(target, 0, partial);
                    double ty = position(target, 1, partial);
                    double tz = position(target, 2, partial);
                    double entityWidth = width.getFloat(target);
                    double entityHeight = height.getFloat(target);
                    boolean visible = false;
                    if (!self) {
                        visible = visibility(world, nameTagCx, nameTagCy, nameTagCz,
                                tx, ty, tz, entityWidth / 2, entityHeight)
                                == Esp2D.Visibility.VISIBLE;
                    }
                    nameTagEntity.set(label, livingEntity, fixtureEntity, self,
                            tx, ty, tz, entityWidth, entityHeight, visible);
                    visitor.visit(nameTagEntity);
                }
            } catch (ReflectiveOperationException error) {
                disableRay(error);
            }
        }

        @Override
        public void centered(String text, int x, int baseline, int color, float scale) {
            WorldOverlay.this.centered(text, x, baseline,
                    0xFF000000 | (color & 0xffffff), scale, true);
        }

        @Override
        public void report(String id, String token) {
            if (settings != null) {
                settings.runtime(id, token);
            }
        }

        @Override
        public void line(String message) {
            System.out.println(message);
        }
    }

    private static final class ForgeNameTagEntity implements NameTagCapabilities.EntityView {
        private String name = "";
        private boolean living;
        private boolean fixture;
        private boolean self;
        private double x;
        private double y;
        private double z;
        private double width;
        private double height;
        private boolean visible;

        void set(String name, boolean living, boolean fixture, boolean self,
                double x, double y, double z, double width, double height, boolean visible) {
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

        @Override
        public String name() {
            return name;
        }

        @Override
        public boolean living() {
            return living;
        }

        @Override
        public boolean fixture() {
            return fixture;
        }

        @Override
        public boolean self() {
            return self;
        }

        @Override
        public double x() {
            return x;
        }

        @Override
        public double y() {
            return y;
        }

        @Override
        public double z() {
            return z;
        }

        @Override
        public double width() {
            return width;
        }

        @Override
        public double height() {
            return height;
        }

        @Override
        public boolean visible() {
            return visible;
        }
    }

    private void centered(String text, int x, int y, int color, float factor,
                          boolean reportFailure) {
        glEnable(GL_TEXTURE_2D);
        glDisable(GL_BLEND);
        glPushMatrix();
        try {
            glTranslated(x, y - 16 * factor, 0);
            glScaled(2 * factor, 2 * factor, 1);
            int width = (Integer) textWidth.invoke(font, text);
            draw.invoke(font, text, -width / 2, 0, color);
        } catch (ReflectiveOperationException error) {
            // 标签绘制失败上报给设置层，关闭再开启 names 时重置。
            // Report label draw failure; reset when names toggles off and on.
            if (reportFailure && settings != null) {
                settings.labelFailed(true);
            }
            disableRay(error);
        } finally {
            glPopMatrix();
        }
    }
}
