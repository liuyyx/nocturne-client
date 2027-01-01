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
        RENDER_LIVING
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
        void tick();

        void render(int width, int height, float partialTicks);

        void leaveWorld();

        default void tick(Invocation invocation) {
            tick();
        }

        default void render(Invocation invocation) {
            render(invocation.width, invocation.height, invocation.partialTicks);
        }

        default void livingName(Invocation invocation) {
        }
    }

    public interface NamesActions {
        void render(float partialTicks);

        void clear(long generation);

        default void render(Invocation invocation) {
            render(invocation.partialTicks);
        }
    }

    public interface KillAuraActions {
        void tick();

        void renderEsp();

        default void tick(Invocation invocation) {
            tick();
        }

        default void renderEsp(Invocation invocation) {
            renderEsp();
        }
    }

    public interface HudActions {
        void render(int width, int height);

        void leaveWorld();

        default void tick(Invocation invocation) {
        }

        default void render(Invocation invocation) {
            render(invocation.width, invocation.height);
        }
    }

    public interface ScaffoldActions {
        void tick();

        default void tick(Invocation invocation) {
            tick();
        }
    }

    public interface StealerActions {
        void tick();

        void resetAfterFault();

        default void tick(Invocation invocation) {
            tick();
        }
    }

    public interface InvManagerActions {
        void tick();

        void resetAfterFault();

        default void tick(Invocation invocation) {
            tick();
        }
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
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_WORLD)
                .requires(CAP_WORLD, CAP_HOST)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(view -> {
                    final WorldActions actions = (WorldActions) view.get(CAP_WORLD);
                    final HostHooks hooks = (HostHooks) view.get(CAP_HOST);
                    return new ModuleHooks(
                            invocation -> {
                                if (invocation == null) {
                                    actions.tick();
                                } else {
                                    actions.tick(invocation);
                                }
                            },
                            (invocation, context) -> {
                                if (invocation == null) {
                                    actions.render(hooks.renderWidth(),
                                            hooks.renderHeight(),
                                            context.partialTicks);
                                } else if (invocation.stage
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
                    return new ModuleHooks(null,
                            (invocation, context) -> {
                                if (invocation == null) {
                                    actions.render(context.partialTicks);
                                } else {
                                    actions.render(invocation);
                                }
                            },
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
                            actions.tick();
                        }
                    };
                    return new ModuleHooks(
                            invocation -> {
                                if (invocation == null) {
                                    actions.tick();
                                } else {
                                    actions.tick(invocation);
                                }
                            },
                            (invocation, context) -> {
                                if (invocation == null) {
                                    actions.renderEsp();
                                } else {
                                    actions.renderEsp(invocation);
                                }
                            },
                            cleanup, cleanup);
                }).build());
        scheduler.register(ModuleRuntime.ModuleSpec.builder(ID_HUD)
                .requires(CAP_HUD, CAP_HOST)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(view -> {
                    final HudActions actions = (HudActions) view.get(CAP_HUD);
                    final HostHooks hooks = (HostHooks) view.get(CAP_HOST);
                    return new ModuleHooks(
                            invocation -> {
                                if (invocation != null) {
                                    actions.tick(invocation);
                                }
                            },
                            (invocation, context) -> {
                                if (invocation == null) {
                                    actions.render(hooks.renderWidth(),
                                            hooks.renderHeight());
                                } else {
                                    actions.render(invocation);
                                }
                            },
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
                            actions.tick();
                        }
                    };
                    return new ModuleHooks(
                            invocation -> {
                                if (invocation == null) {
                                    actions.tick();
                                } else {
                                    actions.tick(invocation);
                                }
                            },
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
                    return new ModuleHooks(
                            invocation -> {
                                if (invocation == null) {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.STEALER,
                                            actions::tick, actions::resetAfterFault);
                                } else {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.STEALER,
                                            () -> actions.tick(invocation),
                                            actions::resetAfterFault);
                                }
                            },
                            null,
                            () -> {
                                if (!hooks.inWorld()) {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.STEALER,
                                            actions::tick,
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
                    return new ModuleHooks(
                            invocation -> {
                                if (invocation == null) {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.INV_MANAGER,
                                            actions::tick, actions::resetAfterFault);
                                } else {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.INV_MANAGER,
                                            () -> actions.tick(invocation),
                                            actions::resetAfterFault);
                                }
                            },
                            null,
                            () -> {
                                if (!hooks.inWorld()) {
                                    inventory.runIsolated(
                                            InventoryRuntime.Module.INV_MANAGER,
                                            actions::tick,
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
        void render(ModuleCatalog.Invocation invocation,
                ModuleRuntime.RenderContext context);
    }

    private static final class ModuleHooks implements ModuleRuntime.Module {
        private final TickHook tick;
        private final RenderHook render;
        private final Runnable leave;
        private final Runnable reset;

        ModuleHooks(TickHook tick, RenderHook render,
                Runnable leave, Runnable reset) {
            this.tick = tick;
            this.render = render;
            this.leave = leave;
            this.reset = reset;
        }

        private static Invocation resolveInvocation(Object dispatch) {
            if (dispatch == null) {
                return null;
            }
            if (dispatch instanceof Invocation) {
                return (Invocation) dispatch;
            }
            throw new IllegalArgumentException(
                    "module dispatch must be ModuleCatalog.Invocation: "
                            + dispatch);
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            if (tick != null) {
                tick.tick(resolveInvocation(context.dispatch));
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            if (render != null) {
                render.render(resolveInvocation(context.dispatch), context);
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
        public void tick() {
            presenter.tick();
        }

        @Override
        public void render(int width, int height, float partialTicks) {
            presenter.render(width, height, partialTicks);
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
        public void render(float partialTicks) {
            presenter.render(partialTicks);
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
        public void tick() {
            presenter.tick();
        }

        @Override
        public void renderEsp() {
            presenter.renderEsp();
        }
    }

    private static final class HudAdapter implements HudActions {
        private final HudPresenter presenter;

        HudAdapter(HudPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void render(int width, int height) {
            presenter.render(width, height);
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
        public void tick() {
            presenter.tick();
        }
    }

    private static final class StealerAdapter implements StealerActions {
        private final StealerPresenter presenter;

        StealerAdapter(StealerPresenter presenter) {
            this.presenter = presenter;
        }

        @Override
        public void tick() {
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
        public void tick() {
            presenter.tick();
        }

        @Override
        public void resetAfterFault() {
            presenter.resetAfterFault();
        }
    }
}
