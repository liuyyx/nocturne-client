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
 * Forge 1.8.9 product-module registry and event adapter around ModuleRuntime.
 * Probe translates events/camera frames into this class; ModuleRuntime owns
 * module IDs, required capabilities, phases, order, lifecycle and fault isolation.
 */
final class ForgeModules {
    private static final String CAP_EVENTS = "events";
    private static final String CAP_HUD = "hud";
    private static final String CAP_WORLD = "world";
    private static final String CAP_KA_BINDINGS = "killAuraBindings";
    private static final String CAP_KA_PRESENTER = "killAuraPresenter";
    private static final String CAP_SCAFFOLD = "scaffold";
    private static final String CAP_STEALER = "stealer";
    private static final String CAP_INVMANAGER = "invManager";
    private static final String CAP_INVENTORY = "inventoryRuntime";

    static final String ID_HUD = "hud";
    static final String ID_WORLD = "world";
    static final String ID_KILLAURA = "killAura";
    static final String ID_SCAFFOLD = "scaffold";
    static final String ID_STEALER = "stealer";
    static final String ID_INVMANAGER = "invManager";

    private static final int RENDER_NONE = 0;
    private static final int RENDER_WORLD = 1;
    private static final int RENDER_OVERLAY = 2;
    private static final int RENDER_LIVING = 3;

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
    private final EventContext events = new EventContext();
    private final ModuleRuntime runtime;
    private final Map<String, String> loggedFaults = new HashMap<String, String>();
    private TickEvent.ClientTickEvent pendingStart;
    private Object runtimeWorld;

