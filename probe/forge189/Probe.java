package nocturne;

import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.util.glu.GLU;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_ALL_ATTRIB_BITS;
import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_LIGHTING;
import static org.lwjgl.opengl.GL11.GL_LINE_LOOP;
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

@Mod(modid = "nocturneprobe", version = "0.1", clientSideOnly = true,
        acceptedMinecraftVersions = "1.8.9")
public final class Probe extends Markers implements ModuleCatalog.HostHooks {
    private Object game;
    private Field world;
    private Field player;
    private Field font;
    private Field entities;
    private Field width;
    private Field height;
    private final Field[] previous = new Field[3];
    private final Field[] current = new Field[3];
    private Method local;
    private Method view;
    private Method visible;
    private Method name;
    private Method draw;
    private Method textWidth;
    private Method fixtureCommand;
    private Class<?> stand;
    private Method bindTexture;
    private Method resetColor;
    private final FloatBuffer viewMatrix = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer projection = BufferUtils.createFloatBuffer(16);
    private final IntBuffer viewport = BufferUtils.createIntBuffer(16);
    private final FloatBuffer screen = BufferUtils.createFloatBuffer(3);
    private boolean held;
    private boolean failNextLabel = "1".equals(System.getenv("NOCTURNE_FAIL_LABEL_ONCE"));
    private boolean fixtureHeld;
    private final boolean traceInput = "1".equals(System.getenv("NOCTURNE_TRACE_INPUT"));
    private int gameClicks;
    private int lastInput = -1;
    private boolean shift;
    private String overlayKey = "RSHIFT";
    private OverlayKey overlayKeyBinding = OverlayKey.parse("RSHIFT");
    private boolean opening;
    private boolean transferred;
    private Field screenOpen;
    private Field pauseOnFocusLoss;
    private Field limitFramerate;
    private Field enableVsync;
    private Field thirdPersonView;
    private Object options;
    private boolean previousPause;
    private boolean previousVsync = true;
    private volatile boolean overlayFpsRelaxed;
    private volatile int previousLimitFramerate = -1;
    private boolean overlayPauseOverridden;
    private boolean overlayMouseReleased;
    private Method releaseMouse;
    private Method grabMouse;
    private Method id;
    private Method eyeHeight;
    private Field yaw;
    private Field previousYaw;
    private Field pitch;
    private Field previousPitch;
    private Method fovMethod;
    private Object entityRenderer;
    private FrameLog frameLog;
    private InventoryBindings inventoryBindings;
    private InventoryRuntime inventoryRuntime;
    private InventoryTickRunner tickRunner;
    private List<InventoryTickRunner.Task> tickTasks;
    private StealerBindings stealerBindings;
    private InvManagerBindings invManagerBindings;
    private StealerPresenter stealerPresenter;
    private InvManagerPresenter invManagerPresenter;
    private StealerOverlay stealerOverlay;
    private InvManagerOverlay invManagerOverlay;
    private HudOverlay hudOverlay;
    private WorldOverlay worldOverlay;
    private ScaffoldOverlay scaffoldOverlay;
    private ForgeModules modules;
    private KillAuraOverlay killAuraOverlay;
    private KillAuraBindings killAuraBindings;
    private KillAuraPresenter killAuraPresenter;
    private Object previousWorld;
    private long worldGeneration;
    private long frameNumber;
    private int renderWidth;
    private int renderHeight;
    private final double[] reference = new double[6];

