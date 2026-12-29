package nocturne;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Forge 1.8.9 product-module event adapter over ModuleCatalog/ModuleRuntime.
 * Probe translates events/camera frames into this class; the shared catalog owns
 * standard module IDs, requirements, phases, order, lifecycle and fault isolation.
 */
final class ForgeModules {
    static final String ID_HUD = ModuleCatalog.ID_HUD;
    static final String ID_WORLD = ModuleCatalog.ID_WORLD;
    static final String ID_NAMES = ModuleCatalog.ID_NAMES;
    static final String ID_KILLAURA = ModuleCatalog.ID_KILL_AURA;
    static final String ID_SCAFFOLD = ModuleCatalog.ID_SCAFFOLD;
    static final String ID_STEALER = ModuleCatalog.ID_STEALER;
    static final String ID_INVMANAGER = ModuleCatalog.ID_INV_MANAGER;

    private final Object game;
    private final Field worldField;
    private final Method local;
    private final InventoryRuntime inventoryRuntime;
    private final HudOverlay hud;
    private final WorldOverlay world;
    private final ScaffoldOverlay scaffold;
    private final KillAuraBindings killAuraBindings;
    private final KillAuraPresenter killAura;
    private final StealerPresenter stealer;
    private final InvManagerPresenter invManager;
    private final ModuleRuntime runtime;
    private final Map<String, String> loggedFaults = new HashMap<String, String>();
    private TickEvent.ClientTickEvent pendingStart;
    private Object runtimeWorld;
    private boolean leavingWorld;
    private boolean switchingWorld;
    private ModuleCatalog.Invocation invocation;
    private int frameWidth;
    private int frameHeight;
    private float framePartial;
    private float frameFov;
    private double frameEyeX;
    private double frameEyeY;
    private double frameEyeZ;
    private float frameYaw;
    private float framePitch;

    ForgeModules(ModuleCatalog.HostHooks hooks, Object game, Field worldField, Method local,
            InventoryRuntime inventoryRuntime, HudOverlay hud, WorldOverlay world,
            KillAuraBindings killAuraBindings, KillAuraPresenter killAura,
            ScaffoldOverlay scaffold, StealerPresenter stealer,
            InvManagerPresenter invManager) {
        if (hooks == null) {
            throw new IllegalArgumentException("host hooks");
        }
        this.game = game;
        this.worldField = worldField;
        this.local = local;
        this.inventoryRuntime = inventoryRuntime;
        this.hud = hud;
        this.world = world;
        this.scaffold = scaffold;
        this.killAuraBindings = killAuraBindings;
        this.killAura = killAura;
        this.stealer = stealer;
        this.invManager = invManager;
        if (world != null) {
            // Catalog names module owns product name-tag rendering; keep world ESP/traj/ore.
            world.setExternalNames(true);
        }

        ModuleRuntime.Capabilities capabilities = new ModuleRuntime.Capabilities();
        if (inventoryRuntime != null) {
            capabilities.register(ModuleCatalog.CAP_INVENTORY, inventoryRuntime);
        }
        if (hud != null) {
            capabilities.register(ModuleCatalog.CAP_HUD, new ForgeHudActions());
        }
        if (world != null) {
            capabilities.register(ModuleCatalog.CAP_WORLD, new ForgeWorldActions());
            capabilities.register(ModuleCatalog.CAP_NAMES, new ForgeNamesActions());
        }
        if (killAuraBindings != null && killAura != null) {
            capabilities.register(ModuleCatalog.CAP_KILL_AURA, new ForgeKillAuraActions());
        }
        if (scaffold != null) {
            capabilities.register(ModuleCatalog.CAP_SCAFFOLD, new ForgeScaffoldActions());
        }
        if (stealer != null) {
            capabilities.register(ModuleCatalog.CAP_STEALER, new ForgeStealerActions());
        }
        if (invManager != null) {
            capabilities.register(ModuleCatalog.CAP_INV_MANAGER, new ForgeInvManagerActions());
        }
        runtime = ModuleCatalog.create(capabilities, hooks);
    }

    ModuleCatalog.Invocation invocation() {
        return invocation;
    }

    void setStartEvent(TickEvent.ClientTickEvent event) {
        pendingStart = event;
    }

