package nocturne;

/**
 * Shared standard product-module catalog for Fabric/Forge host entrypoints.
 * Pure Java 8; no Minecraft/Settings types. Definition order is tick/render order:
 * world, names, killAura, hud, scaffold, stealer, invManager.
 */
public final class ModuleCatalog {
    public static final String CAP_HOST = "host";
    public static final String CAP_INVENTORY = "inventory";
    public static final String CAP_WORLD = "world";
    public static final String CAP_NAMES = "names";
    public static final String CAP_KILL_AURA = "killAura";
    public static final String CAP_HUD = "hud";
    public static final String CAP_SCAFFOLD = "scaffold";
    public static final String CAP_STEALER = "stealer";
    public static final String CAP_INV_MANAGER = "invManager";

    public static final String ID_WORLD = "world";
    public static final String ID_NAMES = "names";
    public static final String ID_KILL_AURA = "killAura";
    public static final String ID_HUD = "hud";
    public static final String ID_SCAFFOLD = "scaffold";
    public static final String ID_STEALER = "stealer";
    public static final String ID_INV_MANAGER = "invManager";

    public enum Stage {
        TICK_START,
        TICK_END,
        RENDER_WORLD,
        RENDER_WORLD_ONLY,
        RENDER_OVERLAY,
        RENDER_LIVING,
        TICK_ALL,
        RENDER_ALL
    }

    /** Host-neutral dispatch context; event is an opaque adapter event object. */
    public static final class Invocation {
        public final Stage stage;
        public final Object event;
        public final int width;
        public final int height;
        public final float partialTicks;

        public Invocation(Stage stage, Object event, int width, int height,
                float partialTicks) {
            this.stage = stage;
            this.event = event;
            this.width = width;
            this.height = height;
            this.partialTicks = partialTicks;
        }
    }

    private ModuleCatalog() {
    }

    /** Small host callbacks; version Host translates camera/render/world/fault queries. */
    public interface HostHooks {
        int renderWidth();

        int renderHeight();

        long generation();

        boolean inWorld();

        void moduleFault(String id, String reason, boolean retryNextTick);
    }

    public interface WorldActions {
        void tick(Invocation invocation);

        void render(Invocation invocation);

        default void livingName(Invocation invocation) {
        }

        void leaveWorld();
    }

    public interface NamesActions {
        void render(Invocation invocation);

        void clear(long generation);
    }

    public interface KillAuraActions {
        void tick(Invocation invocation);

        void renderEsp(Invocation invocation);

        void leaveWorld();
    }

    public interface HudActions {
        void tick(Invocation invocation);

        void render(Invocation invocation);

        void leaveWorld();
    }

    public interface ScaffoldActions {
        void tick(Invocation invocation);

        void leaveWorld();
    }

    public interface StealerActions {
        void tick(Invocation invocation);

        void leaveWorld();

        void resetAfterFault();
    }

    public interface InvManagerActions {
        void tick(Invocation invocation);

        void leaveWorld();

        void resetAfterFault();
    }

    /**
     * Production entrypoint: wraps the standard presenters as scoped capability views
     * and registers the standard catalog. A new temporary HUD that consumes existing
     * capability views/factories only needs a catalog definition, not version Host edits.
     */
    public static ModuleRuntime create(HostHooks host, InventoryRuntime inventory,
            WorldPresenter world, NameTagPresenter names, KillAuraPresenter killAura,
            HudPresenter hud, ScaffoldPresenter scaffold, StealerPresenter stealer,
            InvManagerPresenter invManager) {
        if (host == null || inventory == null || world == null || names == null
                || killAura == null || hud == null || scaffold == null
                || stealer == null || invManager == null) {
            throw new IllegalArgumentException("module capability");
        }
        ModuleRuntime.Capabilities capabilities = new ModuleRuntime.Capabilities();
        capabilities.register(CAP_INVENTORY, inventory);
        capabilities.register(CAP_WORLD, new WorldAdapter(world));
        capabilities.register(CAP_NAMES, new NamesAdapter(names));
        capabilities.register(CAP_KILL_AURA, new KillAuraAdapter(killAura));
        capabilities.register(CAP_HUD, new HudAdapter(hud));
        capabilities.register(CAP_SCAFFOLD, new ScaffoldAdapter(scaffold));
        capabilities.register(CAP_STEALER, new StealerAdapter(stealer));
        capabilities.register(CAP_INV_MANAGER, new InvManagerAdapter(invManager));
        return create(capabilities, host);
    }

