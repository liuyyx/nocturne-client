package nocturne;

import java.util.ArrayList;
import java.util.List;

/** Pure checks for the shared module runtime scheduler. */
public final class ModuleRuntimeTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectThrows(Class<? extends Throwable> type, Runnable action,
            String message) {
        checks++;
        try {
            action.run();
        } catch (Throwable error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError(message + " (wrong exception: " + error + ")", error);
        }
        throw new AssertionError(message + " (no exception)");
    }

    public static void main(String[] args) {
        registrationAndScoping();
        orderAndPhaseDispatch();
        missingCapabilityAndRecover();
        disabledPausedAndNotStarted();
        faultIsolationAndRecover();
        leaveWorldAndStaleContext();
        failedToggleRequiresRecover();
        cleanupAndShutdown();
        shutdownRestartRejectsOldContext();
        dispatchContextAndOwnerThread();
        recoveryStrategyAndFaultBoundary();
        nextTickResetFailuresAndDedup();
        nextTickFactoryRetryAndWorldGates();
        listenerFailureAndOwnerThread();
        leaveEnterClearsReportedFault();
        System.out.println("ModuleRuntimeTest passed: " + checks + " checks");
    }

    private static final class FaultRecorder implements ModuleRuntime.FaultListener {
        final List<String> entries = new ArrayList<String>();
        boolean throwOnNext;

        @Override
        public void fault(String id, String reason, boolean retryNextTick) {
            entries.add(id + ":" + reason + ":" + retryNextTick);
            if (throwOnNext) {
                throwOnNext = false;
                throw new RuntimeException("listener-boom");
            }
        }
    }

    private static boolean reported(List<String> entries, String id, boolean retry) {
        for (String entry : entries) {
            if (entry.startsWith(id + ":") && entry.endsWith(":" + retry)) {
                return true;
            }
        }
        return false;
    }

    private static final class Recorder implements ModuleRuntime.Module {
        final String id;
        final List<String> events;
        final ModuleRuntime.CapabilityView capabilities;
        final List<ModuleRuntime.TickContext> ticks =
                new ArrayList<ModuleRuntime.TickContext>();
        final List<ModuleRuntime.RenderContext> renders =
                new ArrayList<ModuleRuntime.RenderContext>();
        int tickFailures;
        int renderFailures;
        int leaveFailures;
        int resetFailures;
        int leaveCalls;
        int resetCalls;

        Recorder(String id, List<String> events,
                ModuleRuntime.CapabilityView capabilities) {
            this.id = id;
            this.events = events;
            this.capabilities = capabilities;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            ticks.add(context);
            events.add(id + ":tick");
            if (tickFailures > 0) {
                tickFailures--;
                throw new RuntimeException(id + "-tick-boom");
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            renders.add(context);
            events.add(id + ":render");
            if (renderFailures > 0) {
                renderFailures--;
                throw new RuntimeException(id + "-render-boom");
            }
        }

        @Override
        public void leaveWorld() {
            leaveCalls++;
            events.add(id + ":leave");
            if (leaveFailures > 0) {
                leaveFailures--;
                throw new RuntimeException(id + "-leave-boom");
            }
        }

        @Override
        public void reset() {
            resetCalls++;
            events.add(id + ":reset");
            if (resetFailures > 0) {
                resetFailures--;
                throw new RuntimeException(id + "-reset-boom");
            }
        }
    }

    private static ModuleRuntime.Factory factory(final String id,
            final List<String> events, final List<Recorder> created) {
        return new ModuleRuntime.Factory() {
            @Override
            public ModuleRuntime.Module create(
                    ModuleRuntime.CapabilityView capabilities) {
                Recorder recorder = new Recorder(id, events, capabilities);
                created.add(recorder);
                events.add(id + ":create");
                return recorder;
            }
        };
    }

    private static ModuleRuntime.Factory fixedFactory(final ModuleRuntime.Module module,
            final List<String> events, final String id) {
        return new ModuleRuntime.Factory() {
            @Override
            public ModuleRuntime.Module create(
                    ModuleRuntime.CapabilityView capabilities) {
                events.add(id + ":create");
                return module;
            }
        };
    }

    private static Recorder recorder(List<Recorder> created, String id) {
        for (Recorder recorder : created) {
            if (recorder.id.equals(id)) {
                return recorder;
            }
        }
        throw new AssertionError("missing recorder: " + id);
    }

    private static void registrationAndScoping() {
        final ModuleRuntime.Capabilities capabilities =
                new ModuleRuntime.Capabilities();
        capabilities.register("world", "world-view");
        capabilities.register("settings", "settings-view");
        expectThrows(IllegalArgumentException.class,
                () -> capabilities.register("world", "duplicate"),
                "duplicate capability rejected");
        expectThrows(IllegalArgumentException.class,
                () -> capabilities.register("", "empty"),
                "empty capability name rejected");
        expectThrows(IllegalArgumentException.class,
                () -> capabilities.register("null-view", null),
                "null capability view rejected");

        List<String> events = new ArrayList<String>();
        List<Recorder> created = new ArrayList<Recorder>();
        final ModuleRuntime runtime = new ModuleRuntime(capabilities);
        ModuleRuntime.ModuleSpec scoped = ModuleRuntime.ModuleSpec.builder("scoped")
                .requires("world")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView view) {
                        check(view.has("world")
                                        && "world-view".equals(view.get("world")),
                                "declared capability injected");
                        check(!view.has("settings") && view.get("settings") == null,
                                "undeclared capability not exposed");
                        check(!view.has(null) && view.get(null) == null,
                                "null capability not exposed");
                        Recorder recorder = new Recorder("scoped", events, view);
                        created.add(recorder);
                        return recorder;
                    }
                })
                .build();
        runtime.register(scoped);
        expectThrows(IllegalArgumentException.class,
                () -> runtime.register(ModuleRuntime.ModuleSpec.builder("scoped")
                        .phase(ModuleRuntime.Phase.TICK)
                        .factory(factory("scoped2", events, created))
                        .build()),
                "duplicate module id rejected");
        expectThrows(IllegalArgumentException.class,
                () -> runtime.register(ModuleRuntime.ModuleSpec.builder("")
                        .phase(ModuleRuntime.Phase.TICK)
                        .factory(factory("x", events, created))
                        .build()),
                "empty module id rejected");
        expectThrows(IllegalArgumentException.class,
                () -> runtime.register(ModuleRuntime.ModuleSpec.builder("no-factory")
                        .phase(ModuleRuntime.Phase.TICK)
                        .build()),
                "missing factory rejected");
        expectThrows(IllegalArgumentException.class,
                () -> runtime.register(ModuleRuntime.ModuleSpec.builder("no-phase")
                        .factory(factory("no-phase", events, created))
                        .build()),
                "missing phase rejected");
        expectThrows(IllegalArgumentException.class,
                () -> runtime.register(ModuleRuntime.ModuleSpec.builder("empty-cap")
                        .requires("")
                        .phase(ModuleRuntime.Phase.TICK)
                        .factory(factory("empty-cap", events, created))
                        .build()),
                "empty capability requirement rejected");
        expectThrows(IllegalArgumentException.class,
                () -> ModuleRuntime.ModuleSpec.builder("null-recovery")
                        .phase(ModuleRuntime.Phase.TICK)
                        .factory(factory("null-recovery", events, created))
                        .recovery(null)
                        .build(),
                "null recovery rejected");
        expectThrows(IllegalArgumentException.class,
                () -> runtime.status("missing"),
                "unknown module status rejected");

        runtime.start();
        check(runtime.status("scoped").state == ModuleRuntime.State.ENABLED,
                "registered module becomes enabled after start");
        check(!runtime.worldActive(), "runtime starts without an active world");
        check(created.size() == 1, "module constructed once");
        expectThrows(IllegalStateException.class,
                () -> runtime.register(ModuleRuntime.ModuleSpec.builder("late")
                        .phase(ModuleRuntime.Phase.TICK)
                        .factory(factory("late", events, created))
                        .build()),
                "registration after start rejected");
    }

    private static void orderAndPhaseDispatch() {
        List<String> events = new ArrayList<String>();
        List<Recorder> created = new ArrayList<Recorder>();
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("alpha")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(factory("alpha", events, created)).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("beta")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(factory("beta", events, created)).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("gamma")
                .phase(ModuleRuntime.Phase.RENDER)
                .factory(factory("gamma", events, created)).build());
        runtime.start();
        runtime.enterWorld();
        check(events.toString().equals("[alpha:create, beta:create, gamma:create]"),
                "factories run in registration order");

        Recorder alpha = recorder(created, "alpha");
        Recorder beta = recorder(created, "beta");
        Recorder gamma = recorder(created, "gamma");
        events.clear();
        ModuleRuntime.TickContext tick = runtime.tick();
        check(events.toString().equals("[alpha:tick, beta:tick]"),
                "tick phase runs only tick modules in registration order");
        check(alpha.ticks.size() == 1 && beta.ticks.size() == 1
                        && gamma.ticks.isEmpty(),
                "tick phase filters module phases");
        check(alpha.ticks.get(0) == tick && beta.ticks.get(0) == tick,
                "tick context shared across tick modules");
        check(tick.generation == runtime.generation() && tick.tick == 1,
                "tick context carries generation and tick index");

        events.clear();
        ModuleRuntime.RenderContext render = runtime.render(0.25f);
        check(events.toString().equals("[beta:render, gamma:render]"),
                "render phase runs only render modules in registration order");
        check(alpha.renders.isEmpty() && beta.renders.size() == 1
                        && gamma.renders.size() == 1,
                "render phase filters module phases");
        check(beta.renders.get(0) == render && gamma.renders.get(0) == render,
                "render context shared across render modules");
        check(render.generation == runtime.generation() && render.frame == 1
                        && render.partialTicks == 0.25f,
                "render context carries generation frame and partial ticks");

        events.clear();
        ModuleRuntime.RenderContext second = runtime.render(0.5f);
        check(second.frame == 2 && second.generation == runtime.generation(),
                "frame index increments per render");
        check(beta.renders.get(1) == second && gamma.renders.get(1) == second,
                "second render shares its context");
    }

    private static void missingCapabilityAndRecover() {
        ModuleRuntime.Capabilities capabilities = new ModuleRuntime.Capabilities();
        capabilities.register("a", "a-view");
        List<String> events = new ArrayList<String>();
        List<Recorder> created = new ArrayList<Recorder>();
        ModuleRuntime runtime = new ModuleRuntime(capabilities);
        runtime.register(ModuleRuntime.ModuleSpec.builder("needsB")
                .requires("a", "b")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(factory("needsB", events, created)).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("ok")
                .requires("a")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(factory("ok", events, created)).build());
        runtime.start();
        runtime.enterWorld();

        ModuleRuntime.Status missing = runtime.status("needsB");
        check(missing.state == ModuleRuntime.State.UNSUPPORTED,
                "missing capability marks module unsupported");
        check("missing-capability:b".equals(missing.reason),
                "unsupported reason names the first missing capability");
        check(created.size() == 1 && "ok".equals(created.get(0).id),
                "unsupported module factory is not called");
        runtime.tick();
        runtime.render(0.5f);
        check(created.size() == 1, "unsupported module never constructed");
        check(recorder(created, "ok").ticks.size() == 1
                        && recorder(created, "ok").renders.size() == 1,
                "other modules run while one is unsupported");

        capabilities.register("b", "b-view");
        check(runtime.recover("needsB"), "recover succeeds once capability appears");
        ModuleRuntime.Status recovered = runtime.status("needsB");
        check(recovered.state == ModuleRuntime.State.ENABLED
                        && recovered.reason == null,
                "recovered module becomes enabled without reason");
        Recorder needsB = recorder(created, "needsB");
        check(needsB.capabilities.has("a") && needsB.capabilities.has("b"),
                "recovered factory receives declared capabilities only");
        runtime.tick();
        runtime.render(0.5f);
        check(needsB.ticks.size() == 1 && needsB.renders.size() == 1,
                "recovered module runs on later phases");
        check(recorder(created, "ok").ticks.size() == 2,
                "existing module keeps running after recovery");
    }

    private static void disabledPausedAndNotStarted() {
        List<String> events = new ArrayList<String>();
        List<Recorder> created = new ArrayList<Recorder>();
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("loud")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(factory("loud", events, created)).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("quiet")
                .enabled(false)
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(factory("quiet", events, created)).build());

        runtime.tick();
        runtime.render(0.5f);
        check(created.isEmpty() && events.isEmpty(),
                "pre-start tick/render construct nothing");
        check(runtime.status("loud").state == ModuleRuntime.State.PAUSED
                        && "not-started".equals(runtime.status("loud").reason),
                "enabled module before start is paused not-started");
        check(runtime.status("quiet").state == ModuleRuntime.State.DISABLED
                        && "disabled".equals(runtime.status("quiet").reason),
                "disabled descriptor starts disabled");

        runtime.start();
        runtime.enterWorld();
        check(created.size() == 1 && "loud".equals(created.get(0).id),
                "disabled module is not constructed on start");
        Recorder loud = recorder(created, "loud");
        runtime.tick();
        runtime.render(0.5f);
        check(loud.ticks.size() == 1 && loud.renders.size() == 1,
                "enabled module runs after start");

        check(runtime.setEnabled("loud", false), "disable accepted");
        check(runtime.status("loud").state == ModuleRuntime.State.DISABLED,
                "disabled module reports disabled");
        runtime.tick();
        runtime.render(0.5f);
        check(loud.ticks.size() == 1 && loud.renders.size() == 1,
                "disabled module receives zero updates");
        check(!runtime.pause("loud", "x"), "cannot pause disabled module");

        runtime.setEnabled("loud", true);
        check(runtime.status("loud").state == ModuleRuntime.State.ENABLED,
                "re-enabled module reports enabled");
        runtime.tick();
        runtime.render(0.5f);
        check(loud.ticks.size() == 2 && loud.renders.size() == 2,
                "re-enabled module resumes without reconstruction");
        check(created.size() == 1, "re-enable reuses existing module");

        check(runtime.pause("loud", "focus-lost"), "pause accepted");
        check(runtime.status("loud").state == ModuleRuntime.State.PAUSED
                        && "focus-lost".equals(runtime.status("loud").reason),
                "paused module reports pause reason");
        runtime.tick();
        runtime.render(0.5f);
        check(loud.ticks.size() == 2 && loud.renders.size() == 2,
                "paused module receives zero updates");
        check(runtime.resume("loud"), "resume accepted");
        check(runtime.status("loud").state == ModuleRuntime.State.ENABLED
                        && runtime.status("loud").reason == null,
                "resumed module clears reason");
        runtime.tick();
        runtime.render(0.5f);
        check(loud.ticks.size() == 3 && loud.renders.size() == 3,
                "resumed module runs again");
    }

    private static void faultIsolationAndRecover() {
        List<String> events = new ArrayList<String>();
        Recorder tickFail = new Recorder("tickFail", events, null);
        tickFail.tickFailures = 1;
        Recorder tickOk = new Recorder("tickOk", events, null);
        Recorder renderFail = new Recorder("renderFail", events, null);
        renderFail.renderFailures = 1;
        Recorder renderOk = new Recorder("renderOk", events, null);
        final int[] createCalls = new int[1];
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("tickFail")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(fixedFactory(tickFail, events, "tickFail")).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("tickOk")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(fixedFactory(tickOk, events, "tickOk")).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("renderFail")
                .phase(ModuleRuntime.Phase.RENDER)
                .factory(fixedFactory(renderFail, events, "renderFail")).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("renderOk")
                .phase(ModuleRuntime.Phase.RENDER)
                .factory(fixedFactory(renderOk, events, "renderOk")).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("factoryFail")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView capabilities) {
                        createCalls[0]++;
                        throw new RuntimeException("factory-boom");
                    }
                }).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("nullModule")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView capabilities) {
                        return null;
                    }
                }).build());
        runtime.start();
        runtime.enterWorld();

        ModuleRuntime.Status factoryFailed = runtime.status("factoryFail");
        check(factoryFailed.state == ModuleRuntime.State.FAILED
                        && factoryFailed.reason.contains("create:")
                        && factoryFailed.reason.contains("factory-boom"),
                "factory exception isolated with failed reason");
        ModuleRuntime.Status nullFailed = runtime.status("nullModule");
        check(nullFailed.state == ModuleRuntime.State.FAILED
                        && nullFailed.reason.contains("null-module"),
                "null module factory result fails explicitly");
        check(runtime.status("tickOk").state == ModuleRuntime.State.ENABLED,
                "other modules start after factory failure");

        runtime.tick();
        check(tickFail.ticks.size() == 1 && tickOk.ticks.size() == 1,
                "tick exception does not stop following module");
        ModuleRuntime.Status tickFailed = runtime.status("tickFail");
        check(tickFailed.state == ModuleRuntime.State.FAILED
                        && tickFailed.reason.contains("tick:")
                        && tickFailed.reason.contains("tickFail-tick-boom"),
                "tick exception records failed state and reason");
        runtime.tick();
        check(tickFail.ticks.size() == 1 && tickOk.ticks.size() == 2,
                "failed module is skipped on later ticks");

        runtime.render(0.25f);
        check(renderFail.renders.size() == 1 && renderOk.renders.size() == 1,
                "render exception does not stop following module");
        ModuleRuntime.Status renderFailed = runtime.status("renderFail");
        check(renderFailed.state == ModuleRuntime.State.FAILED
                        && renderFailed.reason.contains("render:")
                        && renderFailed.reason.contains("renderFail-render-boom"),
                "render exception records failed state and reason");
        runtime.render(0.25f);
        check(renderFail.renders.size() == 1 && renderOk.renders.size() == 2,
                "failed render module is skipped on later frames");
        check(tickFail.renders.isEmpty(),
                "tick-failed module does not render while failed");

        check(runtime.recover("tickFail"), "recover failed module");
        check(runtime.status("tickFail").state == ModuleRuntime.State.ENABLED
                        && runtime.status("tickFail").reason == null,
                "recovered module state cleared");
        check(tickFail.resetCalls == 1 && tickFail.leaveCalls == 0,
                "recover calls module reset hook instead of leave");
        runtime.tick();
        check(tickFail.ticks.size() == 2 && tickOk.ticks.size() == 3,
                "recovered module runs and others continue");

        check(runtime.recover("renderFail"), "recover failed render module");
        check(renderFail.resetCalls == 1,
                "render failure recover calls reset hook");
        runtime.render(0.25f);
        check(renderFail.renders.size() == 2 && renderOk.renders.size() == 3,
                "recovered render module resumes");

        check(!runtime.recover("factoryFail"), "factory failure stays failed");
        check(createCalls[0] == 2,
                "recover retries failed factory once");
        check(runtime.status("factoryFail").state == ModuleRuntime.State.FAILED,
                "retry failure keeps failed state");
        check(runtime.recover("tickOk"), "recovering healthy module is no-op");
        check(tickOk.leaveCalls == 0 && tickOk.resetCalls == 0,
                "healthy module recover calls no hook");
    }

    private static void leaveWorldAndStaleContext() {
        List<String> events = new ArrayList<String>();
        Recorder a = new Recorder("a", events, null);
        Recorder b = new Recorder("b", events, null);
        b.leaveFailures = 1;
        Recorder c = new Recorder("c", events, null);
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("a")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(fixedFactory(a, events, "a")).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("b")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(fixedFactory(b, events, "b")).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("c")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(fixedFactory(c, events, "c")).build());
        runtime.start();
        check(!runtime.worldActive(), "world starts inactive");
        runtime.enterWorld();
        check(runtime.worldActive(), "enterWorld activates world");
        ModuleRuntime.TickContext firstTick = runtime.tick();
        ModuleRuntime.RenderContext oldContext = runtime.render(0.5f);
        check(firstTick.generation == runtime.generation()
                        && oldContext.generation == runtime.generation()
                        && oldContext.frame == 1,
                "initial contexts share world generation");
        check(a.renders.size() == 1 && b.renders.size() == 1
                        && c.renders.size() == 1,
                "all render modules ran before leave");

        events.clear();
        runtime.leaveWorld();
        check(!runtime.worldActive(), "leaveWorld deactivates world");
        check(runtime.generation() > firstTick.generation,
                "leave increments generation");
        check(a.leaveCalls == 1 && b.leaveCalls == 1 && c.leaveCalls == 1,
                "leave notifies all active modules");
        check(events.toString().equals("[a:leave, b:leave, c:leave]"),
                "leave isolation continues past module exception");
        check(runtime.status("b").state == ModuleRuntime.State.FAILED
                        && runtime.status("b").reason.contains("leave:")
                        && runtime.status("b").reason.contains("b-leave-boom"),
                "leave exception marks failed with reason");
        check(runtime.status("a").state == ModuleRuntime.State.ENABLED
                        && runtime.status("c").state == ModuleRuntime.State.ENABLED,
                "other modules stay enabled after leave exception");

        events.clear();
        check(!runtime.render(oldContext),
                "stale render context generation rejected");
        runtime.tick();
        runtime.render(0.25f);
        check(a.ticks.size() == 1 && b.ticks.size() == 1
                        && c.ticks.size() == 1 && a.renders.size() == 1
                        && b.renders.size() == 1 && c.renders.size() == 1
                        && events.isEmpty(),
                "inactive world skips tick and render dispatch");

        long afterLeaveGeneration = runtime.generation();
        runtime.enterWorld();
        check(runtime.worldActive()
                        && runtime.generation() > afterLeaveGeneration,
                "enter after leave advances generation");
        check(b.resetCalls == 1 && b.leaveCalls == 1
                        && runtime.status("b").state == ModuleRuntime.State.ENABLED,
                "world entry resets failed module through reset hook");
        check(events.toString().equals("[b:reset]"),
                "world entry does not call leave on clean modules");

        events.clear();
        ModuleRuntime.TickContext afterLeaveTick = runtime.tick();
        check(afterLeaveTick.generation == runtime.generation()
                        && a.ticks.size() == 2 && b.ticks.size() == 2
                        && c.ticks.size() == 2,
                "tick resumes in new world generation");
        ModuleRuntime.RenderContext fresh = runtime.render(0.25f);
        check(fresh.generation == runtime.generation()
                        && fresh.frame > oldContext.frame,
                "fresh render uses new generation");
        check(a.renders.get(1) == fresh && b.renders.get(1) == fresh
                        && c.renders.get(1) == fresh,
                "fresh render shares context after enter");
        check(!runtime.render(oldContext),
                "old render still rejected in new generation");

        events.clear();
        long beforeSwitch = runtime.generation();
        int leaveBeforeSwitch = a.leaveCalls;
        runtime.enterWorld();
        check(runtime.worldActive() && runtime.generation() > beforeSwitch
                        && a.leaveCalls == leaveBeforeSwitch + 1,
                "direct A to B world switch advances generation and resets");
        check(events.toString().equals("[a:leave, b:leave, c:leave]"),
                "direct world switch runs leave hooks on all active modules");
        check(!runtime.render(fresh),
                "pre-switch render context rejected");
        ModuleRuntime.RenderContext switched = runtime.render(0.5f);
        check(switched.generation == runtime.generation()
                        && a.renders.get(2) == switched,
                "render resumes after direct world switch");
    }

    private static void cleanupAndShutdown() {
        List<String> events = new ArrayList<String>();
        Recorder a = new Recorder("a", events, null);
        Recorder b = new Recorder("b", events, null);
        Recorder c = new Recorder("c", events, null);
        final int[] cleanups = new int[3];
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("a")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(fixedFactory(a, events, "a"))
                .cleanup(new Runnable() {
                    @Override
                    public void run() {
                        cleanups[0]++;
                    }
                }).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("b")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(fixedFactory(b, events, "b"))
                .cleanup(new Runnable() {
                    @Override
                    public void run() {
                        cleanups[1]++;
                        throw new RuntimeException("cleanup-boom");
                    }
                }).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("c")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(fixedFactory(c, events, "c"))
                .cleanup(new Runnable() {
                    @Override
                    public void run() {
                        cleanups[2]++;
                    }
                }).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("unsupported")
                .requires("absent")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(fixedFactory(new Recorder("unsupported", events, null),
                        events, "unsupported"))
                .cleanup(new Runnable() {
                    @Override
                    public void run() {
                        cleanups[2] += 100;
                    }
                }).build());
        runtime.start();
        runtime.enterWorld();
        runtime.tick();
        runtime.shutdown();
        check(cleanups[0] == 1 && cleanups[1] == 1 && cleanups[2] == 1,
                "shutdown runs every cleanup once and isolates failures");
        check(runtime.status("a").state == ModuleRuntime.State.DISABLED
                        && "stopped".equals(runtime.status("a").reason),
                "shutdown marks clean module stopped");
        check(runtime.status("b").state == ModuleRuntime.State.FAILED
                        && runtime.status("b").reason.contains("cleanup:")
                        && runtime.status("b").reason.contains("cleanup-boom"),
                "cleanup failure records failed reason");
        int ticksBefore = a.ticks.size();
        runtime.tick();
        runtime.render(0.5f);
        check(a.ticks.size() == ticksBefore,
                "shutdown stops module updates");
        runtime.shutdown();
        check(cleanups[0] == 1 && cleanups[1] == 1 && cleanups[2] == 1,
                "second shutdown does not repeat cleanup");
    }

    private static void failedToggleRequiresRecover() {
        List<String> events = new ArrayList<String>();
        Recorder module = new Recorder("m", events, null);
        module.tickFailures = 1;
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("m")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(fixedFactory(module, events, "m")).build());
        runtime.start();
        runtime.enterWorld();
        runtime.tick();
        check(runtime.status("m").state == ModuleRuntime.State.FAILED
                        && runtime.status("m").reason.contains("m-tick-boom"),
                "module fails on first tick");

        check(runtime.setEnabled("m", false), "disable failed module accepted");
        check(runtime.status("m").state == ModuleRuntime.State.DISABLED
                        && "disabled".equals(runtime.status("m").reason),
                "failed module reports disabled while off");
        runtime.tick();
        check(module.ticks.size() == 1, "disabled module does not update");

        check(!runtime.setEnabled("m", true),
                "re-enabling failed module is refused");
        ModuleRuntime.Status restored = runtime.status("m");
        check(restored.state == ModuleRuntime.State.FAILED
                        && restored.reason.contains("m-tick-boom"),
                "failed reason survives disable/enable toggle");
        runtime.tick();
        check(module.ticks.size() == 1,
                "failed module stays skipped until explicit recover");

        check(runtime.recover("m"), "explicit recover clears preserved failure");
        check(module.resetCalls == 1
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "recover calls reset hook on preserved failure");
        runtime.tick();
        check(module.ticks.size() == 2, "recovered module updates again");

        module.tickFailures = 1;
        runtime.tick();
        check(runtime.status("m").state == ModuleRuntime.State.FAILED,
                "second failure recorded");
        runtime.leaveWorld();
        check(!runtime.worldActive() && module.resetCalls == 2
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "leave world resets failed module");
        runtime.tick();
        check(module.ticks.size() == 3, "left world does not update modules");
        runtime.enterWorld();
        runtime.tick();
        check(module.ticks.size() == 4, "enter world resumes updates");

        module.tickFailures = 1;
        runtime.tick();
        module.resetFailures = 1;
        check(!runtime.recover("m"), "reset exception blocks recovery");
        ModuleRuntime.Status resetFailed = runtime.status("m");
        check(resetFailed.state == ModuleRuntime.State.FAILED
                        && resetFailed.reason.contains("recover:")
                        && resetFailed.reason.contains("m-reset-boom"),
                "reset failure keeps failed state with reason");
        check(runtime.recover("m"), "second recover succeeds");
        check(module.resetCalls == 4,
                "each recover invokes reset hook");
        runtime.tick();
        check(module.ticks.size() == 6, "module resumes after reset recovery");
    }

    private static void dispatchContextAndOwnerThread() {
        List<String> events = new ArrayList<String>();
        Recorder module = new Recorder("m", events, null);
        final ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("m")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(fixedFactory(module, events, "m")).build());
        runtime.start();
        runtime.enterWorld();

        Object tickDispatch = "tick-dispatch";
        ModuleRuntime.TickContext tick = runtime.tick(tickDispatch);
        check(tick.dispatch == tickDispatch && module.ticks.size() == 1
                        && module.ticks.get(0).dispatch == tickDispatch,
                "tick(Object) dispatch reaches modules");
        ModuleRuntime.TickContext plainTick = runtime.tick();
        check(plainTick.dispatch == null && module.ticks.size() == 2
                        && module.ticks.get(1).dispatch == null,
                "tick() exposes null dispatch");

        Object renderDispatch = "render-dispatch";
        ModuleRuntime.RenderContext render = runtime.render(0.25f, renderDispatch);
        check(render.dispatch == renderDispatch && render.partialTicks == 0.25f
                        && module.renders.size() == 1
                        && module.renders.get(0).dispatch == renderDispatch,
                "render(float, Object) dispatch reaches modules");
        ModuleRuntime.RenderContext plainRender = runtime.render(0.5f);
        check(plainRender.dispatch == null && module.renders.size() == 2
                        && module.renders.get(1).dispatch == null,
                "render(float) exposes null dispatch");

        ModuleRuntime.RenderContext supplied = new ModuleRuntime.RenderContext(
                runtime.generation(), plainRender.frame + 1, 0.75f, renderDispatch);
        check(runtime.render(supplied) && module.renders.size() == 3
                        && module.renders.get(2) == supplied
                        && module.renders.get(2).dispatch == renderDispatch,
                "render(RenderContext) preserves dispatch");
        ModuleRuntime.RenderContext stale = new ModuleRuntime.RenderContext(
                runtime.generation() - 1, 1, 0.0f, renderDispatch);
        check(!runtime.render(stale) && module.renders.size() == 3,
                "stale generation still rejected without module calls");

        long tickSequenceBefore = runtime.tick().tick;
        long frameSequenceBefore = runtime.render(0.0f).frame;
        final int moduleTicksBefore = module.ticks.size();
        final int moduleRendersBefore = module.renders.size();
        final Throwable[] failures = new Throwable[2];
        Thread other = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    runtime.tick();
                } catch (Throwable error) {
                    failures[0] = error;
                }
                try {
                    runtime.render(0.5f);
                } catch (Throwable error) {
                    failures[1] = error;
                }
            }
        });
        other.start();
        try {
            other.join(2000L);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted joining other thread", error);
        }
        check(!other.isAlive(), "cross-thread caller finished");
        check(failures[0] instanceof IllegalStateException
                        && "module runtime must be used on its owner thread"
                                .equals(failures[0].getMessage()),
                "cross-thread tick rejected with owner message");
        check(failures[1] instanceof IllegalStateException
                        && "module runtime must be used on its owner thread"
                                .equals(failures[1].getMessage()),
                "cross-thread render rejected with owner message");
        check(module.ticks.size() == moduleTicksBefore
                        && module.renders.size() == moduleRendersBefore,
                "cross-thread calls do not invoke modules");

        ModuleRuntime.TickContext afterTick = runtime.tick(tickDispatch);
        check(afterTick.tick == tickSequenceBefore + 1
                        && afterTick.dispatch == tickDispatch
                        && module.ticks.get(moduleTicksBefore).dispatch == tickDispatch,
                "owner thread resumes tick and counter advances once");
        ModuleRuntime.RenderContext afterRender =
                runtime.render(0.25f, renderDispatch);
        check(afterRender.frame == frameSequenceBefore + 1
                        && afterRender.dispatch == renderDispatch
                        && module.renders.get(moduleRendersBefore).dispatch
                                == renderDispatch,
                "owner thread resumes render and counter advances once");
    }

    private static void recoveryStrategyAndFaultBoundary() {
        List<String> events = new ArrayList<String>();
        Recorder explicit = new Recorder("explicit", events, null);
        explicit.tickFailures = 1;
        Recorder nextTick = new Recorder("nextTick", events, null);
        nextTick.tickFailures = 1;
        Recorder nextRender = new Recorder("nextRender", events, null);
        nextRender.renderFailures = 1;
        FaultRecorder faults = new FaultRecorder();
        ModuleRuntime runtime = new ModuleRuntime(
                new ModuleRuntime.Capabilities(), faults);
        runtime.register(ModuleRuntime.ModuleSpec.builder("explicit")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(fixedFactory(explicit, events, "explicit")).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("nextTick")
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(fixedFactory(nextTick, events, "nextTick")).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("nextRender")
                .phase(ModuleRuntime.Phase.RENDER)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(fixedFactory(nextRender, events, "nextRender")).build());
        runtime.start();
        runtime.enterWorld();
        runtime.recoverDue();
        check(faults.entries.isEmpty(), "healthy boundary reports no faults");

        runtime.tick();
        check(runtime.status("explicit").state == ModuleRuntime.State.FAILED
                        && runtime.status("nextTick").state == ModuleRuntime.State.FAILED,
                "tick failures mark both strategies failed");
        check(faults.entries.isEmpty(),
                "fault listener only runs at the recovery boundary");
        runtime.recoverDue();
        check(runtime.status("explicit").state == ModuleRuntime.State.FAILED
                        && explicit.resetCalls == 0 && explicit.ticks.size() == 1,
                "explicit strategy stays failed until explicit recover");
        check(runtime.status("nextTick").state == ModuleRuntime.State.ENABLED
                        && nextTick.resetCalls == 1 && nextTick.ticks.size() == 1,
                "next-tick strategy resets once and becomes enabled");
        check(faults.entries.size() == 2
                        && reported(faults.entries, "explicit", false)
                        && reported(faults.entries, "nextTick", true),
                "boundary reports retry flag per strategy");
        check(faults.entries.get(0).contains("explicit-tick-boom")
                        && faults.entries.get(1).contains("nextTick-tick-boom"),
                "boundary reports failure reasons");

        runtime.recoverDue();
        check(faults.entries.size() == 2 && nextTick.resetCalls == 1,
                "same failed reason is reported once and enabled clears silently");
        runtime.tick();
        check(nextTick.ticks.size() == 2 && explicit.ticks.size() == 1,
                "next-tick module resumes on the following tick");

        check(runtime.recover("explicit"), "explicit recover clears default failure");
        runtime.tick();
        check(explicit.ticks.size() == 2, "explicit module resumes after recover");
        runtime.recoverDue();
        explicit.tickFailures = 1;
        runtime.tick();
        runtime.recoverDue();
        check(faults.entries.size() == 3
                        && faults.entries.get(2).startsWith("explicit:")
                        && faults.entries.get(2).endsWith(":false"),
                "failure after enabled boundary is reported again");
        runtime.recover("explicit");

        runtime.render(0.25f);
        check(runtime.status("nextRender").state == ModuleRuntime.State.FAILED
                        && nextRender.renders.size() == 1,
                "render failure marks next-tick module failed");
        runtime.render(0.25f);
        check(nextRender.renders.size() == 1,
                "failed render module is skipped before recovery");
        runtime.recoverDue();
        check(runtime.status("nextRender").state == ModuleRuntime.State.ENABLED
                        && nextRender.resetCalls == 1
                        && nextRender.renders.size() == 1,
                "next-tick boundary recovers render failure without rendering");
        check(faults.entries.size() == 4
                        && reported(faults.entries, "nextRender", true),
                "render failure reported with retry next tick");
        runtime.render(0.25f);
        check(nextRender.renders.size() == 2,
                "recovered render module resumes on the next frame");
        runtime.recoverDue();
        check(faults.entries.size() == 4,
                "recovered render module clears reported fault silently");
    }

    private static void nextTickResetFailuresAndDedup() {
        List<String> events = new ArrayList<String>();
        Recorder module = new Recorder("m", events, null);
        module.tickFailures = 1;
        FaultRecorder faults = new FaultRecorder();
        ModuleRuntime runtime = new ModuleRuntime(
                new ModuleRuntime.Capabilities(), faults);
        runtime.register(ModuleRuntime.ModuleSpec.builder("m")
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(fixedFactory(module, events, "m")).build());
        runtime.start();
        runtime.enterWorld();
        runtime.tick();
        check(runtime.status("m").state == ModuleRuntime.State.FAILED,
                "initial tick failure recorded");

        module.resetFailures = 2;
        runtime.recoverDue();
        ModuleRuntime.Status resetFailed = runtime.status("m");
        check(resetFailed.state == ModuleRuntime.State.FAILED
                        && resetFailed.reason.contains("recover:")
                        && resetFailed.reason.contains("m-reset-boom"),
                "boundary reset failure keeps failed state with recover reason");
        check(faults.entries.size() == 1
                        && faults.entries.get(0).contains("m-tick-boom")
                        && faults.entries.get(0).endsWith(":true"),
                "tick failure reported before reset attempt");
        runtime.recoverDue();
        check(faults.entries.size() == 2
                        && faults.entries.get(1).contains("recover:")
                        && faults.entries.get(1).contains("m-reset-boom"),
                "changed reset reason reported on next boundary");
        runtime.recoverDue();
        check(faults.entries.size() == 2 && module.resetCalls == 3
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "same reset reason is reported once and later reset succeeds");
        runtime.recoverDue();
        check(faults.entries.size() == 2,
                "boundary observes enabled and clears reported fault");
        runtime.tick();
        check(module.ticks.size() == 2
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "recovered module ticks successfully");

        module.tickFailures = 1;
        runtime.tick();
        runtime.recoverDue();
        check(faults.entries.size() == 3
                        && faults.entries.get(2).contains("m-tick-boom")
                        && faults.entries.get(2).endsWith(":true")
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "same failure after enabled boundary reports again and recovers");
    }

    private static void nextTickFactoryRetryAndWorldGates() {
        List<String> events = new ArrayList<String>();
        final Recorder created = new Recorder("factory", events, null);
        final int[] createCalls = new int[1];
        ModuleRuntime.Factory flaky = new ModuleRuntime.Factory() {
            @Override
            public ModuleRuntime.Module create(
                    ModuleRuntime.CapabilityView capabilities) {
                createCalls[0]++;
                events.add("factory:create");
                if (createCalls[0] <= 2) {
                    throw new RuntimeException("factory-boom");
                }
                return created;
            }
        };
        Recorder left = new Recorder("left", events, null);
        left.tickFailures = 1;
        FaultRecorder faults = new FaultRecorder();
        ModuleRuntime runtime = new ModuleRuntime(
                new ModuleRuntime.Capabilities(), faults);
        runtime.register(ModuleRuntime.ModuleSpec.builder("factory")
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(flaky).build());
        runtime.register(ModuleRuntime.ModuleSpec.builder("left")
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(fixedFactory(left, events, "left")).build());
        runtime.start();
        check(createCalls[0] == 1
                        && runtime.status("factory").state == ModuleRuntime.State.FAILED,
                "factory failure marks module failed at start");
        runtime.recoverDue();
        check(faults.entries.isEmpty() && createCalls[0] == 1
                        && runtime.status("factory").state == ModuleRuntime.State.FAILED,
                "boundary without active world neither reports nor retries");
        runtime.enterWorld();
        runtime.recoverDue();
        check(createCalls[0] == 2 && faults.entries.size() == 1
                        && reported(faults.entries, "factory", true)
                        && runtime.status("factory").state == ModuleRuntime.State.FAILED,
                "active boundary reports and retries factory once");
        runtime.recoverDue();
        check(createCalls[0] == 3 && faults.entries.size() == 1
                        && runtime.status("factory").state == ModuleRuntime.State.ENABLED,
                "next boundary retries factory once and enables module");
        runtime.recoverDue();
        check(createCalls[0] == 3 && faults.entries.size() == 1,
                "factory recovery clears reported fault on next boundary");
        runtime.tick();
        check(created.ticks.size() == 1, "recovered factory module ticks");

        runtime.tick();
        check(runtime.status("left").state == ModuleRuntime.State.FAILED,
                "second module tick failure recorded");
        left.resetFailures = 1;
        runtime.leaveWorld();
        check(runtime.status("left").state == ModuleRuntime.State.FAILED
                        && left.resetCalls == 1,
                "leave world reset failure keeps module failed");
        int faultsBefore = faults.entries.size();
        runtime.recoverDue();
        check(faults.entries.size() == faultsBefore && left.resetCalls == 1
                        && runtime.status("left").state == ModuleRuntime.State.FAILED,
                "boundary after leaving world neither reports nor recovers");
    }

    private static void leaveEnterClearsReportedFault() {
        List<String> events = new ArrayList<String>();
        Recorder module = new Recorder("m", events, null);
        module.tickFailures = 1;
        FaultRecorder faults = new FaultRecorder();
        ModuleRuntime runtime = new ModuleRuntime(
                new ModuleRuntime.Capabilities(), faults);
        runtime.register(ModuleRuntime.ModuleSpec.builder("m")
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(fixedFactory(module, events, "m")).build());
        runtime.start();
        runtime.enterWorld();
        runtime.tick();
        runtime.recoverDue();
        check(faults.entries.size() == 1 && module.resetCalls == 1
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "failure reported and recovered before leave");
        runtime.leaveWorld();
        runtime.enterWorld();
        runtime.recoverDue();
        check(faults.entries.size() == 1
                        && module.leaveCalls == 1
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "leave/enter boundary clears reported fault silently");
        module.tickFailures = 1;
        runtime.tick();
        runtime.recoverDue();
        check(faults.entries.size() == 2
                        && faults.entries.get(1).contains("m-tick-boom")
                        && faults.entries.get(1).endsWith(":true")
                        && module.resetCalls == 2
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "same reason reports again after leave/enter boundary");
    }

    private static void listenerFailureAndOwnerThread() {
        List<String> events = new ArrayList<String>();
        Recorder module = new Recorder("m", events, null);
        module.tickFailures = 1;
        FaultRecorder faults = new FaultRecorder();
        faults.throwOnNext = true;
        final ModuleRuntime runtime = new ModuleRuntime(
                new ModuleRuntime.Capabilities(), faults);
        runtime.register(ModuleRuntime.ModuleSpec.builder("m")
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(fixedFactory(module, events, "m")).build());
        runtime.start();
        runtime.enterWorld();
        runtime.tick();
        runtime.recoverDue();
        check(faults.entries.size() == 1 && module.resetCalls == 1
                        && runtime.status("m").state == ModuleRuntime.State.ENABLED,
                "listener exception does not interrupt recovery");

        final Throwable[] failure = new Throwable[1];
        Thread other = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    runtime.recoverDue();
                } catch (Throwable error) {
                    failure[0] = error;
                }
            }
        });
        other.start();
        try {
            other.join(2000L);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted joining other thread", error);
        }
        check(!other.isAlive(), "cross-thread recoverDue caller finished");
        check(failure[0] instanceof IllegalStateException
                        && "module runtime must be used on its owner thread"
                                .equals(failure[0].getMessage()),
                "cross-thread recoverDue rejected with owner message");
    }

    private static void shutdownRestartRejectsOldContext() {
        List<String> events = new ArrayList<String>();
        List<Recorder> created = new ArrayList<Recorder>();
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("resume")
                .phase(ModuleRuntime.Phase.TICK, ModuleRuntime.Phase.RENDER)
                .factory(factory("resume", events, created)).build());
        runtime.start();
        runtime.enterWorld();
        Recorder first = created.get(0);
        ModuleRuntime.RenderContext oldContext = runtime.render(0.5f);
        check(first.renders.size() == 1 && runtime.worldActive(),
                "first instance renders before shutdown");

        long beforeShutdown = runtime.generation();
        runtime.shutdown();
        check(runtime.generation() > beforeShutdown,
                "shutdown advances generation epoch");
        check(!runtime.render(oldContext),
                "old render rejected while stopped");

        runtime.start();
        check(runtime.generation() > beforeShutdown,
                "restart advances generation epoch");
        check(created.size() == 2 && created.get(1) != first,
                "restart constructs a new module instance");
        check(runtime.status("resume").state == ModuleRuntime.State.ENABLED
                        && !runtime.worldActive(),
                "restart needs an active world");
        check(!runtime.render(oldContext),
                "old render rejected after restart before enter");

        runtime.enterWorld();
        check(!runtime.render(oldContext),
                "old render rejected after restart enters world");
        Recorder second = created.get(1);
        check(second.renders.isEmpty(),
                "old context never reaches restarted module");
        ModuleRuntime.RenderContext fresh = runtime.render(0.5f);
        check(runtime.render(fresh),
                "current context accepted after restart");
        check(fresh.generation == runtime.generation()
                        && first.renders.size() == 1
                        && second.renders.size() == 2
                        && second.renders.get(0) == fresh,
                "restarted module renders with new generation");
    }
}