    ForgeModules(Object game, Field worldField, Method local,
            InventoryRuntime inventoryRuntime, HudOverlay hud, WorldOverlay world,
            KillAuraBindings killAuraBindings, KillAuraPresenter killAura,
            ScaffoldOverlay scaffold, StealerPresenter stealer,
            InvManagerPresenter invManager) {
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

        ModuleRuntime.Capabilities capabilities = new ModuleRuntime.Capabilities();
        capabilities.register(CAP_EVENTS, events);
        if (inventoryRuntime != null) {
            capabilities.register(CAP_INVENTORY, inventoryRuntime);
        }
        if (hud != null) {
            capabilities.register(CAP_HUD, hud);
        }
        if (world != null) {
            capabilities.register(CAP_WORLD, world);
        }
        if (killAuraBindings != null && killAura != null) {
            capabilities.register(CAP_KA_BINDINGS, killAuraBindings);
            capabilities.register(CAP_KA_PRESENTER, killAura);
        }
        if (scaffold != null) {
            capabilities.register(CAP_SCAFFOLD, scaffold);
        }
        if (stealer != null) {
            capabilities.register(CAP_STEALER, stealer);
        }
        if (invManager != null) {
            capabilities.register(CAP_INVMANAGER, invManager);
        }

        runtime = new ModuleRuntime(capabilities);
        runtime.register(ModuleRuntime.ModuleSpec.builder(ID_HUD)
                .requires(CAP_EVENTS, CAP_HUD)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView view) {
                        return new HudModule((EventContext) view.get(CAP_EVENTS),
                                (HudOverlay) view.get(CAP_HUD));
                    }
                })
                .build());
        runtime.register(ModuleRuntime.ModuleSpec.builder(ID_WORLD)
                .requires(CAP_EVENTS, CAP_WORLD)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView view) {
                        return new WorldModule((EventContext) view.get(CAP_EVENTS),
                                (WorldOverlay) view.get(CAP_WORLD));
                    }
                })
                .build());
        runtime.register(ModuleRuntime.ModuleSpec.builder(ID_KILLAURA)
                .requires(CAP_EVENTS, CAP_KA_BINDINGS, CAP_KA_PRESENTER)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView view) {
                        return new KillAuraModule((EventContext) view.get(CAP_EVENTS),
                                (KillAuraBindings) view.get(CAP_KA_BINDINGS),
                                (KillAuraPresenter) view.get(CAP_KA_PRESENTER));
                    }
                })
                .build());
        runtime.register(ModuleRuntime.ModuleSpec.builder(ID_SCAFFOLD)
                .requires(CAP_EVENTS, CAP_SCAFFOLD)
                .phase(ModuleRuntime.Phase.TICK)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView view) {
                        return new ScaffoldModule((EventContext) view.get(CAP_EVENTS),
                                (ScaffoldOverlay) view.get(CAP_SCAFFOLD));
                    }
                })
                .build());
        runtime.register(ModuleRuntime.ModuleSpec.builder(ID_STEALER)
                .requires(CAP_EVENTS, CAP_INVENTORY, CAP_STEALER)
                .phase(ModuleRuntime.Phase.TICK)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView view) {
                        return new InventoryActionModule((EventContext) view.get(CAP_EVENTS),
                                (InventoryRuntime) view.get(CAP_INVENTORY),
                                InventoryRuntime.Module.STEALER,
                                new StealerModule((StealerPresenter) view.get(CAP_STEALER)));
                    }
                })
                .build());
        runtime.register(ModuleRuntime.ModuleSpec.builder(ID_INVMANAGER)
                .requires(CAP_EVENTS, CAP_INVENTORY, CAP_INVMANAGER)
                .phase(ModuleRuntime.Phase.TICK)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView view) {
                        return new InventoryActionModule((EventContext) view.get(CAP_EVENTS),
                                (InventoryRuntime) view.get(CAP_INVENTORY),
                                InventoryRuntime.Module.INV_MANAGER,
                                new InvManagerModule((InvManagerPresenter) view.get(CAP_INVMANAGER)));
                    }
                })
                .build());
        runtime.start();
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
        Object world = currentWorld();
        boolean singleplayer = world != null && singleplayer();
        if (singleplayer) {
            if (!runtime.worldActive() || world != runtimeWorld) {
                events.leavingWorld = false;
                runtime.enterWorld();
                runtimeWorld = world;
            }
        } else if (runtime.worldActive()) {
            events.tickEvent = event;
            events.leavingWorld = true;
            runtime.leaveWorld();
            events.leavingWorld = false;
            runtimeWorld = null;
        }
        if (runtime.worldActive()) {
            recoverInventoryModules();
            recoverTransientModules();
            events.tickEvent = event;
            runtime.tick();
        }
    }

    void tickEnd(TickEvent.ClientTickEvent event) {
        if (event == null || !runtime.worldActive()) {
            return;
        }
        events.tickEvent = event;
        runtime.tick();
    }

    void renderWorld(RenderWorldLastEvent event, int width, int height, float partial,
            float fov, double eyeX, double eyeY, double eyeZ, float yaw, float pitch) {
        if (!runtime.worldActive()) {
            return;
        }
        events.renderKind = RENDER_WORLD;
        events.worldEvent = event;
        events.frameWidth = width;
        events.frameHeight = height;
        events.framePartial = partial;
        events.frameFov = fov;
        events.frameEyeX = eyeX;
        events.frameEyeY = eyeY;
        events.frameEyeZ = eyeZ;
        events.frameYaw = yaw;
        events.framePitch = pitch;
        events.killAuraEnabled = true;
        runtime.render(partial);
    }

    /** Renders only world/name-tag modules for a non-player camera frame. */
    void renderWorldOnly(RenderWorldLastEvent event) {
        if (world == null || event == null || !runtime.worldActive()) {
            return;
        }
        events.renderKind = RENDER_WORLD;
        events.worldEvent = event;
        events.killAuraEnabled = false;
        runtime.render(event.partialTicks);
    }

    void renderHud(RenderGameOverlayEvent.Post event) {
        if (hud == null || event == null || !runtime.worldActive()) {
            return;
        }
        events.renderKind = RENDER_OVERLAY;
        events.overlayEvent = event;
        runtime.render(0.0f);
    }

    void renderLiving(RenderLivingEvent.Specials.Pre event) {
        if (world == null || event == null || !runtime.worldActive()) {
            return;
        }
        events.renderKind = RENDER_LIVING;
        events.livingEvent = event;
        runtime.render(0.0f);
    }

    void serverTick(TickEvent.ServerTickEvent event) {
        if (world == null || event == null) {
            return;
        }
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

    private static final class EventContext {
        TickEvent.ClientTickEvent tickEvent;
        RenderWorldLastEvent worldEvent;
        RenderGameOverlayEvent.Post overlayEvent;
        RenderLivingEvent.Specials.Pre livingEvent;
        boolean leavingWorld;
        boolean killAuraEnabled;
        int renderKind = RENDER_NONE;
        int frameWidth;
        int frameHeight;
        float framePartial;
        float frameFov;
        float frameYaw;
        float framePitch;
        double frameEyeX;
        double frameEyeY;
        double frameEyeZ;

        boolean startTick() {
            return tickEvent != null && tickEvent.phase == TickEvent.Phase.START;
        }

        boolean endTick() {
            return tickEvent != null && tickEvent.phase == TickEvent.Phase.END;
        }
    }

    private static final class HudModule implements ModuleRuntime.Module {
        private final EventContext events;
        private final HudOverlay overlay;

        HudModule(EventContext events, HudOverlay overlay) {
            this.events = events;
            this.overlay = overlay;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            if (events.endTick()) {
                tickOverlay(events.tickEvent);
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            if (events.renderKind == RENDER_OVERLAY) {
                overlay.render(events.overlayEvent);
            }
        }

        @Override
        public void leaveWorld() {
            if (events.leavingWorld) {
                tickOverlay(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
            }
        }

        private void tickOverlay(TickEvent.ClientTickEvent event) {
            try {
                overlay.tick(event);
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("hud tick failed", error);
            }
        }
    }

    private static final class WorldModule implements ModuleRuntime.Module {
        private final EventContext events;
        private final WorldOverlay overlay;

        WorldModule(EventContext events, WorldOverlay overlay) {
            this.events = events;
            this.overlay = overlay;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            if (events.endTick()) {
                overlay.tick(events.tickEvent);
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            if (events.renderKind == RENDER_WORLD) {
                overlay.render(events.worldEvent);
            } else if (events.renderKind == RENDER_LIVING) {
                overlay.livingName(events.livingEvent);
            }
        }

        @Override
        public void leaveWorld() {
            if (events.leavingWorld) {
                overlay.tick(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
            }
        }
    }

    private static final class KillAuraModule implements ModuleRuntime.Module {
        private final EventContext events;
        private final KillAuraBindings bindings;
        private final KillAuraPresenter presenter;

        KillAuraModule(EventContext events, KillAuraBindings bindings,
                KillAuraPresenter presenter) {
            this.events = events;
            this.bindings = bindings;
            this.presenter = presenter;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            if (events.startTick()) {
                presenter.tick();
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            if (events.renderKind == RENDER_WORLD && events.killAuraEnabled) {
                bindings.setFrameCamera(events.frameWidth, events.frameHeight,
                        events.framePartial, events.frameFov, events.frameEyeX,
                        events.frameEyeY, events.frameEyeZ, events.frameYaw,
                        events.framePitch);
                presenter.renderEsp();
            }
        }

        @Override
        public void leaveWorld() {
            if (events.leavingWorld) {
                presenter.tick();
            }
        }
    }

    private static final class ScaffoldModule implements ModuleRuntime.Module {
        private final EventContext events;
        private final ScaffoldOverlay overlay;

        ScaffoldModule(EventContext events, ScaffoldOverlay overlay) {
            this.events = events;
            this.overlay = overlay;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            if (events.startTick()) {
                tickOverlay(events.tickEvent);
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            // Scaffold is tick-only.
        }

        @Override
        public void leaveWorld() {
            if (events.leavingWorld) {
                tickOverlay(new TickEvent.ClientTickEvent(TickEvent.Phase.START));
            }
        }

        private void tickOverlay(TickEvent.ClientTickEvent event) {
            try {
                overlay.tick(event);
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("scaffold tick failed", error);
            }
        }
    }

    private static final class InventoryActionModule implements ModuleRuntime.Module {
        private final EventContext events;
        private final InventoryRuntime inventory;
        private final InventoryRuntime.Module module;
        private final PresenterAction action;

        InventoryActionModule(EventContext events, InventoryRuntime inventory,
                InventoryRuntime.Module module, PresenterAction action) {
            this.events = events;
            this.inventory = inventory;
            this.module = module;
            this.action = action;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            if (events.startTick()) {
                run();
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            // Inventory modules are tick-only.
        }

        @Override
        public void leaveWorld() {
            if (events.leavingWorld) {
                run();
            }
        }

        @Override
        public void reset() {
            action.reset();
        }

        private void run() {
            if (inventory.isFaulted(module)) {
                return;
            }
            try {
                action.tick();
            } catch (RuntimeException error) {
                inventory.fault(module, error, action::reset);
                throw error;
            }
        }
    }

    private interface PresenterAction {
        void tick();

        void reset();
    }

    private static final class StealerModule implements PresenterAction {
        private final StealerPresenter presenter;

        StealerModule(StealerPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick() {
            presenter.tick();
        }

        @Override
        public void reset() {
            presenter.resetAfterFault();
        }
    }

    private static final class InvManagerModule implements PresenterAction {
        private final InvManagerPresenter presenter;

        InvManagerModule(InvManagerPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick() {
            presenter.tick();
        }

        @Override
        public void reset() {
            presenter.resetAfterFault();
        }
    }
}
