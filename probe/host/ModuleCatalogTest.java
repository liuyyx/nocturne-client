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
        aggregateExplicitDispatch();
        missingCapabilityDisabledAndCleanup();
        exceptionIsolationAndRecovery();
        temporaryHudOnlyCatalogChange();
        forgeStagesEventsAndDoubleDraw();
        legacyLowLevelPartialCapabilities();
        standardPolicyAndFaultBoundary();
        invalidDispatchIsolation();
        extraSpecsRemainExplicit();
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
        final List<String> faults = new ArrayList<String>();
        int width = 320;
        int height = 180;
        long generation = 7L;
        boolean inWorld = true;

        FakeHost(List<String> events) {
            this.events = events;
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
        public void moduleFault(String id, String reason, boolean retryNextTick) {
            faults.add(id + ":" + reason + ":" + retryNextTick);
        }

        boolean faultReported(String id, boolean retryNextTick) {
            for (String fault : faults) {
                if (fault.startsWith(id + ":")
                        && fault.endsWith(":" + retryNextTick)) {
                    return true;
                }
            }
            return false;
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
        ModuleCatalog.Invocation lastTick;
        ModuleCatalog.Invocation lastRender;
        int livingNames;
        boolean failTick;
        boolean failRender;

        FakeWorld(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            lastTick = current;
            if (current.stage == ModuleCatalog.Stage.TICK_ALL) {
                ticks++;
                events.add("world:tick");
                if (failTick) {
                    throw new RuntimeException("world-tick-boom");
                }
            } else if (current.stage == ModuleCatalog.Stage.TICK_END) {
                ticks++;
                events.add("world:tick:end");
            }
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            lastRender = current;
            if (current.stage == ModuleCatalog.Stage.RENDER_ALL) {
                renders++;
                lastWidth = current.width;
                lastHeight = current.height;
                lastPartial = current.partialTicks;
                lastEvent = current.event;
                events.add("world:render");
                if (failRender) {
                    throw new RuntimeException("world-render-boom");
                }
            } else if (current.stage == ModuleCatalog.Stage.RENDER_WORLD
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
            if (current.stage == ModuleCatalog.Stage.RENDER_LIVING) {
                livingNames++;
                events.add("world:living");
            }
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
        ModuleCatalog.Invocation lastRender;
        boolean failRender;

        FakeNames(List<String> events) {
            this.events = events;
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            lastRender = current;
            if (current.stage == ModuleCatalog.Stage.RENDER_ALL) {
                renders++;
                events.add("names:render");
                if (failRender) {
                    throw new RuntimeException("names-render-boom");
                }
            } else if (current.stage == ModuleCatalog.Stage.RENDER_WORLD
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
        int leaves;
        ModuleCatalog.Invocation lastTick;
        ModuleCatalog.Invocation lastRender;
        boolean failTick;

        FakeKillAura(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            lastTick = current;
            if (current.stage == ModuleCatalog.Stage.TICK_ALL) {
                ticks++;
                events.add("killAura:tick");
                if (failTick) {
                    throw new RuntimeException("killAura-tick-boom");
                }
            } else if (current.stage == ModuleCatalog.Stage.TICK_START) {
                ticks++;
                events.add("killAura:tick:start");
            }
        }

        @Override
        public void renderEsp(ModuleCatalog.Invocation current) {
            lastRender = current;
            if (current.stage == ModuleCatalog.Stage.RENDER_ALL) {
                renders++;
                events.add("killAura:render");
            } else if (current.stage == ModuleCatalog.Stage.RENDER_WORLD) {
                renders++;
                events.add("killAura:render:world");
            }
        }

        @Override
        public void leaveWorld() {
            leaves++;
            events.add("killAura:leave");
        }
    }

    private static final class FakeHud implements ModuleCatalog.HudActions {
        final List<String> events;
        int renders;
        int ticks;
        int leaves;
        int lastWidth;
        int lastHeight;
        ModuleCatalog.Invocation lastTick;
        ModuleCatalog.Invocation lastRender;
        boolean failRender;

        FakeHud(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            lastTick = current;
            if (current.stage == ModuleCatalog.Stage.TICK_END) {
                ticks++;
                events.add("hud:tick:end");
            }
        }

        @Override
        public void render(ModuleCatalog.Invocation current) {
            lastRender = current;
            if (current.stage == ModuleCatalog.Stage.RENDER_ALL) {
                renders++;
                lastWidth = current.width;
                lastHeight = current.height;
                events.add("hud:render");
                if (failRender) {
                    throw new RuntimeException("hud-render-boom");
                }
            } else if (current.stage == ModuleCatalog.Stage.RENDER_OVERLAY) {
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
        int leaves;
        ModuleCatalog.Invocation lastTick;
        boolean failTick;

        FakeScaffold(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            lastTick = current;
            if (current.stage == ModuleCatalog.Stage.TICK_ALL) {
                ticks++;
                events.add("scaffold:tick");
                if (failTick) {
                    throw new RuntimeException("scaffold-tick-boom");
                }
            } else if (current.stage == ModuleCatalog.Stage.TICK_START) {
                ticks++;
                events.add("scaffold:tick:start");
                if (failTick) {
                    throw new RuntimeException("scaffold-tick-boom");
                }
            }
        }

        @Override
        public void leaveWorld() {
            leaves++;
            events.add("scaffold:leave");
        }
    }

    private static final class FakeStealer implements ModuleCatalog.StealerActions {
        final List<String> events;
        int ticks;
        int leaves;
        int resets;
        ModuleCatalog.Invocation lastTick;

        FakeStealer(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            lastTick = current;
            if (current.stage == ModuleCatalog.Stage.TICK_ALL) {
                ticks++;
                events.add("stealer:tick");
            } else if (current.stage == ModuleCatalog.Stage.TICK_START) {
                ticks++;
                events.add("stealer:tick:start");
            }
        }

        @Override
        public void leaveWorld() {
            leaves++;
            events.add("stealer:leave");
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
        int leaves;
        int resets;
        ModuleCatalog.Invocation lastTick;

        FakeInvManager(List<String> events) {
            this.events = events;
        }

        @Override
        public void tick(ModuleCatalog.Invocation current) {
            lastTick = current;
            if (current.stage == ModuleCatalog.Stage.TICK_ALL) {
                ticks++;
                events.add("invManager:tick");
            } else if (current.stage == ModuleCatalog.Stage.TICK_START) {
                ticks++;
                events.add("invManager:tick:start");
            }
        }

        @Override
        public void leaveWorld() {
            leaves++;
            events.add("invManager:leave");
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
        check(f.world.lastTick != null
                        && f.world.lastTick.stage == ModuleCatalog.Stage.TICK_ALL
                        && f.world.lastTick.event == null
                        && f.world.lastTick.width == 320
                        && f.world.lastTick.height == 180
                        && f.world.lastTick.partialTicks == 0.0f,
                "null tick dispatch synthesizes TICK_ALL from host hooks");
        check(f.world.lastRender != null
                        && f.world.lastRender.stage == ModuleCatalog.Stage.RENDER_ALL
                        && f.world.lastRender.event == null
                        && f.world.lastRender.width == 320
                        && f.world.lastRender.height == 180
                        && f.world.lastRender.partialTicks == 0.5f,
                "null render dispatch synthesizes RENDER_ALL from host hooks");
        check(f.world.lastTick == f.killAura.lastTick
                        && f.world.lastTick == f.hud.lastTick
                        && f.world.lastTick == f.scaffold.lastTick
                        && f.world.lastTick == f.stealer.lastTick
                        && f.world.lastTick == f.invManager.lastTick,
                "default tick dispatch allocated once per tick phase");
        check(f.world.lastRender == f.names.lastRender
                        && f.world.lastRender == f.killAura.lastRender
                        && f.world.lastRender == f.hud.lastRender,
                "default render dispatch allocated once per render phase");
    }

    private static void aggregateExplicitDispatch() {
        Fixture f = new Fixture();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host);
        runtime.enterWorld();

        ModuleCatalog.Invocation tickInvocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.TICK_ALL, "tick-all-event", 111, 222, 0.25f);
        f.events.clear();
        runtime.tick(tickInvocation);
        check(f.events.toString().equals(
                        "[world:tick, killAura:tick, scaffold:tick, stealer:tick, "
                                + "invManager:tick]"),
                "explicit TICK_ALL follows standard tick order: " + f.events);
        check(f.world.lastTick == tickInvocation
                        && f.killAura.lastTick == tickInvocation
                        && f.hud.lastTick == tickInvocation
                        && f.scaffold.lastTick == tickInvocation
                        && f.stealer.lastTick == tickInvocation
                        && f.invManager.lastTick == tickInvocation,
                "explicit TICK_ALL invocation passes through unchanged");

        ModuleCatalog.Invocation renderInvocation = new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_ALL, "render-all-event", 333, 444, 0.75f);
        f.events.clear();
        runtime.render(0.75f, renderInvocation);
        check(f.events.toString().equals(
                        "[world:render, names:render, killAura:render, hud:render]"),
                "explicit RENDER_ALL follows standard render order: " + f.events);
        check(f.world.lastRender == renderInvocation
                        && f.names.lastRender == renderInvocation
                        && f.killAura.lastRender == renderInvocation
                        && f.hud.lastRender == renderInvocation,
                "explicit RENDER_ALL invocation passes through unchanged");

        f.host.width = 800;
        f.host.height = 600;
        f.events.clear();
        runtime.tick();
        check(f.events.toString().equals(
                        "[world:tick, killAura:tick, scaffold:tick, stealer:tick, "
                                + "invManager:tick]"),
                "null dispatch still runs standard tick order: " + f.events);
        check(f.world.lastTick != null
                        && f.world.lastTick != tickInvocation
                        && f.world.lastTick.stage == ModuleCatalog.Stage.TICK_ALL
                        && f.world.lastTick.event == null
                        && f.world.lastTick.width == 800
                        && f.world.lastTick.height == 600
                        && f.world.lastTick.partialTicks == 0.0f
                        && f.world.lastTick == f.invManager.lastTick,
                "null tick dispatch reads current host hooks once per phase");
        runtime.render(0.5f);
        check(f.world.lastRender != null
                        && f.world.lastRender != renderInvocation
                        && f.world.lastRender.stage == ModuleCatalog.Stage.RENDER_ALL
                        && f.world.lastRender.event == null
                        && f.world.lastRender.width == 800
                        && f.world.lastRender.height == 600
                        && f.world.lastRender.partialTicks == 0.5f
                        && f.world.lastRender == f.hud.lastRender,
                "null render dispatch reads current host hooks once per phase");

        ModuleCatalog.Invocation firstNullTick = f.world.lastTick;
        ModuleCatalog.Invocation firstNullRender = f.world.lastRender;
        f.host.width = 640;
        f.host.height = 360;
        runtime.tick();
        ModuleCatalog.Invocation secondNullTick = f.world.lastTick;
        check(secondNullTick != null && secondNullTick != firstNullTick
                        && secondNullTick != tickInvocation
                        && secondNullTick.stage == ModuleCatalog.Stage.TICK_ALL
                        && secondNullTick.event == null
                        && secondNullTick.width == 640
                        && secondNullTick.height == 360
                        && secondNullTick.partialTicks == 0.0f,
                "consecutive null tick allocates a fresh TICK_ALL per phase");
        check(secondNullTick == f.killAura.lastTick
                        && secondNullTick == f.hud.lastTick
                        && secondNullTick == f.scaffold.lastTick
                        && secondNullTick == f.stealer.lastTick
                        && secondNullTick == f.invManager.lastTick,
                "consecutive null tick shares the fresh invocation within phase");
        runtime.render(0.75f);
        ModuleCatalog.Invocation secondNullRender = f.world.lastRender;
        check(secondNullRender != null && secondNullRender != firstNullRender
                        && secondNullRender != renderInvocation
                        && secondNullRender.stage == ModuleCatalog.Stage.RENDER_ALL
                        && secondNullRender.event == null
                        && secondNullRender.width == 640
                        && secondNullRender.height == 360
                        && secondNullRender.partialTicks == 0.75f,
                "consecutive null render allocates a fresh RENDER_ALL per phase");
        check(secondNullRender == f.names.lastRender
                        && secondNullRender == f.killAura.lastRender
                        && secondNullRender == f.hud.lastRender,
                "consecutive null render shares the fresh invocation within phase");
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
        check(all.killAura.leaves == 1 && all.scaffold.leaves == 1,
                "out-of-world cleanup calls killAura/scaffold leaveWorld once");
        check(all.killAura.ticks == killAuraTicks
                        && all.scaffold.ticks == scaffoldTicks,
                "out-of-world cleanup does not tick killAura/scaffold");
        check(all.stealer.leaves == 1 && all.invManager.leaves == 1,
                "out-of-world cleanup calls inventory leaveWorld once");
        check(all.stealer.ticks == stealerTicks
                        && all.invManager.ticks == invManagerTicks
                        && all.stealer.resets == 0 && all.invManager.resets == 0,
                "out-of-world cleanup preserves inventory isolated leave without tick");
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
        ModuleRuntime.Status killAuraFailed =
                runtime.status(ModuleCatalog.ID_KILL_AURA);
        check(killAuraFailed.state == ModuleRuntime.State.FAILED
                        && killAuraFailed.reason.contains("tick:")
                        && killAuraFailed.reason.contains("killAura-tick-boom"),
                "killAura tick exception isolated with failed reason");
        check(f.scaffold.ticks == 1 && f.stealer.ticks == 1
                        && f.invManager.ticks == 1,
                "modules after failed killAura still tick");
        check(f.host.faults.isEmpty(),
                "killAura fault waits for recovery boundary");
        f.killAura.failTick = false;
        int killAuraTicksBeforeRecover = f.killAura.ticks;
        runtime.recoverDue();
        check(runtime.status(ModuleCatalog.ID_KILL_AURA).state
                        == ModuleRuntime.State.ENABLED,
                "recoverDue restores next-tick killAura");
        check(f.host.faults.size() == 1
                        && f.host.faultReported(ModuleCatalog.ID_KILL_AURA, true),
                "host moduleFault receives killAura reason with retry flag");
        runtime.tick();
        check(f.killAura.ticks == killAuraTicksBeforeRecover + 1,
                "killAura ticks successfully after boundary recovery");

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
        runtime.recoverDue();
        check(f.host.faults.size() == 2
                        && f.host.faultReported(ModuleCatalog.ID_HUD, true),
                "host moduleFault receives hud reason with retry flag");
        check(f.hud.leaves == 1
                        && runtime.status(ModuleCatalog.ID_HUD).state
                        == ModuleRuntime.State.ENABLED,
                "recoverDue invokes catalog reset hook and restores hud");
        f.hud.failRender = false;
        runtime.render(0.5f);
        check(f.hud.renders == 2
                        && runtime.status(ModuleCatalog.ID_HUD).state
                        == ModuleRuntime.State.ENABLED,
                "recovered hud renders again");

        f.hud.failRender = true;
        runtime.render(0.5f);
        check(runtime.status(ModuleCatalog.ID_HUD).state
                        == ModuleRuntime.State.FAILED,
                "second hud failure recorded");
        check(f.host.faults.size() == 2,
                "fault listener is not called outside boundary");
        f.hud.failRender = false;
        check(runtime.recover(ModuleCatalog.ID_HUD),
                "explicit recover succeeds");
        check(f.hud.leaves == 2,
                "explicit recover invokes catalog reset hook again");
        runtime.render(0.5f);
        check(f.hud.renders == 4
                        && runtime.status(ModuleCatalog.ID_HUD).state
                        == ModuleRuntime.State.ENABLED,
                "explicitly recovered hud renders again");

        f.events.clear();
        int faultsBeforeSwitch = f.host.faults.size();
        runtime.enterWorld();
        check(f.world.leaves == 1 && f.names.clears == 1 && f.hud.leaves == 3,
                "direct world switch runs leave hooks on world/names/hud");
        check(f.killAura.leaves == 0 && f.scaffold.leaves == 0
                        && f.stealer.leaves == 0 && f.invManager.leaves == 0,
                "in-world direct switch skips out-of-world leave hooks");
        check(f.stealer.resets == 1 && f.invManager.resets == 1,
                "direct world switch resets inventory modules");
        check(f.host.faults.size() == faultsBeforeSwitch,
                "in-world world switch reports no module faults");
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
        check(f.killAura.leaves == 1 && f.scaffold.leaves == 1
                        && f.stealer.leaves == 1 && f.invManager.leaves == 1,
                "out-of-world cleanup calls standard leave hooks once");
    }

    private static void forgeStagesEventsAndDoubleDraw() {
        Fixture f = new Fixture();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host);
        runtime.enterWorld();

        f.events.clear();
        runtime.tick(new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.TICK_START, "start-event", 0, 0, 0.0f));
        check(f.events.toString().equals(
                        "[killAura:tick:start, scaffold:tick:start, stealer:tick:start, "
                                + "invManager:tick:start]"),
                "Forge START tick only runs start modules: " + f.events);
        check(f.world.ticks == 0 && f.hud.ticks == 0,
                "world/hud ignore Forge START tick");

        f.events.clear();
        runtime.tick(new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.TICK_END, "end-event", 0, 0, 0.0f));
        check(f.events.toString().equals("[world:tick:end, hud:tick:end]"),
                "Forge END tick runs world and HUD hooks only: " + f.events);
        check(f.killAura.ticks == 1 && f.scaffold.ticks == 1
                        && f.stealer.ticks == 1 && f.invManager.ticks == 1,
                "Forge START modules do not run again on END tick");

        f.events.clear();
        runtime.render(0.5f, new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_WORLD, "world-event", 320, 180, 0.5f));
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

        f.events.clear();
        runtime.render(0.25f, new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_WORLD_ONLY, "world-only", 0, 0, 0.25f));
        check(f.events.toString().equals(
                        "[world:render:RENDER_WORLD_ONLY, "
                                + "names:render:RENDER_WORLD_ONLY]"),
                "Forge non-player camera renders only world and names: " + f.events);
        check(f.killAura.renders == 1 && f.hud.renders == 0,
                "Forge world-only render guards KillAura and HUD");
        check(f.names.renders == 2,
                "Forge names renders once on world-only frame");

        f.events.clear();
        runtime.render(0.0f, new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_OVERLAY, "overlay-event", 0, 0, 0.0f));
        check(f.events.toString().equals("[hud:render:overlay]"),
                "Forge HUD render stage runs HUD only: " + f.events);
        check(f.world.renders == 2 && f.names.renders == 2
                        && f.killAura.renders == 1,
                "world/names/KillAura ignore HUD overlay stage");

        f.events.clear();
        runtime.render(0.0f, new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_LIVING, "living-event", 0, 0, 0.0f));
        check(f.events.toString().equals("[world:living]"),
                "Forge living-name stage runs world living hook only: " + f.events);
        check(f.world.livingNames == 1 && f.names.renders == 2,
                "living-name cancellation does not double draw names");
    }

    private static void standardPolicyAndFaultBoundary() {
        Fixture f = new Fixture();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host);
        runtime.enterWorld();

        f.world.failTick = true;
        runtime.tick();
        f.world.failTick = false;
        check(runtime.status(ModuleCatalog.ID_WORLD).state
                        == ModuleRuntime.State.FAILED,
                "world tick failure recorded");

        f.names.failRender = true;
        runtime.render(0.5f);
        f.names.failRender = false;
        check(runtime.status(ModuleCatalog.ID_NAMES).state
                        == ModuleRuntime.State.FAILED,
                "names render failure recorded");

        f.killAura.failTick = true;
        runtime.tick();
        f.killAura.failTick = false;
        check(runtime.status(ModuleCatalog.ID_KILL_AURA).state
                        == ModuleRuntime.State.FAILED,
                "killAura tick failure recorded");

        f.hud.failRender = true;
        runtime.render(0.5f);
        f.hud.failRender = false;
        check(runtime.status(ModuleCatalog.ID_HUD).state
                        == ModuleRuntime.State.FAILED,
                "hud render failure recorded");

        f.scaffold.failTick = true;
        runtime.tick();
        f.scaffold.failTick = false;
        check(runtime.status(ModuleCatalog.ID_SCAFFOLD).state
                        == ModuleRuntime.State.FAILED,
                "scaffold tick failure recorded");

        runtime.tick(new Object());
        check(runtime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && runtime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED,
                "invalid dispatch marks inventory modules failed");
        check(f.host.faults.isEmpty(),
                "no faults reported before recovery boundary");

        runtime.recoverDue();
        String[] nextTickIds = {ModuleCatalog.ID_WORLD, ModuleCatalog.ID_NAMES,
                ModuleCatalog.ID_KILL_AURA, ModuleCatalog.ID_HUD,
                ModuleCatalog.ID_SCAFFOLD};
        for (String id : nextTickIds) {
            check(runtime.status(id).state == ModuleRuntime.State.ENABLED
                            && f.host.faultReported(id, true),
                    "standard next-tick module auto recovers: " + id);
        }
        check(runtime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && runtime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED,
                "inventory modules stay failed until explicit recover");
        check(f.host.faultReported(ModuleCatalog.ID_STEALER, false)
                        && f.host.faultReported(ModuleCatalog.ID_INV_MANAGER, false),
                "inventory module faults report explicit retry flag");
        check(f.host.faults.size() == 7,
                "recovery boundary reports each failed module once: " + f.host.faults);
        check(f.stealer.resets == 0 && f.invManager.resets == 0,
                "recovery boundary does not reset explicit inventory modules");

        runtime.tick();
        runtime.render(0.5f);
        for (String id : nextTickIds) {
            check(runtime.status(id).state == ModuleRuntime.State.ENABLED,
                    "auto recovered standard module stays enabled: " + id);
        }
        check(runtime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED,
                "failed inventory module stays skipped");

        check(runtime.recover(ModuleCatalog.ID_STEALER)
                        && runtime.recover(ModuleCatalog.ID_INV_MANAGER),
                "explicit recover clears inventory module failures");
        check(f.stealer.resets == 1 && f.invManager.resets == 1,
                "explicit inventory recover runs reset hooks");
        check(runtime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.ENABLED
                        && runtime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.ENABLED,
                "explicit inventory recover restores enabled state");
    }

    private static void invalidDispatchIsolation() {
        Fixture f = new Fixture();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host);
        runtime.enterWorld();

        runtime.tick(new Object());
        String[] tickIds = {ModuleCatalog.ID_WORLD, ModuleCatalog.ID_KILL_AURA,
                ModuleCatalog.ID_HUD, ModuleCatalog.ID_SCAFFOLD,
                ModuleCatalog.ID_STEALER, ModuleCatalog.ID_INV_MANAGER};
        for (String id : tickIds) {
            ModuleRuntime.Status status = runtime.status(id);
            check(status.state == ModuleRuntime.State.FAILED
                            && status.reason.contains("tick:")
                            && status.reason.contains(
                                    "module dispatch must be ModuleCatalog.Invocation"),
                    "invalid tick dispatch fails tick module with reason: " + id);
        }
        check(runtime.status(ModuleCatalog.ID_NAMES).state
                        == ModuleRuntime.State.ENABLED,
                "render-only module unaffected by invalid tick dispatch");

        runtime.render(0.5f, new Object());
        ModuleRuntime.Status names = runtime.status(ModuleCatalog.ID_NAMES);
        check(names.state == ModuleRuntime.State.FAILED
                        && names.reason.contains("render:")
                        && names.reason.contains(
                                "module dispatch must be ModuleCatalog.Invocation"),
                "invalid render dispatch fails render module with reason");
        check(runtime.status(ModuleCatalog.ID_WORLD).state
                        == ModuleRuntime.State.FAILED,
                "invalid render dispatch does not restore failed tick module");
    }

    private static void extraSpecsRemainExplicit() {
        final Fixture f = new Fixture();
        final boolean[] fail = {false};
        ModuleRuntime.ModuleSpec tempHud = ModuleRuntime.ModuleSpec.builder("tempHud")
                .requires(ModuleCatalog.CAP_HOST, ModuleCatalog.CAP_HUD)
                .phase(ModuleRuntime.Phase.RENDER)
                .factory(view -> new ModuleRuntime.Module() {
                    @Override
                    public void tick(ModuleRuntime.TickContext context) {
                    }

                    @Override
                    public void render(ModuleRuntime.RenderContext context) {
                        if (fail[0]) {
                            throw new RuntimeException("temp-hud-boom");
                        }
                    }

                    @Override
                    public void reset() {
                    }
                }).build();
        ModuleRuntime runtime = ModuleCatalog.create(f.capabilities(), f.host, tempHud);
        runtime.enterWorld();
        fail[0] = true;
        runtime.render(0.5f);
        check(runtime.status("tempHud").state == ModuleRuntime.State.FAILED,
                "extra HUD failure isolated");
        runtime.recoverDue();
        check(runtime.status("tempHud").state == ModuleRuntime.State.FAILED
                        && f.host.faultReported("tempHud", false),
                "extra HUD defaults to explicit recovery");
        fail[0] = false;
        check(runtime.recover("tempHud")
                        && runtime.status("tempHud").state
                        == ModuleRuntime.State.ENABLED,
                "extra HUD clears failure through explicit recover");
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
        runtime.enterWorld();
        f.events.clear();
        runtime.render(0.5f, new ModuleCatalog.Invocation(
                ModuleCatalog.Stage.RENDER_WORLD, "legacy-event", 100, 80, 0.5f));
        check(f.events.toString().equals(
                        "[world:render:RENDER_WORLD, names:render:RENDER_WORLD]"),
                "legacy low-level render only dispatches available modules: "
                        + f.events);
        check(f.killAura.renders == 0 && f.hud.renders == 0,
                "legacy missing modules never execute");
    }
}