    public Probe() {
        super(Settings.fromEnvironment());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) throws ReflectiveOperationException, IOException {
        if (settings != null) {
            settings.start();
        }
        Class<?> mc = Class.forName("net.minecraft.client.Minecraft");
        Class<?> entity = Class.forName("net.minecraft.entity.Entity");
        stand = Class.forName("net.minecraft.entity.item.EntityArmorStand");
        game = mc.getMethod("func_71410_x").invoke(null);
        local = mc.getMethod("func_71356_B");
        view = mc.getMethod("func_175606_aa");
        world = mc.getField("field_71441_e");
        screenOpen = mc.getField("field_71462_r");
        options = mc.getField("field_71474_y").get(game);
        pauseOnFocusLoss = options.getClass().getField("field_82881_y");
        limitFramerate = optionalField(options.getClass(), "field_74350_i", "limitFramerate");
        enableVsync = optionalField(options.getClass(), "field_74352_v", "enableVsync");
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                restoreOverlayFramerateFields();
            }
        }, "Nocturne overlay FPS restore"));
        String cameraField = "1".equals(System.getenv("NOCTURNE_MISSING_CAMERA_FIELD"))
                ? "nocturne_missing_camera_field" : "field_74320_O";
        try {
            thirdPersonView = options.getClass().getField(cameraField);
        } catch (NoSuchFieldException unavailable) {
            System.err.println("[Nocturne] Camera view unavailable: " + unavailable.getMessage());
        }
        Object renders = mc.getMethod("func_175598_ae").invoke(game);
        renders.getClass().getMethod("func_178629_b", boolean.class).invoke(renders, true);
        System.out.println("[Nocturne] originalHitBoxes="
                + renders.getClass().getMethod("func_178634_b").invoke(renders));
        releaseMouse = mc.getMethod("func_71364_i");
        grabMouse = mc.getMethod("func_71381_h");
        player = mc.getField("field_71439_g");
        font = mc.getField("field_71466_p");
        entities = world.getType().getField("field_72996_f");
        visible = player.getType().getMethod("func_70685_l", entity);
        fixtureCommand = player.getType().getMethod("func_71165_d", String.class);
        name = entity.getMethod("func_95999_t");
        width = entity.getField("field_70130_N");
        height = entity.getField("field_70131_O");
        String[] last = {"field_70142_S", "field_70137_T", "field_70136_U"};
        String[] now = {"field_70165_t", "field_70163_u", "field_70161_v"};
        for (int i = 0; i < 3; i++) {
            previous[i] = entity.getField(last[i]);
            current[i] = entity.getField(now[i]);
        }
        draw = font.getType().getMethod("func_78276_b", String.class, int.class, int.class, int.class);
        textWidth = font.getType().getMethod("func_78256_a", String.class);
        Class<?> state = Class.forName("net.minecraft.client.renderer.GlStateManager");
        bindTexture = state.getMethod("func_179144_i", int.class);
        resetColor = state.getMethod("func_179117_G");
        yaw = entity.getField("field_70177_z");
        previousYaw = entity.getField("field_70126_B");
        pitch = entity.getField("field_70125_A");
        previousPitch = entity.getField("field_70127_C");
        entityRenderer = mc.getField("field_71460_t").get(game);
        for (Method method : entityRenderer.getClass().getDeclaredMethods()) {
            if (method.getName().equals("func_78481_a")) {
                method.setAccessible(true);
                fovMethod = method;
            }
        }
        if (fovMethod == null) {
            throw new NoSuchMethodException("getFOVModifier");
        }
        id = entity.getMethod("func_110124_au");
        eyeHeight = entity.getMethod("func_70047_e");
        frameLog = FrameLog.open(settings == null || System.getenv("NOCTURNE_FRAMES") != null);
        inventoryBindings = new InventoryBindings(game, world, player, screenOpen, local);
        inventoryRuntime = new InventoryRuntime(inventoryBindings,
                new InventoryCapabilities.Sink() {
                    @Override
                    public void runtime(String id, String token) {
                        if (settings != null) {
                            settings.runtime(id, token);
                        }
                    }

                    @Override
                    public void log(String message) {
                        System.out.println(message);
                    }
                });
        boolean hudProduct = settings != null
                && System.getenv("NOCTURNE_HUD_SCENARIO") == null
                && System.getenv("NOCTURNE_HUD_TARGET") == null;
        if (settings != null || "1".equals(System.getenv("NOCTURNE_HUD"))) {
            hudOverlay = new HudOverlay(game, font.get(game), draw, textWidth, resetColor,
                player, world, local, screenOpen, settings, inventoryRuntime);
            if (!hudProduct) {
                MinecraftForge.EVENT_BUS.register(hudOverlay);
            }
            System.out.println("[Nocturne] hud enabled");
        }
        boolean worldProduct = settings != null
                && !"1".equals(System.getenv("NOCTURNE_WORLD_ALIGN"));
        if (settings != null || "1".equals(System.getenv("NOCTURNE_WORLD"))) {
            worldOverlay = new WorldOverlay(game, font.get(game), draw, textWidth,
                bindTexture, resetColor, world, player, local, screenOpen, settings);
            if (!worldProduct) {
                MinecraftForge.EVENT_BUS.register(worldOverlay);
            }
            System.out.println("[Nocturne] world overlay registered");
        }
        if (KillAuraBindings.productMode(settings != null, System.getenv())) {
            killAuraBindings = new KillAuraBindings(game, world, player, screenOpen,
                    settings, local);
            killAuraPresenter = new KillAuraPresenter(killAuraBindings);
            System.out.println("[Nocturne] killaura registered");
        } else if (settings != null || "1".equals(System.getenv("NOCTURNE_KILLAURA"))) {
            killAuraOverlay = new KillAuraOverlay(game, world, player, screenOpen, settings, local);
            MinecraftForge.EVENT_BUS.register(killAuraOverlay);
            System.out.println("[Nocturne] killaura registered");
        }
        if (settings != null) {
            scaffoldOverlay = new ScaffoldOverlay(game, world, player, screenOpen, settings, local);
            System.out.println("[Nocturne] scaffold registered");
        } else if ("1".equals(System.getenv("NOCTURNE_SCAFFOLD"))) {
            MinecraftForge.EVENT_BUS.register(new ScaffoldOverlay(game, world, player, screenOpen, settings, local));
            System.out.println("[Nocturne] scaffold registered");
        }
        if (settings != null) {
            stealerBindings = new StealerBindings(game, settings, inventoryRuntime);
            stealerPresenter = new StealerPresenter(stealerBindings,
                    new StealerCapabilities.RuntimeBridge() {
                        @Override
                        public long generation() {
                            return inventoryRuntime.generation();
                        }

                        @Override
                        public boolean pendingConfirmation() {
                            return inventoryRuntime.pendingConfirmation();
                        }

                        @Override
                        public boolean take(int slot, long expectedGeneration) {
                            return inventoryRuntime.submit(InventoryRuntime.Owner.STEALER,
                                    expectedGeneration, InventoryRuntime.WriteAction.TAKE,
                                    slot, 0, 0) == InventoryRuntime.WriteResult.ACCEPTED;
                        }

                        @Override
                        public boolean close(long expectedGeneration) {
                            return inventoryRuntime.submit(InventoryRuntime.Owner.STEALER,
                                    expectedGeneration, InventoryRuntime.WriteAction.CLOSE,
                                    -1, 0, 0) == InventoryRuntime.WriteResult.ACCEPTED;
                        }

                        @Override
                        public void state(String token) {
                            inventoryRuntime.reportModuleToken(
                                    InventoryRuntime.Module.STEALER, token);
                        }
                    });
            inventoryRuntime.registerReset(InventoryRuntime.Module.STEALER,
                    stealerPresenter::resetAfterFault);
            System.out.println("[Nocturne] stealer registered");
            invManagerBindings = new InvManagerBindings(game, settings, inventoryRuntime);
            invManagerPresenter = new InvManagerPresenter(invManagerBindings,
                    new InvManagerCapabilities.RuntimeBridge() {
                        @Override
                        public long generation() {
                            return inventoryRuntime.generation();
                        }

                        @Override
                        public boolean pendingConfirmation() {
                            return inventoryRuntime.pendingConfirmation();
                        }

                        @Override
                        public boolean click(int slot, int button, int mode,
                                long expectedGeneration) {
                            return inventoryRuntime.submit(InventoryRuntime.Owner.INV_MANAGER,
                                    expectedGeneration, InventoryRuntime.WriteAction.CLICK,
                                    slot, button, mode) == InventoryRuntime.WriteResult.ACCEPTED;
                        }

                        @Override
                        public boolean click(int slot, int button, int mode,
                                long expectedGeneration,
                                nocturne.player.InvManager.Stack[] expectedPlayer) {
                            return inventoryRuntime.submit(InventoryRuntime.Owner.INV_MANAGER,
                                    expectedGeneration, InventoryRuntime.WriteAction.CLICK,
                                    slot, button, mode, expectedPlayer)
                                    == InventoryRuntime.WriteResult.ACCEPTED;
                        }

                        @Override
                        public void state(String token) {
                            inventoryRuntime.reportModuleToken(
                                    InventoryRuntime.Module.INV_MANAGER, token);
                        }
                    });
            inventoryRuntime.registerReset(InventoryRuntime.Module.INV_MANAGER,
                    invManagerPresenter::resetAfterFault);
            System.out.println("[Nocturne] invmanager registered");
        } else {
            if ("1".equals(System.getenv("NOCTURNE_STEALER"))) {
                stealerOverlay = new StealerOverlay(inventoryRuntime, settings);
                inventoryRuntime.registerReset(InventoryRuntime.Module.STEALER,
                        stealerOverlay::resetAfterFault);
                System.out.println("[Nocturne] stealer registered");
            }
            if ("1".equals(System.getenv("NOCTURNE_INVMANAGER"))) {
                invManagerOverlay = new InvManagerOverlay(inventoryRuntime, settings);
                inventoryRuntime.registerReset(InventoryRuntime.Module.INV_MANAGER,
                        invManagerOverlay::resetAfterFault);
                System.out.println("[Nocturne] invmanager registered");
            }
        }
        if (settings != null) {
            modules = new ForgeModules(this, game, world, local, inventoryRuntime,
                    hudProduct ? hudOverlay : null,
                    worldProduct ? worldOverlay : null,
                    killAuraBindings, killAuraPresenter,
                    scaffoldOverlay, stealerPresenter, invManagerPresenter);
        }
        tickRunner = new InventoryTickRunner(inventoryRuntime);
        List<InventoryTickRunner.Task> tasks = new ArrayList<InventoryTickRunner.Task>();
        if (modules != null) {
            tasks.add(InventoryTickRunner.Task.guarded("modules", modules::tickStart));
        } else {
            if (killAuraPresenter != null) {
                tasks.add(InventoryTickRunner.Task.guarded("killAura", killAuraPresenter::tick));
            }
            if (stealerPresenter != null) {
                tasks.add(InventoryTickRunner.Task.isolated(InventoryRuntime.Module.STEALER,
                        stealerPresenter::tick, stealerPresenter::resetAfterFault));
            } else if (stealerOverlay != null) {
                tasks.add(InventoryTickRunner.Task.isolated(InventoryRuntime.Module.STEALER,
                        stealerOverlay::tickRuntime, stealerOverlay::resetAfterFault));
            }
            if (invManagerPresenter != null) {
                tasks.add(InventoryTickRunner.Task.isolated(InventoryRuntime.Module.INV_MANAGER,
                        invManagerPresenter::tick, invManagerPresenter::resetAfterFault));
            } else if (invManagerOverlay != null) {
                tasks.add(InventoryTickRunner.Task.isolated(InventoryRuntime.Module.INV_MANAGER,
                        invManagerOverlay::tickRuntime, invManagerOverlay::resetAfterFault));
            }
        }
        tickTasks = tasks;
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void inventoryFrame(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || tickRunner == null) {
            return;
        }
        if (modules != null) {
            modules.setStartEvent(event);
        }
        try {
            tickRunner.tick(inventoryBindings, tickTasks, this::tickOverlayFocus);
        } finally {
            if (modules != null) {
                modules.clearStartEvent();
            }
        }
    }

    private double position(Object e, int axis, float t) throws IllegalAccessException {
        double start = previous[axis].getDouble(e);
        return start + (current[axis].getDouble(e) - start) * t;
    }

    // 仅统计游戏实际收到的按下事件，不把面板点击算进去。
    // Count presses delivered to Forge, not clicks observed by the panel.
    @SubscribeEvent
    public void mouse(MouseEvent event) {
        if (traceInput && event.button >= 0 && event.buttonstate) {
            gameClicks++;
            System.out.println("[Nocturne] press " + event.button + " total=" + gameClicks);
        }
    }

    // 在 tick START 最早阶段消费/清理设置，供本 tick 所有 overlay 读取一致状态。
    // Consume/clear settings at tick START before overlays read consistent state this tick.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void settingsTick(TickEvent.ClientTickEvent event) throws ReflectiveOperationException {
        if (event.phase != TickEvent.Phase.START || settings == null) {
            return;
        }
        boolean inWorld = world.get(game) != null;
        boolean singleplayer = inWorld && (Boolean) local.invoke(game);
        if (!singleplayer) {
            settings.leaveWorld(inWorld ? Settings.WorldState.UNSUPPORTED : Settings.WorldState.NOT_READY);
        } else {
            settings.apply();
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (modules != null) {
            try {
                modules.tickEnd(event);
            } catch (RuntimeException error) {
                releaseOverlayOnFault(error);
            }
        }
        try {
            if (world.get(game) == null) {
                previousWorld = null;
            }
            boolean fixtureDown = Keyboard.isKeyDown(Keyboard.KEY_F8)
                    && (settings == null || "1".equals(System.getenv("NOCTURNE_FIXTURE")));
            if (fixtureDown && !fixtureHeld && world.get(game) != null) {
                fixtureCommand.invoke(player.get(game), "/tp @p 0.5 4 0.5 0 0");
                System.out.println("[Nocturne] Fixture reset requested");
            }
            fixtureHeld = fixtureDown;
        } catch (ReflectiveOperationException | RuntimeException error) {
            fixtureHeld = false;
            releaseOverlayOnFault(error);
        }
    }

    private void tickOverlayFocus() {
        if (settings == null) {
            return;
        }
        try {
            tickOverlayFocusChecked();
        } catch (ReflectiveOperationException | RuntimeException error) {
            releaseOverlayOnFault(error);
        }
    }

    private void tickOverlayFocusChecked() throws ReflectiveOperationException {
        boolean inWorld = world.get(game) != null;
        boolean singleplayer = inWorld && Boolean.TRUE.equals(local.invoke(game));
        if (!singleplayer) {
            previousWorld = null;
        }
        String requested = settings.overlayKey();
        if (!requested.equals(overlayKey)) {
            overlayKey = requested;
            overlayKeyBinding = OverlayKey.parse(requested);
        }
        boolean focus = Display.isActive();
        boolean down = overlayDown(overlayKeyBinding);
        boolean eligible = singleplayer && screenOpen.get(game) == null;
        if (opening && !focus) {
            transferred = true;
        }
        if (opening && (!eligible || (focus && (!down || transferred)))) {
            settings.overlay(false);
            if (overlayPauseOverridden) {
                pauseOnFocusLoss.setBoolean(options, previousPause);
                overlayPauseOverridden = false;
            }
            restoreOverlayFramerate();
            if (focus && eligible) {
                grabMouse.invoke(game);
            }
            overlayMouseReleased = false;
            opening = false;
            transferred = false;
        } else if (!opening && focus && eligible && down && !shift) {
            releaseMouse.invoke(game);
            overlayMouseReleased = true;
            previousPause = pauseOnFocusLoss.getBoolean(options);
            overlayPauseOverridden = true;
            pauseOnFocusLoss.setBoolean(options, false);
            relaxOverlayFramerate();
            settings.overlay(true);
            opening = true;
        }
        shift = down;
        if (traceInput) {
            boolean grabbed = Mouse.isGrabbed();
            int state = (focus ? 1 : 0) | (down ? 2 : 0) | (opening ? 4 : 0)
                    | (grabbed ? 8 : 0) | (eligible ? 16 : 0);
            if (state != lastInput) {
                lastInput = state;
                System.out.println("[Nocturne] input " + System.nanoTime() + " focus=" + focus
                        + " shift=" + down + " overlay=" + opening + " grabbed=" + grabbed
                        + " eligible=" + eligible + " clicks=" + gameClicks);
            }
        }
    }

    private void releaseOverlayOnFault(Throwable error) {
        boolean active = opening || overlayPauseOverridden || overlayMouseReleased
                || overlayFpsRelaxed;
        if (active && settings != null) {
            try {
                settings.overlay(false);
            } catch (RuntimeException ignored) {
                // Keep restoring focus even if the hold marker write fails.
            }
        }
        if (overlayPauseOverridden) {
            try {
                pauseOnFocusLoss.setBoolean(options, previousPause);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Focus restore failure must not mask the original tick fault.
            }
            overlayPauseOverridden = false;
        }
        restoreOverlayFramerate();
        if (overlayMouseReleased) {
            boolean focus = Display.isActive();
            boolean eligible = false;
            try {
                Object level = world.get(game);
                eligible = level != null && Boolean.TRUE.equals(local.invoke(game))
                        && screenOpen.get(game) == null;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                eligible = false;
            }
            if (focus && eligible) {
                try {
                    grabMouse.invoke(game);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // Mouse restore failure must not mask the original tick fault.
                }
            }
            overlayMouseReleased = false;
        }
        opening = false;
        transferred = false;
        shift = false;
        System.err.println("[Nocturne] probe tick fault: " + error);
    }

    @SubscribeEvent
    public void renderHud(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || modules == null) {
            return;
        }
        modules.renderHud(event);
    }

    @SubscribeEvent
    public void livingName(RenderLivingEvent.Specials.Pre event) {
        if (modules == null || event == null) {
            return;
        }
        try {
            modules.renderLiving(event);
        } catch (RuntimeException error) {
            releaseOverlayOnFault(error);
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent frame) throws ReflectiveOperationException {
        Object level = world.get(game);
        Object camera = player.get(game);
        if (level == null || camera == null || !(Boolean) local.invoke(game)) {
            if (settings != null) {
                settings.discardLatency();
            }
            return;
        }
        if (view.invoke(game) != camera) {
            renderWidth = Display.getWidth();
            renderHeight = Display.getHeight();
            if (modules != null) {
                modules.renderWorldOnly(frame);
            }
            if (settings != null) {
                settings.discardLatency();
            }
            return;
        }
        boolean down = Keyboard.isKeyDown(Keyboard.KEY_N);
        if (down && !held) {
            toggleNames();
        }
        held = down;
        glGetInteger(GL_VIEWPORT, viewport);
        int w = viewport.get(2);
        int h = viewport.get(3);
        if (w <= 0 || h <= 0) {
            return;
        }
        renderWidth = w;
        renderHeight = h;
        begin(w, h);
        glGetFloat(GL_MODELVIEW_MATRIX, viewMatrix);
        glGetFloat(GL_PROJECTION_MATRIX, projection);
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
            float t = frame.partialTicks;
            double cx = position(camera, 0, t);
            double baseY = position(camera, 1, t);
            double cz = position(camera, 2, t);
            double cy = baseY + (Float) eyeHeight.invoke(camera);
            float y = lerpYaw(previousYaw.getFloat(camera), yaw.getFloat(camera), t);
            float p = previousPitch.getFloat(camera)
                    + (pitch.getFloat(camera) - previousPitch.getFloat(camera)) * t;
            if (level != previousWorld) {
                previousWorld = level;
                worldGeneration++;
            }
            float actualFov = fovMethod.getParameterCount() == 2
                    ? (Float) fovMethod.invoke(entityRenderer, t, true)
                    : (Float) fovMethod.invoke(entityRenderer, t);
            frameLog.begin(worldGeneration, ++frameNumber, w, h, actualFov, t, cx, cy, cz, y, p,
                    probe.config.CameraView.fromHost(thirdPersonView == null ? null : thirdPersonView.get(options)));
            if (settings == null) {
                boolean first = true;
                for (Object target : (List<?>) entities.get(level)) {
                    if (!stand.isInstance(target)) {
                        continue;
                    }
                    String label = (String) name.invoke(target);
                    if (!fixture(label)) {
                        continue;
                    }
                    boolean canSee = (Boolean) visible.invoke(camera, target);
                    double tx = position(target, 0, t);
                    double ty = position(target, 1, t);
                    double tz = position(target, 2, t);
                    double radius = width.getFloat(target) / 2;
                    double size = height.getFloat(target);
                    double[] measured = canSee
                            ? draw(label, tx - cx, ty - baseY, tz - cz, radius, size) : null;
                    double[] truth = ReferenceProjection.boundsMatrix(w, h, projection, viewMatrix,
                            tx - cx, ty - baseY, tz - cz, radius, size, fontHeight(), reference);
                    frameLog.target(first, id.invoke(target).toString(), label, canSee, measured, truth);
                    first = false;
                }
            }
            if (modules != null) {
                modules.renderWorld(frame, w, h, t, actualFov, cx, cy, cz, y, p);
            }
            if (killAuraOverlay != null) {
                killAuraOverlay.renderEsp(camera, w, h, viewMatrix, projection);
            }
            frameLog.commit();
            if (settings != null) {
                settings.logLatency(System.currentTimeMillis());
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
    }

    void project(double x, double y, double z) {
        if (!GLU.gluProject((float) x, (float) y, (float) z,
                viewMatrix, projection, viewport, screen)) {
            projected(0, 0, Double.NaN);
            return;
        }
        projected(2 * (screen.get(0) - viewport.get(0)) / viewport.get(2) - 1,
                2 * (screen.get(1) - viewport.get(1)) / viewport.get(3) - 1,
                2 * screen.get(2) - 1);
    }

    void outline(int x, int y, int w, int h, int color) {
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) 76);
        glLineWidth(2);
        glBegin(GL_LINE_LOOP);
        glVertex2i(x, y);
        glVertex2i(x + w, y);
        glVertex2i(x + w, y + h);
        glVertex2i(x, y + h);
        glEnd();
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

    // 1.8.9 没有按焦点限制帧率的 Minecraft 逻辑；失焦时仅 pauseOnLostFocus 会打开暂停菜单。
    // overlay 期间临时取消 vsync/帧率上限，避免失焦窗口的合成器/交换节流拖慢测量，关闭时恢复。
    // 1.8.9 has no focus-based FPS cap in Minecraft; lost focus only opens the pause menu via
    // pauseOnLostFocus. Temporarily lift vsync/framerate cap while overlay is open to avoid
    // unfocused-window compositor/swap throttling, restoring the original values on close.
    private void relaxOverlayFramerate() {
        if (overlayFpsRelaxed) {
            return;
        }
        try {
            int limit = limitFramerate == null ? -1 : limitFramerate.getInt(options);
            boolean vsync = enableVsync == null || enableVsync.getBoolean(options);
            previousLimitFramerate = limit;
            previousVsync = vsync;
            overlayFpsRelaxed = true;
            if (limitFramerate != null) {
                limitFramerate.setInt(options, 260);
            }
            Display.setVSyncEnabled(false);
            System.out.println("[Nocturne] overlay fps relaxed limit=" + limit
                    + "->260 vsync=" + vsync + "->false");
        } catch (ReflectiveOperationException | RuntimeException error) {
            restoreOverlayFramerate();
            System.err.println("[Nocturne] overlay fps relaxation unavailable: " + error);
        }
    }

    private void restoreOverlayFramerate() {
        if (!overlayFpsRelaxed) {
            return;
        }
        restoreOverlayFramerateFields();
        try {
            Display.setVSyncEnabled(previousVsync);
        } catch (RuntimeException error) {
            System.err.println("[Nocturne] overlay vsync restore unavailable: " + error);
        }
        overlayFpsRelaxed = false;
    }

    private void restoreOverlayFramerateFields() {
        if (!overlayFpsRelaxed) {
            return;
        }
        try {
            if (limitFramerate != null && previousLimitFramerate >= 0) {
                limitFramerate.setInt(options, previousLimitFramerate);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // 退出/关闭阶段的字段恢复失败不覆盖主流程。
            // Field restoration failure during shutdown/close must not mask the main flow.
        }
    }

    private static Field optionalField(Class<?> type, String... names) {
        for (String name : names) {
            try {
                return type.getField(name);
            } catch (NoSuchFieldException | SecurityException ignored) {
                // 尝试下一个 SRG/反混淆名称。
                // Try the next SRG/deobfuscated name.
            }
        }
        return null;
    }

    private static boolean overlayDown(OverlayKey binding) {
        int code = overlayKeyCode(binding.key());
        boolean keyDown = Keyboard.isKeyDown(code);
        boolean ctrl = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)
                || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
        boolean shiftDown = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)
                || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        boolean alt = Keyboard.isKeyDown(Keyboard.KEY_LMENU)
                || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
        return binding.matches(keyDown, ctrl, shiftDown, alt);
    }

    private static int overlayKeyCode(String token) {
        if ("RSHIFT".equals(token)) return Keyboard.KEY_RSHIFT;
        String name = token;
        if ("Space".equals(token)) name = "SPACE";
        else if ("Enter".equals(token)) name = "RETURN";
        else if ("Escape".equals(token)) name = "ESCAPE";
        else if ("Backspace".equals(token)) name = "BACK";
        else if ("PageUp".equals(token)) name = "PRIOR";
        else if ("PageDown".equals(token)) name = "NEXT";
        else if ("ArrowLeft".equals(token)) name = "LEFT";
        else if ("ArrowRight".equals(token)) name = "RIGHT";
        else if ("ArrowUp".equals(token)) name = "UP";
        else if ("ArrowDown".equals(token)) name = "DOWN";
        int code = Keyboard.getKeyIndex(name);
        return code == Keyboard.KEY_NONE ? Keyboard.KEY_RSHIFT : code;
    }

    @Override
    public int renderWidth() {
        return renderWidth;
    }

    @Override
    public int renderHeight() {
        return renderHeight;
    }

    @Override
    public long generation() {
        return worldGeneration;
    }

    @Override
    public boolean inWorld() {
        try {
            return world.get(game) != null && player.get(game) != null
                    && Boolean.TRUE.equals(local.invoke(game));
        } catch (ReflectiveOperationException error) {
            return false;
        }
    }

    @Override
    public void moduleFault(String id, String reason, boolean retryNextTick) {
        String message = "[Nocturne] " + id + " module fault: " + reason
                + (retryNextTick ? " (retry next tick)" : "");
        if (inventoryRuntime != null) {
            inventoryRuntime.logLine(message);
        } else {
            System.out.println(message);
        }
    }

    private float nameScaleFactor() {
        return (settings == null ? 100 : settings.nameScale()) / 100f;
    }

    int fontHeight() {
        return Math.max(1, Math.round(16 * nameScaleFactor()));
    }

    void centered(String label, int x, int y, int color) {
        if (failNextLabel) {
            failNextLabel = false;
            throw new IllegalStateException("Injected label fault (offline probe)");
        }
        glEnable(GL_TEXTURE_2D);
        glDisable(GL_BLEND);
        float factor = nameScaleFactor();
        glPushMatrix();
        try {
            glTranslated(x, y - 16 * factor, 0);
            glScaled(2 * factor, 2 * factor, 1);
            Object renderer = font.get(game);
            draw.invoke(renderer, label, -(Integer) textWidth.invoke(renderer, label) / 2, 0, color);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot draw label", e);
        } finally {
            glPopMatrix();
        }
    }
}
