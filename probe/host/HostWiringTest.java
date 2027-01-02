package nocturne;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Pure checks for the Fabric/Forge host inventory wiring and module loop helpers. */
public final class HostWiringTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) throws Exception {
        sinkAndLogFault();
        hudGuard();
        stealerBridge();
        invManagerBridge();
        registerResets();
        moduleHostLoopNullSafe();
        moduleHostLoopLifecycle();
        recoverInventoryModules();
        moduleHostLoopRecoveryOrder();
        moduleHostLoopWorldGuard();
        System.out.println("HostWiringTest passed: " + checks + " checks");
    }

    private static final class Source implements InventoryCapabilities.Source {
        InventoryCapabilities.WindowKind kind = InventoryCapabilities.WindowKind.NONE;
        int size;
        int windowId = -1;
        final List<InventoryCapabilities.Write> writes =
                new ArrayList<InventoryCapabilities.Write>();

        void open(InventoryCapabilities.WindowKind kind, int size, int windowId) {
            this.kind = kind;
            this.size = size;
            this.windowId = windowId;
        }

        @Override
        public InventoryCapabilities.Observation observe() {
            InventoryCapabilities.Window window = null;
            if (kind != InventoryCapabilities.WindowKind.NONE) {
                InventoryCapabilities.Item[] slots =
                        new InventoryCapabilities.Item[size];
                for (int i = 0; i < slots.length; i++) {
                    slots[i] = InventoryCapabilities.Item.EMPTY;
                }
                window = new InventoryCapabilities.Window(kind, "fixture", windowId,
                        kind == InventoryCapabilities.WindowKind.CHEST ? size / 9 : 4,
                        size, "Chest", "container.chest", slots);
            }
            return new InventoryCapabilities.Observation(true, true, true, true,
                    1L, "world-1", window, InventoryCapabilities.emptyPlayerSlots());
        }

        @Override
        public void execute(InventoryCapabilities.Write write) {
            writes.add(write);
        }
    }

    private static final class RecordingSink implements InventoryCapabilities.Sink {
        final List<String> tokens = new ArrayList<String>();
        final List<String> logs = new ArrayList<String>();

        @Override
        public void runtime(String id, String token) {
            tokens.add(id + ":" + token);
        }

        @Override
        public void log(String message) {
            logs.add(message);
        }
    }

    private static final class Fixture {
        final Source source = new Source();
        final RecordingSink sink = new RecordingSink();
        final InventoryRuntime runtime = new InventoryRuntime(source, sink);

        Fixture open(InventoryCapabilities.WindowKind kind, int size) {
            source.open(kind, size, 1);
            runtime.observe(source.observe());
            return this;
        }
    }

    private static String captureStdout(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8).trim();
    }

    private static void sinkAndLogFault() throws InterruptedException {
        final InventoryCapabilities.Sink disabled = HostInventoryWiring.sink(null);
        String log = captureStdout(new Runnable() {
            @Override
            public void run() {
                disabled.runtime("names", "active");
                disabled.log("[Nocturne] hello");
            }
        });
        check("[Nocturne] hello".equals(log), "null settings sink keeps stdout logging");

        final Settings[] holder = new Settings[1];
        Thread creator = new Thread(new Runnable() {
            @Override
            public void run() {
                holder[0] = new Settings(Paths.get("."));
            }
        });
        creator.start();
        creator.join();
        boolean forwarded = false;
        try {
            HostInventoryWiring.sink(holder[0]).runtime("names", "active");
        } catch (IllegalStateException expected) {
            forwarded = true;
        }
        check(forwarded, "non-null settings sink forwards to Settings.runtime");

        Fixture fixture = new Fixture();
        HostInventoryWiring.logFault(fixture.runtime, "stealer", "boom", true);
        HostInventoryWiring.logFault(fixture.runtime, "names", "plain", false);
        check(fixture.sink.logs.size() == 2, "runtime logFault emits one log per call");
        check("[Nocturne] stealer module fault: boom (retry next tick)"
                .equals(fixture.sink.logs.get(0)), "retry suffix formatting");
        check("[Nocturne] names module fault: plain"
                .equals(fixture.sink.logs.get(1)), "plain fault formatting");

        String direct = captureStdout(new Runnable() {
            @Override
            public void run() {
                HostInventoryWiring.logFault(null, "hud", "no-runtime", false);
            }
        });
        check("[Nocturne] hud module fault: no-runtime".equals(direct),
                "null runtime logFault falls back to stdout");
    }

    private static void hudGuard() {
        Fixture fixture = new Fixture();
        HudCapabilities.InventoryGuard guard =
                HostInventoryWiring.hudGuard(fixture.runtime);
        check(!guard.inventoryFaulted(), "hud guard starts healthy");
        guard.inventoryFault(new RuntimeException("hud-boom"));
        check(guard.inventoryFaulted(), "hud guard reports HUD_INVENTORY fault");
        check(fixture.sink.logs.size() == 1
                && "[Nocturne] hudInventory fault: RuntimeException: hud-boom"
                .equals(fixture.sink.logs.get(0)), "hud fault logged through runtime sink");
        check(fixture.sink.tokens.contains("hudInventory:module-failed"),
                "hud fault reports module-failed token");
        guard.inventoryFault(new RuntimeException("second"));
        check(fixture.sink.logs.size() == 1, "repeated hud fault stays isolated");
    }

    private static void stealerBridge() {
        Fixture fixture = new Fixture().open(
                InventoryCapabilities.WindowKind.CHEST, 27);
        InventoryRuntime runtime = fixture.runtime;
        StealerCapabilities.RuntimeBridge bridge =
                HostInventoryWiring.stealerBridge(runtime);
        check(bridge.generation() == runtime.generation(), "stealer generation forwarded");
        check(!bridge.pendingConfirmation(), "stealer pending forwarded");
        bridge.state("active");
        check(fixture.sink.tokens.contains("stealer:active"), "stealer state reported");
        long generation = runtime.generation();
        check(bridge.take(0, generation), "stealer take accepts current generation");
        check(!bridge.take(0, generation - 1), "stealer take rejects stale generation");

        Fixture closeFixture = new Fixture().open(
                InventoryCapabilities.WindowKind.CHEST, 27);
        StealerCapabilities.RuntimeBridge closing =
                HostInventoryWiring.stealerBridge(closeFixture.runtime);
        long closeGeneration = closeFixture.runtime.generation();
        check(closing.close(closeGeneration), "stealer close accepts open window");
        check(!closing.close(closeGeneration + 7), "stealer close rejects stale generation");
    }

    private static void invManagerBridge() {
        Fixture fixture = new Fixture().open(
                InventoryCapabilities.WindowKind.CHEST, 27);
        InventoryRuntime runtime = fixture.runtime;
        InvManagerCapabilities.RuntimeBridge bridge =
                HostInventoryWiring.invManagerBridge(runtime);
        check(bridge.generation() == runtime.generation(), "invmanager generation forwarded");
        check(!bridge.pendingConfirmation(), "invmanager pending forwarded");
        bridge.state("idle");
        check(fixture.sink.tokens.contains("invManager:idle"), "invmanager state reported");
        long generation = runtime.generation();
        check(bridge.click(0, 0, 0, generation), "click accepts current generation");
        check(!bridge.click(0, 0, 0, generation - 1), "click rejects stale generation");

        Fixture expectedFixture = new Fixture().open(
                InventoryCapabilities.WindowKind.CHEST, 27);
        InvManagerCapabilities.RuntimeBridge expectedBridge =
                HostInventoryWiring.invManagerBridge(expectedFixture.runtime);
        long expectedGeneration = expectedFixture.runtime.generation();
        nocturne.player.InvManager.Stack[] player =
                new nocturne.player.InvManager.Stack[36];
        for (int i = 0; i < player.length; i++) {
            player[i] = nocturne.player.InvManager.Stack.empty();
        }
        check(expectedBridge.click(0, 0, 0, expectedGeneration, player),
                "click with expected player accepts current generation");
        check(!expectedBridge.click(0, 0, 0, expectedGeneration - 1, player),
                "click with expected player rejects stale generation");
    }

    private static void registerResets() {
        Fixture fixture = new Fixture();
        final int[] calls = new int[3];
        HostInventoryWiring.registerResets(fixture.runtime,
                new Runnable() {
                    @Override
                    public void run() {
                        calls[0]++;
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        calls[1]++;
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        calls[2]++;
                    }
                });
        fixture.runtime.fault(InventoryRuntime.Module.STEALER,
                new RuntimeException("stealer"), null);
        fixture.runtime.fault(InventoryRuntime.Module.INV_MANAGER,
                new RuntimeException("invmanager"), null);
        fixture.runtime.fault(InventoryRuntime.Module.HUD_INVENTORY,
                new RuntimeException("hud"), null);
        check(calls[0] == 1 && calls[1] == 1 && calls[2] == 1,
                "each module reset routed to its callback");

        Fixture noHud = new Fixture();
        final int[] other = new int[2];
        HostInventoryWiring.registerResets(noHud.runtime,
                new Runnable() {
                    @Override
                    public void run() {
                        other[0]++;
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        other[1]++;
                    }
                }, null);
        noHud.runtime.fault(InventoryRuntime.Module.HUD_INVENTORY,
                new RuntimeException("hud"), null);
        check(noHud.runtime.isFaulted(InventoryRuntime.Module.HUD_INVENTORY),
                "null hud reset still marks HUD_INVENTORY faulted");
        check(other[0] == 0 && other[1] == 0,
                "null hud reset does not invoke stealer/invmanager callbacks");
    }

    private static void moduleHostLoopNullSafe() {
        ModuleHostLoop loop = new ModuleHostLoop(null, null);
        loop.sync(new Object(), true);
        loop.tick(new Object(), true);
        loop.leave();
        loop.tick(null, false);
    }

    private static final class LabelRecorder implements ModuleRuntime.Module {
        final String label;
        final List<String> events;
        boolean failNext;
        boolean resetThrows;
        int resetCalls;

        LabelRecorder(String label, List<String> events) {
            this.label = label;
            this.events = events;
        }

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            events.add(label + "-tick");
            if (failNext) {
                failNext = false;
                throw new RuntimeException(label + "-tick-boom");
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
        }

        @Override
        public void leaveWorld() {
            events.add(label + "-leave");
        }

        @Override
        public void reset() {
            resetCalls++;
            events.add(label + "-reset");
            if (resetThrows) {
                throw new RuntimeException(label + "-reset-boom");
            }
        }
    }

    private static ModuleRuntime runtimeWithModules(String[] ids,
            ModuleRuntime.Module[] modules, ModuleRuntime.Recovery[] recoveries) {
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        for (int i = 0; i < ids.length; i++) {
            final ModuleRuntime.Module module = modules[i];
            runtime.register(ModuleRuntime.ModuleSpec.builder(ids[i])
                    .phase(ModuleRuntime.Phase.TICK)
                    .recovery(recoveries[i])
                    .factory(new ModuleRuntime.Factory() {
                        @Override
                        public ModuleRuntime.Module create(
                                ModuleRuntime.CapabilityView capabilities) {
                            return module;
                        }
                    })
                    .build());
        }
        runtime.start();
        return runtime;
    }

    private static ModuleRuntime failedInventoryRuntime(LabelRecorder stealer,
            LabelRecorder invManager) {
        ModuleRuntime runtime = runtimeWithModules(
                new String[]{ModuleCatalog.ID_STEALER, ModuleCatalog.ID_INV_MANAGER},
                new ModuleRuntime.Module[]{stealer, invManager},
                new ModuleRuntime.Recovery[]{ModuleRuntime.Recovery.EXPLICIT,
                        ModuleRuntime.Recovery.EXPLICIT});
        runtime.enterWorld();
        stealer.failNext = true;
        invManager.failNext = true;
        runtime.tick();
        return runtime;
    }

    private static void recoverInventoryModules() {
        Fixture nullModulesFixture = new Fixture();
        HostInventoryWiring.recoverInventoryModules(null, nullModulesFixture.runtime);
        check(nullModulesFixture.sink.tokens.isEmpty()
                        && nullModulesFixture.sink.logs.isEmpty(),
                "null modules recovery is no-op");

        List<String> noInventoryEvents = new ArrayList<String>();
        LabelRecorder noInventoryStealer = new LabelRecorder("stealer", noInventoryEvents);
        LabelRecorder noInventoryInv = new LabelRecorder("invManager", noInventoryEvents);
        ModuleRuntime noInventory = failedInventoryRuntime(noInventoryStealer, noInventoryInv);
        noInventoryEvents.clear();
        HostInventoryWiring.recoverInventoryModules(noInventory, null);
        check(noInventory.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && noInventory.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED
                        && noInventoryEvents.isEmpty(),
                "null inventory recovery is no-op");

        Fixture healthy = new Fixture();
        List<String> healthyEvents = new ArrayList<String>();
        LabelRecorder healthyStealer = new LabelRecorder("stealer", healthyEvents);
        LabelRecorder healthyInv = new LabelRecorder("invManager", healthyEvents);
        ModuleRuntime healthyRuntime = failedInventoryRuntime(healthyStealer, healthyInv);
        check(healthyRuntime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && healthyRuntime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED,
                "healthy inventory fixture modules failed");
        healthyEvents.clear();
        HostInventoryWiring.recoverInventoryModules(healthyRuntime, healthy.runtime);
        check(healthyRuntime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.ENABLED
                        && healthyRuntime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.ENABLED,
                "healthy inventory recovers failed inventory modules");
        check(healthyEvents.equals(Arrays.asList("stealer-reset", "invManager-reset")),
                "inventory recovery restores stealer before invManager");

        Fixture partial = new Fixture();
        partial.runtime.fault(InventoryRuntime.Module.STEALER,
                new IllegalStateException("stealer inventory fault"), null);
        List<String> partialEvents = new ArrayList<String>();
        LabelRecorder partialStealer = new LabelRecorder("stealer", partialEvents);
        LabelRecorder partialInv = new LabelRecorder("invManager", partialEvents);
        ModuleRuntime partialRuntime = failedInventoryRuntime(partialStealer, partialInv);
        partialEvents.clear();
        HostInventoryWiring.recoverInventoryModules(partialRuntime, partial.runtime);
        check(partialRuntime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED,
                "faulted inventory module keeps failed runtime entry");
        check(partialRuntime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.ENABLED,
                "healthy inventory module recovers independently");
        check(partialEvents.equals(Arrays.asList("invManager-reset")),
                "faulted inventory module is skipped during recovery");

        Fixture faulted = new Fixture();
        faulted.runtime.fault(InventoryRuntime.Module.STEALER,
                new IllegalStateException("stealer inventory fault"), null);
        faulted.runtime.fault(InventoryRuntime.Module.INV_MANAGER,
                new IllegalStateException("invmanager inventory fault"), null);
        List<String> faultedEvents = new ArrayList<String>();
        LabelRecorder faultedStealer = new LabelRecorder("stealer", faultedEvents);
        LabelRecorder faultedInv = new LabelRecorder("invManager", faultedEvents);
        ModuleRuntime faultedRuntime = failedInventoryRuntime(faultedStealer, faultedInv);
        faultedEvents.clear();
        HostInventoryWiring.recoverInventoryModules(faultedRuntime, faulted.runtime);
        check(faultedRuntime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && faultedRuntime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED
                        && faultedEvents.isEmpty(),
                "faulted inventory skips all recovery");

        final int[] creations = {0};
        ModuleRuntime.Factory failingFactory = new ModuleRuntime.Factory() {
            @Override
            public ModuleRuntime.Module create(ModuleRuntime.CapabilityView capabilities) {
                creations[0]++;
                throw new IllegalStateException("create-boom");
            }
        };
        ModuleRuntime inactive = new ModuleRuntime(new ModuleRuntime.Capabilities());
        inactive.register(ModuleRuntime.ModuleSpec.builder(ModuleCatalog.ID_STEALER)
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.EXPLICIT)
                .factory(failingFactory)
                .build());
        inactive.register(ModuleRuntime.ModuleSpec.builder(ModuleCatalog.ID_INV_MANAGER)
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.EXPLICIT)
                .factory(failingFactory)
                .build());
        inactive.start();
        check(!inactive.worldActive()
                        && inactive.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && inactive.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED
                        && creations[0] == 2,
                "inactive runtime starts with failed modules");
        Fixture inactiveFixture = new Fixture();
        HostInventoryWiring.recoverInventoryModules(inactive, inactiveFixture.runtime);
        check(inactive.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && inactive.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED
                        && creations[0] == 2,
                "non-worldActive recovery is no-op");
    }

    private static void moduleHostLoopRecoveryOrder() {
        Fixture fixture = new Fixture();
        List<String> events = new ArrayList<String>();
        LabelRecorder probe = new LabelRecorder("probe", events);
        LabelRecorder stealer = new LabelRecorder("stealer", events);
        LabelRecorder invManager = new LabelRecorder("invManager", events);
        ModuleRuntime runtime = runtimeWithModules(
                new String[]{"probe", ModuleCatalog.ID_STEALER, ModuleCatalog.ID_INV_MANAGER},
                new ModuleRuntime.Module[]{probe, stealer, invManager},
                new ModuleRuntime.Recovery[]{ModuleRuntime.Recovery.NEXT_TICK,
                        ModuleRuntime.Recovery.EXPLICIT,
                        ModuleRuntime.Recovery.EXPLICIT});
        ModuleHostLoop loop = new ModuleHostLoop(runtime, fixture.runtime);
        Object world = new String("world");
        loop.tick(world, true);
        events.clear();
        probe.failNext = true;
        stealer.failNext = true;
        invManager.failNext = true;
        loop.tick(world, true);
        check(runtime.status("probe").state == ModuleRuntime.State.FAILED
                        && runtime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && runtime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED,
                "loop fixture modules failed");
        events.clear();
        loop.tick(world, true);
        check(events.equals(Arrays.asList("stealer-reset", "invManager-reset",
                        "probe-reset", "probe-tick", "stealer-tick", "invManager-tick")),
                "host loop runs sync, inventory recovery, recoverDue, tick");
        check(runtime.status("probe").state == ModuleRuntime.State.ENABLED
                        && runtime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.ENABLED
                        && runtime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.ENABLED,
                "loop order fixture modules recovered");
    }

    private static void moduleHostLoopWorldGuard() {
        Fixture fixture = new Fixture();
        List<String> events = new ArrayList<String>();
        LabelRecorder stealer = new LabelRecorder("stealer", events);
        LabelRecorder invManager = new LabelRecorder("invManager", events);
        ModuleRuntime runtime = failedInventoryRuntime(stealer, invManager);
        ModuleHostLoop loop = new ModuleHostLoop(runtime, fixture.runtime);
        stealer.resetThrows = true;
        invManager.resetThrows = true;
        events.clear();
        loop.tick(new Object(), false);
        check(!runtime.worldActive(), "out-of-world loop tick leaves world");
        check(stealer.resetCalls == 1 && invManager.resetCalls == 1,
                "inactive loop skips second inventory recovery attempt");
        check(runtime.status(ModuleCatalog.ID_STEALER).state
                        == ModuleRuntime.State.FAILED
                        && runtime.status(ModuleCatalog.ID_INV_MANAGER).state
                        == ModuleRuntime.State.FAILED,
                "failed modules stay failed while world inactive");
        check(events.equals(Arrays.asList("stealer-reset", "invManager-reset")),
                "worldActive guard prevents inventory recovery");
    }

    private static final class TickRecorder implements ModuleRuntime.Module {
        final List<String> events = new ArrayList<String>();
        boolean failNext;

        @Override
        public void tick(ModuleRuntime.TickContext context) {
            events.add("tick");
            if (failNext) {
                failNext = false;
                throw new RuntimeException("tick-boom");
            }
        }

        @Override
        public void render(ModuleRuntime.RenderContext context) {
            events.add("render");
        }

        @Override
        public void leaveWorld() {
            events.add("leave");
        }

        @Override
        public void reset() {
            events.add("reset");
        }
    }

    private static ModuleRuntime runtimeWith(TickRecorder recorder) {
        ModuleRuntime runtime = new ModuleRuntime(new ModuleRuntime.Capabilities());
        runtime.register(ModuleRuntime.ModuleSpec.builder("probe")
                .phase(ModuleRuntime.Phase.TICK)
                .recovery(ModuleRuntime.Recovery.NEXT_TICK)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView capabilities) {
                        return recorder;
                    }
                })
                .build());
        runtime.start();
        return runtime;
    }

    private static void moduleHostLoopLifecycle() {
        TickRecorder recorder = new TickRecorder();
        ModuleRuntime runtime = runtimeWith(recorder);
        ModuleHostLoop loop = new ModuleHostLoop(runtime, null);
        Object worldA = new String("world");
        Object worldB = new String("world");

        check(!runtime.worldActive(), "runtime starts out of world");
        loop.tick(worldA, false);
        check(!runtime.worldActive() && recorder.events.isEmpty(),
                "out-of-world tick neither enters nor ticks");

        loop.tick(worldA, true);
        check(runtime.worldActive() && recorder.events.equals(Arrays.asList("tick")),
                "in-world tick enters then ticks once");
        long activeGeneration = runtime.generation();
        loop.tick(worldA, true);
        check(runtime.generation() == activeGeneration
                        && recorder.events.equals(Arrays.asList("tick", "tick")),
                "same world reference keeps world generation");
        loop.tick(worldB, true);
        check(runtime.generation() == activeGeneration + 1,
                "new world reference switches world by identity");
        check(recorder.events.size() == 4
                        && "leave".equals(recorder.events.get(2))
                        && "tick".equals(recorder.events.get(3)),
                "world switch leaves prior world before ticking");

        loop.sync(worldB, false);
        check(!runtime.worldActive(), "sync out-of-world leaves world");
        int beforeLeave = recorder.events.size();
        loop.leave();
        check(!runtime.worldActive() && recorder.events.size() == beforeLeave,
                "repeated leave does not notify module again");

        recorder.failNext = true;
        loop.tick(worldA, true);
        check(runtime.status("probe").state == ModuleRuntime.State.FAILED,
                "tick failure isolates module");
        int beforeRecovery = recorder.events.size();
        loop.tick(worldA, true);
        check(runtime.status("probe").state == ModuleRuntime.State.ENABLED,
                "next tick recovers NEXT_TICK module");
        check(recorder.events.subList(beforeRecovery, recorder.events.size())
                .equals(Arrays.asList("reset", "tick")),
                "recoverDue runs before tick in module loop");
    }
}