    /** Called inside InventoryTickRunner after observe and before commit/focus. */
    void tickStart() {
        if (pendingStart == null) {
            return;
        }
        TickEvent.ClientTickEvent event = pendingStart;
        pendingStart = null;
        invocation = new ModuleCatalog.Invocation(ModuleCatalog.Stage.TICK_START, event,
                frameWidth, frameHeight, framePartial);
        Object world = currentWorld();
        boolean singleplayer = world != null && singleplayer();
        if (singleplayer) {
            if (!runtime.worldActive() || world != runtimeWorld) {
                leavingWorld = false;
                switchingWorld = runtime.worldActive();
                runtime.enterWorld();
                switchingWorld = false;
                runtimeWorld = world;
            }
        } else if (runtime.worldActive()) {
            leavingWorld = true;
            runtime.leaveWorld();
            leavingWorld = false;
            runtimeWorld = null;
        }
        if (runtime.worldActive()) {
            recoverInventoryModules();
            recoverTransientModules();
            invocation = new ModuleCatalog.Invocation(ModuleCatalog.Stage.TICK_START, event,
                    frameWidth, frameHeight, framePartial);
            runtime.tick();
        }
    }

    void tickEnd(TickEvent.ClientTickEvent event) {
        if (event == null || !runtime.worldActive()) {
            return;
        }
        invocation = new ModuleCatalog.Invocation(ModuleCatalog.Stage.TICK_END, event,
                frameWidth, frameHeight, framePartial);
        runtime.tick();
    }

    void renderWorld(RenderWorldLastEvent event, int width, int height, float partial,
            float fov, double eyeX, double eyeY, double eyeZ, float yaw, float pitch) {
        if (!runtime.worldActive()) {
            return;
        }
        frameWidth = width;
        frameHeight = height;
        framePartial = partial;
        frameFov = fov;
        frameEyeX = eyeX;
        frameEyeY = eyeY;
        frameEyeZ = eyeZ;
        frameYaw = yaw;
        framePitch = pitch;
        invocation = new ModuleCatalog.Invocation(ModuleCatalog.Stage.RENDER_WORLD, event,
                width, height, partial);
        runtime.render(partial);
    }

    /** Renders only world/name-tag modules for a non-player camera frame. */
    void renderWorldOnly(RenderWorldLastEvent event) {
        if (world == null || event == null || !runtime.worldActive()) {
            return;
        }
        invocation = new ModuleCatalog.Invocation(ModuleCatalog.Stage.RENDER_WORLD_ONLY,
                event, 0, 0, event.partialTicks);
        runtime.render(event.partialTicks);
    }

    void renderHud(RenderGameOverlayEvent.Post event) {
        if (hud == null || event == null || !runtime.worldActive()) {
            return;
        }
        invocation = new ModuleCatalog.Invocation(ModuleCatalog.Stage.RENDER_OVERLAY,
                event, 0, 0, 0.0f);
        runtime.render(0.0f);
    }

    void renderLiving(RenderLivingEvent.Specials.Pre event) {
        if (world == null || event == null || !runtime.worldActive()) {
            return;
        }
        invocation = new ModuleCatalog.Invocation(ModuleCatalog.Stage.RENDER_LIVING,
                event, frameWidth, frameHeight, 0.0f);
        runtime.render(0.0f);
    }

    void serverTick(TickEvent.ServerTickEvent event) {
        if (world == null || event == null) {
            return;
        }
        if (!runtime.worldActive()) {
            serverTickDirect(event);
            return;
        }
        invocation = new ModuleCatalog.Invocation(ModuleCatalog.Stage.SERVER_TICK,
                event, frameWidth, frameHeight, framePartial);
        runtime.tick();
    }

    private void serverTickDirect(TickEvent.ServerTickEvent event) {
        try {
            world.serverTick(event);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("world server tick failed", error);
        }
    }

    private void recoverInventoryModules() {
        if (inventoryRuntime == null) {
            return;
        }
        recoverInventory(ID_STEALER, InventoryRuntime.Module.STEALER);
        recoverInventory(ID_INVMANAGER, InventoryRuntime.Module.INV_MANAGER);
    }

    private void recoverInventory(String id, InventoryRuntime.Module module) {
        if (!inventoryRuntime.isFaulted(module)
                && runtime.status(id).state == ModuleRuntime.State.FAILED) {
            runtime.recover(id);
        }
    }

    private void recoverTransientModules() {
        recoverTransient(ID_HUD);
        recoverTransient(ID_WORLD);
        recoverTransient(ID_NAMES);
        recoverTransient(ID_KILLAURA);
        recoverTransient(ID_SCAFFOLD);
    }

    private void recoverTransient(String id) {
        ModuleRuntime.Status status = runtime.status(id);
        if (status.state == ModuleRuntime.State.FAILED) {
            String previous = loggedFaults.get(id);
            if (status.reason == null ? previous != null
                    : !status.reason.equals(previous)) {
                loggedFaults.put(id, status.reason);
                log("[Nocturne] " + id + " module fault: " + status.reason
                        + " (retry next tick)");
            }
            recoverFailed(runtime, id);
        } else if (status.state == ModuleRuntime.State.ENABLED) {
            loggedFaults.remove(id);
        }
    }