    public static ModuleRuntime create(ModuleRuntime.Capabilities capabilities,
            HostHooks host) {
        return create(capabilities, host, (ModuleRuntime.ModuleSpec[]) null);
    }

    /**
     * Low-level entrypoint used by hosts/tests; extra specs appended after standard catalog
     * (for example a temporary HUD using existing capability views/factories).
     */
    public static ModuleRuntime create(ModuleRuntime.Capabilities capabilities,
            HostHooks host, ModuleRuntime.ModuleSpec... extraSpecs) {
        if (capabilities == null) {
            throw new IllegalArgumentException("capabilities");
        }
        if (host == null) {
            throw new IllegalArgumentException("host");
        }
        capabilities.register(CAP_HOST, host);
        ModuleRuntime scheduler = new ModuleRuntime(capabilities,
                host::moduleFault);
        final DefaultDispatch dispatch = new DefaultDispatch(host);
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_WORLD)
                .requires(CAP_WORLD, CAP_HOST)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(view -> {
                    final WorldActions actions = (WorldActions) view.get(CAP_WORLD);
                    return new ModuleHooks(dispatch,
                            invocation -> actions.tick(invocation),
                            invocation -> {
                                if (invocation.stage
                                        == ModuleCatalog.Stage.RENDER_LIVING) {
                                    actions.livingName(invocation);
                                } else {
                                    actions.render(invocation);
                                }
                            },
                            actions::leaveWorld, actions::leaveWorld);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_NAMES)
                .requires(CAP_NAMES, CAP_HOST)
                .phase(ModuleRuntime.Phase.RENDER)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(view -> {
                    final NamesActions actions = (NamesActions) view.get(CAP_NAMES);
                    final HostHooks hooks = (HostHooks) view.get(CAP_HOST);
                    final Runnable clear = () -> actions.clear(hooks.generation());
                    return new ModuleHooks(dispatch, null,
                            invocation -> actions.render(invocation),
                            clear, clear);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_KILL_AURA)
                .requires(CAP_KILL_AURA, CAP_HOST)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(view -> {
                    final KillAuraActions actions =
                            (KillAuraActions) view.get(CAP_KILL_AURA);
                    final HostHooks hooks = (HostHooks) view.get(CAP_HOST);
                    final Runnable cleanup = () -> {
                        if (!hooks.inWorld()) {
                            actions.leaveWorld();
                        }
                    };
                    return new ModuleHooks(dispatch,
                            invocation -> actions.tick(invocation),
                            invocation -> actions.renderEsp(invocation),
                            cleanup, cleanup);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_HUD)
                .requires(CAP_HUD, CAP_HOST)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(view -> {
                    final HudActions actions = (HudActions) view.get(CAP_HUD);
                    return new ModuleHooks(dispatch,
                            invocation -> actions.tick(invocation),
                            invocation -> actions.render(invocation),
                            actions::leaveWorld, actions::leaveWorld);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_SCAFFOLD)
                .requires(CAP_SCAFFOLD, CAP_HOST)
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(view -> {
                    final ScaffoldActions actions =
                            (ScaffoldActions) view.get(CAP_SCAFFOLD);
                    final HostHooks hooks = (HostHooks) view.get(CAP_HOST);
                    final Runnable cleanup = () -> {
                        if (!hooks.inWorld()) {
                            actions.leaveWorld();
                        }
                    };
                    return new ModuleHooks(dispatch,
                            invocation -> actions.tick(invocation),
                            null, cleanup, cleanup);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_STEALER)
                .requires(CAP_STEALER, CAP_INVENTORY, CAP_HOST)
                .phase(ModuleRuntime.Phase.TICK)
                .factory(view -> {
                    final StealerActions actions =
                            (StealerActions) view.get(CAP_STEALER);
                    final InventoryRuntime inventory =
                            (InventoryRuntime) view.get(CAP_INVENTORY);
                    final HostHooks hooks = (HostHooks) view.get(CAP_HOST);
                    return new ModuleHooks(dispatch,
                            invocation -> inventory.runIsolated(
                                    InventoryRuntime.Module.STEALER,
                                    () -> actions.tick(invocation),
                                    actions::resetAfterFault),
                            null,
                            () -> {
                                if (!hooks.inWorld()) {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.STEALER,
                                            actions::leaveWorld,
                                            actions::resetAfterFault);
                                } else {
                                    actions.resetAfterFault();
                                }
                            },
                            actions::resetAfterFault);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_INV_MANAGER)
                .requires(CAP_INV_MANAGER, CAP_INVENTORY, CAP_HOST)
                .phase(ModuleRuntime.Phase.TICK)
                .factory(view -> {
                    final InvManagerActions actions =
                            (InvManagerActions) view.get(CAP_INV_MANAGER);
                    final InventoryRuntime inventory =
                            (InventoryRuntime) view.get(CAP_INVENTORY);
                    final HostHooks hooks = (HostHooks) view.get(CAP_HOST);
                    return new ModuleHooks(dispatch,
                            invocation -> inventory.runIsolated(
                                    InventoryRuntime.Module.INV_MANAGER,
                                    () -> actions.tick(invocation),
                                    actions::resetAfterFault),
                            null,
                            () -> {
                                if (!hooks.inWorld()) {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.INV_MANAGER,
                                            actions::leaveWorld,
                                            actions::resetAfterFault);
                                } else {
                                    actions.resetAfterFault();
                                }
                            },
                            actions::resetAfterFault);
                }).build());
        if (extraSpecs != null) {
            for (ModuleRuntime.ModuleSpec spec : extraSpecs) {
                scheduler.register(spec);
            }
        }
        scheduler.start();
        return scheduler;
    }

    private interface TickHook {
        void tick(ModuleCatalog.Invocation invocation);
    }

    private interface RenderHook {
        void render(ModuleCatalog.Invocation invocation);
    }

    /**
     * Shared default dispatch resolver for one catalog runtime. Explicit
     * Invocation dispatches pass through unchanged; a null dispatch synthesizes
     * one aggregate invocation per tick/render context and reuses it across all
     * modules in that phase (single owner thread, no synchronization).
     */
    private static final class DefaultDispatch {
        private final ModuleCatalog.HostHooks hooks;
        private ModuleRuntime.TickContext lastTick;
        private Invocation tickInvocation;
        private ModuleRuntime.RenderContext lastRender;
        private Invocation renderInvocation;

        DefaultDispatch(ModuleCatalog.HostHooks hooks) {
            this.hooks = hooks;
        }

        Invocation tick(ModuleRuntime.TickContext context) {
            Object dispatch = context.dispatch;
            if (dispatch != null) {
                return explicit(dispatch);
            }
            if (lastTick != context) {
                lastTick = context;
                tickInvocation = new Invocation(Stage.TICK_ALL, null,
                        hooks.renderWidth(), hooks.renderHeight(), 0.0f);
            }
            return tickInvocation;
        }

        Invocation render(ModuleRuntime.RenderContext context) {
            Object dispatch = context.dispatch;
            if (dispatch != null) {
                return explicit(dispatch);
            }
            if (lastRender != context) {
                lastRender = context;
                renderInvocation = new Invocation(Stage.RENDER_ALL, null,
                        hooks.renderWidth(), hooks.renderHeight(),
                        context.partialTicks);
            }
            return renderInvocation;
        }

        private static Invocation explicit(Object dispatch) {
            if (dispatch instanceof Invocation) {
                return (Invocation) dispatch;
            }
            throw new IllegalArgumentException(
                    "module dispatch must be ModuleCatalog.Invocation: "
                            + dispatch);
        }
    }

    private static final class ModuleHooks implements ModuleRuntime.Module {
        private final DefaultDispatch dispatch;
        private final TickHook tick;
        private final RenderHook render;
        private final Runnable leave;
        private final Runnable reset;

        ModuleHooks(DefaultDispatch dispatch, TickHook tick, RenderHook render,
                Runnable leave, Runnable reset) {
            this.dispatch = dispatch;
            this.tick = tick;
            this.render = render;
            this.leave = leave;
            this.reset = reset;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            if (tick != null) {
                tick.tick(dispatch.tick(context));
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            if (render != null) {
                render.render(dispatch.render(context));
            }
        }

        @Override
        public void leaveWorld() {
            if (leave != null) {
                leave.run();
            }
        }

        @Override
        public void reset() {
            if (reset != null) {
                reset.run();
            }
        }
    }

    private static final class WorldAdapter implements WorldActions {
        private final WorldPresenter presenter;

        WorldAdapter(WorldPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick(Invocation invocation) {
            presenter.tick();
        }

        @Override
        public void render(Invocation invocation) {
            presenter.render(invocation.width, invocation.height,
                    invocation.partialTicks);
        }

        @Override
        public void leaveWorld() {
            presenter.leaveWorld();
        }
    }

    private static final class NamesAdapter implements NamesActions {
        private final NameTagPresenter presenter;

        NamesAdapter(NameTagPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void render(Invocation invocation) {
            presenter.render(invocation.partialTicks);
        }

        @Override
        public void clear(long generation) {
            presenter.update(false, generation);
        }
    }

    private static final class KillAuraAdapter implements KillAuraActions {
        private final KillAuraPresenter presenter;

        KillAuraAdapter(KillAuraPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick(Invocation invocation) {
            presenter.tick();
        }

        @Override
        public void renderEsp(Invocation invocation) {
            presenter.renderEsp();
        }

        @Override
        public void leaveWorld() {
            presenter.tick();
        }
    }

    private static final class HudAdapter implements HudActions {
        private final HudPresenter presenter;

        HudAdapter(HudPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick(Invocation invocation) {
            // Fabric 不驱动 HudPresenter.tick；仅 Forge 的 TICK_END 路径调用 HUD tick。
        }

        @Override
        public void render(Invocation invocation) {
            presenter.render(invocation.width, invocation.height);
        }

        @Override
        public void leaveWorld() {
            presenter.leaveWorld();
        }
    }

    private static final class ScaffoldAdapter implements ScaffoldActions {
        private final ScaffoldPresenter presenter;

        ScaffoldAdapter(ScaffoldPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick(Invocation invocation) {
            presenter.tick();
        }

        @Override
        public void leaveWorld() {
            presenter.tick();
        }
    }

    private static final class StealerAdapter implements StealerActions {
        private final StealerPresenter presenter;

        StealerAdapter(StealerPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick(Invocation invocation) {
            presenter.tick();
        }

        @Override
        public void leaveWorld() {
            presenter.tick();
        }

        @Override
        public void resetAfterFault() {
            presenter.resetAfterFault();
        }
    }

    private static final class InvManagerAdapter implements InvManagerActions {
        private final InvManagerPresenter presenter;

        InvManagerAdapter(InvManagerPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick(Invocation invocation) {
            presenter.tick();
        }

        @Override
        public void leaveWorld() {
            presenter.tick();
        }

        @Override
        public void resetAfterFault() {
            presenter.resetAfterFault();
        }
    }
}
