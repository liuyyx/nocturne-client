package nocturne;

import java.util.ArrayList;
import java.util.List;

/** Pure fake-capability checks for the shared standard module catalog. */
public final class ModuleCatalogTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        standardOrderAndPhases();
        missingCapabilityDisabledAndCleanup();
        exceptionIsolationAndRecovery();
        temporaryHudOnlyCatalogChange();
        forgeStagesEventsAndDoubleDraw();
        legacyLowLevelPartialCapabilities();
        System.out.println("ModuleCatalogTest passed: " + checks + " checks");
    }

    private static InventoryRuntime inventoryRuntime() {
        final InventoryCapabilities.Observation observation =
                new InventoryCapabilities.Observation(false, false, false, false,
                        0L, "", null, InventoryCapabilities.emptyPlayerSlots());
        return new InventoryRuntime(new InventoryCapabilities.Source() {
            @Override
            public InventoryCapabilities.Observation observe() {
                return observation;
            }

            @Override
            public void execute(InventoryCapabilities.Write write) {
            }
        }, new InventoryCapabilities.Sink() {
            @Override
            public void runtime(String id, String token) {
            }

            @Override
            public void log(String message) {
            }
        });
    }

    private static ModuleRuntime.Capabilities capabilities(InventoryRuntime inventory,
            FakeWorld world, FakeNames names, FakeKillAura killAura, FakeHud hud,
            FakeScaffold scaffold, FakeStealer stealer, FakeInvManager invManager) {
        ModuleRuntime.Capabilities capabilities = new ModuleRuntime.Capabilities();
        capabilities.register(ModuleCatalog.CAP_INVENTORY, inventory);
        if (world != null) {
            capabilities.register(ModuleCatalog.CAP_WORLD, world);
        }
        if (names != null) {
            capabilities.register(ModuleCatalog.CAP_NAMES, names);
        }
        if (killAura != null) {
            capabilities.register(ModuleCatalog.CAP_KILL_AURA, killAura);
        }
        if (hud != null) {
            capabilities.register(ModuleCatalog.CAP_HUD, hud);
        }
        if (scaffold != null) {
            capabilities.register(ModuleCatalog.CAP_SCAFFOLD, scaffold);
        }
        if (stealer != null) {
            capabilities.register(ModuleCatalog.CAP_STEALER, stealer);
        }
        if (invManager != null) {
            capabilities.register(ModuleCatalog.CAP_INV_MANAGER, invManager);
        }
        return capabilities;
    }

    private static final class FakeHost implements ModuleCatalog.HostHooks {
        final List<String> events;
        final List<String> guarded = new ArrayList<String>();
        int width = 320;
        int height = 180;
        long generation = 7L;
        boolean inWorld = true;
        ModuleCatalog.Invocation invocation;

        FakeHost(List<String> events) {
            this.events = events;
        }

        @Override
        public ModuleCatalog.Invocation invocation() {
            return invocation;
        }

        @Override
        public int renderWidth() {
            return width;
        }

        @Override
        public int renderHeight() {
            return height;
        }

        @Override
        public long generation() {
            return generation;
        }

        @Override
        public boolean inWorld() {
            return inWorld;
        }

        @Override
        public void guarded(String name, Runnable action) {
            guarded.add(name);
            try {
                action.run();
            } catch (RuntimeException error) {
                events.add("guard:" + name + ":" + error.getMessage());
            }
        }
    }

    private static final class FakeWorld implements ModuleCatalog.WorldActions {
        final List<String> events;
        int ticks;
        int renders;
        int leaves;
        int lastWidth;
        int lastHeight;
        float lastPartial;
        Object lastEvent;
        int livingNames;
        int serverTicks;
        boolean failTick;
        boolean failRender;

        FakeWorld(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick() {
            ticks++;
            events.add("world:tick");
            if (failTick) {
                throw new RuntimeException("world-tick-boom");
            }
        }

        @Override
        public void render(int width, int height, float partialTicks) {
            renders++;
            lastWidth = width;
            lastHeight = height;
            lastPartial = partialTicks;
            events.add("world:render");
            if (failRender) {
                throw new RuntimeException("world-render-boom");
            }
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_END) {
                ticks++;
                events.add("world:tick:end");
            }
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_WORLD
                    || current.stage == ModuleCatalog.Stage.RENDER_WORLD_ONLY) {
                renders++;
                lastWidth = current.width;
                lastHeight = current.height;
                lastPartial = current.partialTicks;
                lastEvent = current.event;
                events.add("world:render:" + current.stage);
                if (failRender) {
                    throw new RuntimeException("world-render-boom");
                }
            }
        }

        @Override
        public void livingName(ModuleCatalog.Invocation current) {
            livingNames++;
            events.add("world:living");
        }

        @Override
        public void serverTick(ModuleCatalog.Invocation current) {
            serverTicks++;
            events.add("world:server");
        }

        @Override
        public void leaveWorld() {
            leaves++;
            events.add("world:leave");
        }
    }

    private static final class FakeNames implements ModuleCatalog.NamesActions {
        final List<String> events;
        int renders;
        int clears;
        long lastClearGeneration = Long.MIN_VALUE;
        boolean failRender;

        FakeNames(List<String> events) {
            this.events = events;
        }

        @Override
        public void render(float partialTicks) {
            renders++;
            events.add("names:render");
            if (failRender) {
                throw new RuntimeException("names-render-boom");
            }
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_WORLD
                    || current.stage == ModuleCatalog.Stage.RENDER_WORLD_ONLY) {
                renders++;
                events.add("names:render:" + current.stage);
            }
        }

        @Override
        public void clear(long generation) {
            clears++;
            lastClearGeneration = generation;
            events.add("names:clear");
        }
    }

    private static final class FakeKillAura implements ModuleCatalog.KillAuraActions {
        final List<String> events;
        int ticks;
        int renders;
        boolean failTick;

        FakeKillAura(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick() {
            ticks++;
            events.add("killAura:tick");
            if (failTick) {
                throw new RuntimeException("killAura-tick-boom");
            }
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_START) {
                ticks++;
                events.add("killAura:tick:start");
            }
        }

        @Override
        public void renderEsp() {
            renders++;
            events.add("killAura:render");
        }

        @Override
        public void renderEsp(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_WORLD) {
                renders++;
                events.add("killAura:render:world");
            }
        }
    }

    private static final class FakeHud implements ModuleCatalog.HudActions {
        final List<String> events;
        int renders;
        int ticks;
        int leaves;
        int lastWidth;
        int lastHeight;
        boolean failRender;

        FakeHud(List<String> events) {
            this.events = events;
        }

        @Override
        public void render(int width, int height) {
            renders++;
            lastWidth = width;
            lastHeight = height;
            events.add("hud:render");
            if (failRender) {
                throw new RuntimeException("hud-render-boom");
            }
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_END) {
                ticks++;
                events.add("hud:tick:end");
            }
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.RENDER_OVERLAY) {
                renders++;
                events.add("hud:render:overlay");
            }
        }

        @Override
        public void leaveWorld() {
            leaves++;
            events.add("hud:leave");
        }
    }

    private static final class FakeScaffold implements ModuleCatalog.ScaffoldActions {
        final List<String> events;
        int ticks;

        FakeScaffold(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick() {
            ticks++;
            events.add("scaffold:tick");
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_START) {
                ticks++;
                events.add("scaffold:tick:start");
            }
        }
    }

    private static final class FakeStealer implements ModuleCatalog.StealerActions {
        final List<String> events;
        int ticks;
        int resets;

        FakeStealer(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick() {
            ticks++;
            events.add("stealer:tick");
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_START) {
                ticks++;
                events.add("stealer:tick:start");
            }
        }

        @Override
        public void resetAfterFault() {
            resets++;
            events.add("stealer:reset");
        }
    }

    private static final class FakeInvManager implements ModuleCatalog.InvManagerActions {
        final List<String> events;
        int ticks;
        int resets;

        FakeInvManager(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick() {
            ticks++;
            events.add("invManager:tick");
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            if (current.stage == ModuleCatalog.Stage.TICK_START) {
                ticks++;
                events.add("invManager:tick:start");
            }
        }

        @Override
        public void resetAfterFault() {
            resets++;
            events.add("invManager:reset");
        }
    }

    private static final class Fixture {
        final List<String> events = new ArrayList<String>();
        final FakeHost host = new FakeHost(events);
        final InventoryRuntime inventory = inventoryRuntime();
        final FakeWorld world = new FakeWorld(events);
        final FakeNames names = new FakeNames(events);
        final FakeKillAura killAura = new FakeKillAura(events);
        final FakeHud hud = new FakeHud(events);
        final FakeScaffold scaffold = new FakeScaffold(events);
        final FakeStealer stealer = new FakeStealer(events);
        final FakeInvManager invManager = new FakeInvManager(events);

        ModuleRuntime.Capabilities capabilities() {
            return ModuleCatalogTest.capabilities(inventory, world, names, killAura,
                    hud, scaffold, stealer, invManager);
        }
    }

    private static void standardOrderAndPhases() {
        Fixture f = new Fixture();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host);
        check(runtime.status(ModuleCatalog.ID_WORLD).state
                        == ModuleRuntime.State.ENABLED,
                "world module registered enabled");
        check(runtime.status(ModuleCatalog.ID_NAMES).state
                        == ModuleRuntime.State.ENABLED,
                "names module registered enabled");
        check(runtime.status(ModuleCatalog.ID_KILL_AURA).state
                        == ModuleRuntime.State.ENABLED,
                "killAura module registered enabled");
        check(runtime.status(ModuleCatalog.ID_HUD).state
                        == ModuleRuntime.State.ENABLED,
                "hud module registered enabled");
        check(runtime.status(ModuleCatalog.ID_SCAFFOLD).state
                        == ModuleRuntime.State.ENABLED,
                "scaffold module registered enabled");
        check(runtime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.ENABLED,
                "stealer module registered enabled");
        check(runtime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.ENABLED,
                "invManager module registered enabled");

        runtime.tick();
        runtime.render(0.5f);
        check(f.events.isEmpty(), "inactive catalog world dispatches nothing");

        runtime.enterWorld();
        f.events.clear();
        runtime.tick();
        check(f.events.toString().equals(
                        "[world:tick, killAura:tick, scaffold:tick, stealer:tick, "
                                + "invManager:tick]"),
                "tick order matches standard catalog: " + f.events);

        f.events.clear();
        runtime.render(0.5f);
        check(f.events.toString().equals(
                        "[world:render, names:render, killAura:render, hud:render]"),
                "render order matches standard catalog: " + f.events);
        check(f.world.lastWidth == 320 && f.world.lastHeight == 180
                        && f.world.lastPartial == 0.5f,
                "world render receives frame size and partial ticks");
        check(f.hud.lastWidth == 320 && f.hud.lastHeight == 180,
                "hud render receives HostHooks frame size");
        check(f.names.renders == 1 && f.hud.renders == 1,
                "render-only modules run once");
        check(f.killAura.renders == 1, "killAura ESP render runs once");
    }

    private static void missingCapabilityDisabledAndCleanup() {
        Fixture f = new Fixture();
        ModuleRuntime.Capabilities missingHud = ModuleCatalogTest.capabilities(
                f.inventory, f.world, f.names, f.killAura, null, f.scaffold,
                f.stealer, f.invManager);
        ModuleRuntime runtime = ModuleCatalog.create(missingHud, f.host);
        ModuleRuntime.Status hudStatus = runtime.status(ModuleCatalog.ID_HUD);
        check(hudStatus.state == ModuleRuntime.State.UNSUPPORTED
                        && "missing-capability:hud".equals(hudStatus.reason),
                "missing hud capability marks module unsupported");
        runtime.enterWorld();
        f.events.clear();
        runtime.tick();
        runtime.render(0.5f);
        check(f.hud.renders == 0,
                "unsupported module is never executed");
        check(f.world.renders == 1 && f.names.renders == 1
                        && f.killAura.renders == 1,
                "other catalog modules still run when capability missing");

        Fixture all = new Fixture();
        ModuleRuntime full = ModuleCatalog.create(all.capabilities(), all.host);
        full.enterWorld();
        full.setEnabled(ModuleCatalog.ID_HUD, false);
        check(full.status(ModuleCatalog.ID_HUD).state
                        == ModuleRuntime.State.DISABLED,
                "hud can be disabled through runtime");
        all.events.clear();
        full.tick();
        full.render(0.5f);
        check(all.hud.renders == 0,
                "disabled catalog module receives zero renders");
        check(all.world.renders == 1 && all.names.renders == 1
                        && all.killAura.renders == 1,
                "other modules continue while hud disabled");

        full.setEnabled(ModuleCatalog.ID_HUD, true);
        all.events.clear();
        full.render(0.5f);
        check(all.hud.renders == 1, "re-enabled hud renders again");

        all.events.clear();
        int killAuraTicks = all.killAura.ticks;
        int scaffoldTicks = all.scaffold.ticks;
        int stealerTicks = all.stealer.ticks;
        int invManagerTicks = all.invManager.ticks;
        all.host.inWorld = false;
        full.leaveWorld();
        check(!full.worldActive(), "leave deactivates catalog runtime");
        check(all.world.leaves == 1, "world module leaveWorld called");
        check(all.names.clears == 1
                        && all.names.lastClearGeneration == all.host.generation,
                "names module cleared with host generation");
        check(all.hud.leaves == 1, "hud module leaveWorld called");
        check(all.host.guarded.contains("killAura")
                        && all.host.guarded.contains("scaffold"),
                "out-of-world cleanup routes through HostHooks.guarded");
        check(all.killAura.ticks == killAuraTicks + 1
                        && all.scaffold.ticks == scaffoldTicks + 1,
                "out-of-world cleanup ticks killAura/scaffold once");
        check(all.stealer.ticks == stealerTicks + 1
                        && all.invManager.ticks == invManagerTicks + 1,
                "out-of-world cleanup preserves inventory isolated ticks");
        all.events.clear();
        full.tick();
        full.render(0.5f);
        check(all.events.isEmpty(),
                "inactive catalog runtime receives zero updates after leave");
    }

    private static void exceptionIsolationAndRecovery() {
        Fixture f = new Fixture();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host);
        runtime.enterWorld();

        f.killAura.failTick = true;
        runtime.tick();
        check(f.host.guarded.contains("killAura"),
                "killAura tick guarded by HostHooks");
        check(f.events.contains("guard:killAura:killAura-tick-boom"),
                "guarded killAura exception logged/isolated");
        check(runtime.status(ModuleCatalog.ID_KILL_AURA).state
                        == ModuleRuntime.State.ENABLED,
                "guarded killAura keeps enabled state like legacy");
        check(f.scaffold.ticks == 1 && f.stealer.ticks == 1
                        && f.invManager.ticks == 1,
                "modules after guarded killAura still tick");
        f.killAura.failTick = false;

        f.hud.failRender = true;
        f.events.clear();
        runtime.render(0.5f);
        ModuleRuntime.Status failed = runtime.status(ModuleCatalog.ID_HUD);
        check(failed.state == ModuleRuntime.State.FAILED
                        && failed.reason.contains("render:")
                        && failed.reason.contains("hud-render-boom"),
                "hud render exception isolated with failed reason");
        check(f.world.renders == 1 && f.names.renders == 1
                        && f.killAura.renders == 1,
                "modules before failed hud still render");
        f.events.clear();
        runtime.render(0.5f);
        check(f.hud.renders == 1, "failed hud skipped on next frame");
        check(f.world.renders == 2 && f.names.renders == 2
                        && f.killAura.renders == 2,
                "other modules render while hud failed");
        check(runtime.recover(ModuleCatalog.ID_HUD),
                "explicit recover succeeds");
        check(f.hud.leaves == 1,
                "recover invokes catalog reset hook (hud leaveWorld)");
        f.hud.failRender = false;
        runtime.render(0.5f);
        check(f.hud.renders == 2
                        && runtime.status(ModuleCatalog.ID_HUD).state
                        == ModuleRuntime.State.ENABLED,
                "recovered hud renders again");

        f.events.clear();
        int guardedBeforeSwitch = f.host.guarded.size();
        runtime.enterWorld();
        check(f.world.leaves == 1 && f.names.clears == 1 && f.hud.leaves == 2,
                "direct world switch runs leave hooks on world/names/hud");
        check(f.stealer.resets == 1 && f.invManager.resets == 1,
                "direct world switch resets inventory modules");
        check(f.host.guarded.size() == guardedBeforeSwitch,
                "in-world world switch skips out-of-world cleanup guards");
        check(f.events.toString().contains("stealer:reset")
                        && f.events.toString().contains("invManager:reset"),
                "world switch reset hooks keep standard order");
    }

    private static void temporaryHudOnlyCatalogChange() {
        final Fixture f = new Fixture();
        final List<String> temp = new ArrayList<String>();
        ModuleRuntime.ModuleSpec tempHud = ModuleRuntime.ModuleSpec.builder("tempHud")
                .requires(ModuleCatalog.CAP_HOST, ModuleCatalog.CAP_HUD)
                .phase(ModuleRuntime.Phase.RENDER)
                .factory(view -> {
                    final ModuleCatalog.HostHooks hooks =
                            (ModuleCatalog.HostHooks) view.get(ModuleCatalog.CAP_HOST);
                    final ModuleCatalog.HudActions hud =
                            (ModuleCatalog.HudActions) view.get(ModuleCatalog.CAP_HUD);
                    return new ModuleRuntime.Module() {
                        @Override
                        public void tick(ModuleRuntime.TickContext context) {
                        }

                        @Override
                        public void render(ModuleRuntime.RenderContext context) {
                            temp.add("tempHud:" + hooks.renderWidth() + "x"
                                    + hooks.renderHeight());
                            if (hud == null) {
                                throw new IllegalStateException("missing hud view");
                            }
                        }

                        @Override
                        public void leaveWorld() {
                            temp.add("tempHud:leave");
                        }
                    };
                }).build();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host, tempHud);
        check(runtime.status("tempHud").state == ModuleRuntime.State.ENABLED,
                "temporary HUD registered from catalog extras");
        runtime.enterWorld();
        f.events.clear();
        runtime.render(0.5f);
        check(f.events.toString().equals(
                        "[world:render, names:render, killAura:render, hud:render]"),
                "standard render order unchanged with extra HUD");
        check(temp.toString().equals("[tempHud:320x180]"),
                "temporary HUD used existing HostHooks/capabilities");
        f.host.inWorld = false;
        runtime.leaveWorld();
        check(temp.toString().equals("[tempHud:320x180, tempHud:leave]"),
                "temporary HUD receives leave hook");
        check(f.world.leaves == 1 && f.names.clears == 1 && f.hud.leaves == 1,
                "standard leave hooks still run with temporary HUD");
    }

    private static void forgeStagesEventsAndDoubleDraw() {
        Fixture f = new Fixture();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host);
        runtime.enterWorld();

        f.host.invocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.TICK_START, "start-event", 0, 0, 0.0f);
        f.events.clear();
        runtime.tick();
        check(f.events.toString().equals(
                        "[killAura:tick:start, scaffold:tick:start, stealer:tick:start, "
                                + "invManager:tick:start]"),
                "Forge START tick only runs start modules: " + f.events);
        check(f.world.ticks == 0 && f.hud.ticks == 0,
                "world/hud ignore Forge START tick");

        f.host.invocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.TICK_END, "end-event", 0, 0, 0.0f);
        f.events.clear();
        runtime.tick();
        check(f.events.toString().equals("[world:tick:end, hud:tick:end]"),
                "Forge END tick runs world and HUD hooks only: " + f.events);
        check(f.killAura.ticks == 1 && f.scaffold.ticks == 1
                        && f.stealer.ticks == 1 && f.invManager.ticks == 1,
                "Forge START modules do not run again on END tick");

        f.host.invocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_WORLD, "world-event", 320, 180, 0.5f);
        f.events.clear();
        runtime.render(0.5f);
        check(f.events.toString().equals(
                        "[world:render:RENDER_WORLD, names:render:RENDER_WORLD, "
                                + "killAura:render:world]"),
                "Forge world render order world/names/killAura: " + f.events);
        check(f.world.lastWidth == 320 && f.world.lastHeight == 180
                        && f.world.lastPartial == 0.5f
                        && "world-event".equals(f.world.lastEvent),
                "Forge world render receives invocation context");
        check(f.names.renders == 1,
                "Forge names renders exactly once per world frame");
        check(f.hud.renders == 0,
                "HUD ignores world render stage");

        f.host.invocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_WORLD_ONLY, "world-only", 0, 0, 0.25f);
        f.events.clear();
        runtime.render(0.25f);
        check(f.events.toString().equals(
                        "[world:render:RENDER_WORLD_ONLY, "
                                + "names:render:RENDER_WORLD_ONLY]"),
                "Forge non-player camera renders only world and names: " + f.events);
        check(f.killAura.renders == 1 && f.hud.renders == 0,
                "Forge world-only render guards KillAura and HUD");
        check(f.names.renders == 2,
                "Forge names renders once on world-only frame");

        f.host.invocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_OVERLAY, "overlay-event", 0, 0, 0.0f);
        f.events.clear();
        runtime.render(0.0f);
        check(f.events.toString().equals("[hud:render:overlay]"),
                "Forge HUD render stage runs HUD only: " + f.events);
        check(f.world.renders == 2 && f.names.renders == 2
                        && f.killAura.renders == 1,
                "world/names/KillAura ignore HUD overlay stage");

        f.host.invocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_LIVING, "living-event", 0, 0, 0.0f);
        f.events.clear();
        runtime.render(0.0f);
        check(f.events.toString().equals("[world:living]"),
                "Forge living-name stage runs world living hook only: " + f.events);
        check(f.world.livingNames == 1 && f.names.renders == 2,
                "living-name cancellation does not double draw names");

        f.host.invocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.SERVER_TICK, "server-event", 0, 0, 0.0f);
        f.events.clear();
        runtime.tick();
        check(f.events.toString().equals("[world:server]"),
                "Forge server tick stage routes to world server hook: " + f.events);
        check(f.world.serverTicks == 1 && f.hud.ticks == 1,
                "server tick does not rerun HUD/client tick modules");
    }

    private static void legacyLowLevelPartialCapabilities() {
        Fixture f = new Fixture();
        ModuleRuntime.Capabilities partial = ModuleCatalogTest.capabilities(
                f.inventory, f.world, f.names, null, null, null, null, null);
        ModuleRuntime runtime = ModuleCatalog.create(partial, f.host);
        check(runtime.status(ModuleCatalog.ID_WORLD).state
                        == ModuleRuntime.State.ENABLED,
                "low-level create enables available world capability");
        check(runtime.status(ModuleCatalog.ID_NAMES).state
                        == ModuleRuntime.State.ENABLED,
                "low-level create enables available names capability");
        ModuleRuntime.Status missingHud = runtime.status(ModuleCatalog.ID_HUD);
        check(missingHud.state == ModuleRuntime.State.UNSUPPORTED
                        && "missing-capability:hud".equals(missingHud.reason),
                "low-level create tolerates missing HUD for align/scenario");
        check(runtime.status(ModuleCatalog.ID_KILL_AURA).state
                        == ModuleRuntime.State.UNSUPPORTED,
                "low-level create tolerates missing KillAura");
        f.host.invocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_WORLD, "legacy-event", 100, 80, 0.5f);
        runtime.enterWorld();
        f.events.clear();
        runtime.render(0.5f);
        check(f.events.toString().equals(
                        "[world:render:RENDER_WORLD, names:render:RENDER_WORLD]"),
                "legacy low-level render only dispatches available modules: "
                        + f.events);
        check(f.killAura.renders == 0 && f.hud.renders == 0,
                "legacy missing modules never execute");
    }
}