    static String recoverFailed(ModuleRuntime runtime, String id) {
        ModuleRuntime.Status status = runtime.status(id);
        if (status == null || status.state != ModuleRuntime.State.FAILED) {
            return null;
        }
        runtime.recover(id);
        return status.reason;
    }

    private void log(String message) {
        if (inventoryRuntime != null) {
            inventoryRuntime.logLine(message);
        } else {
            System.out.println(message);
        }
    }

    private Object currentWorld() {
        try {
            return worldField.get(game);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("world lookup failed", error);
        }
    }

    private boolean singleplayer() {
        try {
            return Boolean.TRUE.equals(local.invoke(game));
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("singleplayer lookup failed", error);
        }
    }

    private void tickHud(TickEvent.ClientTickEvent event) {
        try {
            hud.tick(event);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("hud tick failed", error);
        }
    }

    private void tickScaffold(TickEvent.ClientTickEvent event) {
        try {
            scaffold.tick(event);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("scaffold tick failed", error);
        }
    }

    private final class ForgeWorldActions implements ModuleCatalog.WorldActions {
        @Override
        public void tick() {
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_END) {
                world.tick((TickEvent.ClientTickEvent) current.event);
            }
        }

        @Override
        public void render(int width, int height, float partialTicks) {
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_WORLD
                    || current.stage == ModuleCatalog.Stage.RENDER_WORLD_ONLY) {
                world.render((RenderWorldLastEvent) current.event);
            }
        }

        @Override
        public void livingName(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_LIVING) {
                world.livingName((RenderLivingEvent.Specials.Pre) current.event);
            }
        }

        @Override
        public void serverTick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.SERVER_TICK) {
                serverTickDirect((TickEvent.ServerTickEvent) current.event);
            }
        }

        @Override
        public void leaveWorld() {
            if (leavingWorld) {
                world.tick(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
            }
        }
    }

    private final class ForgeNamesActions implements ModuleCatalog.NamesActions {
        @Override
        public void render(float partialTicks) {
            world.renderNames(partialTicks);
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_WORLD
                    || current.stage == ModuleCatalog.Stage.RENDER_WORLD_ONLY) {
                world.renderNames(current.partialTicks);
            }
        }

        @Override
        public void clear(long generation) {
            if (!leavingWorld && !switchingWorld) {
                world.clearNames();
            }
        }
    }

    private final class ForgeKillAuraActions implements ModuleCatalog.KillAuraActions {
        @Override
        public void tick() {
            if (leavingWorld) {
                killAura.tick();
            }
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_START) {
                killAura.tick();
            }
        }

        @Override
        public void renderEsp() {
        }

        @Override
        public void renderEsp(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_WORLD) {
                killAuraBindings.setFrameCamera(frameWidth, frameHeight, framePartial,
                        frameFov, frameEyeX, frameEyeY, frameEyeZ, frameYaw, framePitch);
                killAura.renderEsp();
            }
        }
    }

    private final class ForgeHudActions implements ModuleCatalog.HudActions {
        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_END) {
                tickHud((TickEvent.ClientTickEvent) current.event);
            }
        }

        @Override
        public void render(int width, int height) {
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_OVERLAY) {
                hud.render((RenderGameOverlayEvent.Post) current.event);
            }
        }

        @Override
        public void leaveWorld() {
            if (leavingWorld) {
                tickHud(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
            }
        }
    }

    private final class ForgeScaffoldActions implements ModuleCatalog.ScaffoldActions {
        @Override
        public void tick() {
            if (leavingWorld) {
                tickScaffold(new TickEvent.ClientTickEvent(TickEvent.Phase.START));
            }
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_START) {
                tickScaffold((TickEvent.ClientTickEvent) current.event);
            }
        }
    }

    private final class ForgeStealerActions implements ModuleCatalog.StealerActions {
        @Override
        public void tick() {
            if (leavingWorld) {
                stealer.tick();
            }
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_START) {
                stealer.tick();
            }
        }

        @Override
        public void resetAfterFault() {
            stealer.resetAfterFault();
        }
    }

    private final class ForgeInvManagerActions implements ModuleCatalog.InvManagerActions {
        @Override
        public void tick() {
            if (leavingWorld) {
                invManager.tick();
            }
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_START) {
                invManager.tick();
            }
        }

        @Override
        public void resetAfterFault() {
            invManager.resetAfterFault();
        }
    }
}
