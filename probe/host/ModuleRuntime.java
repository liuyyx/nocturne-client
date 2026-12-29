package nocturne;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Shared module scheduler for host runtimes.
 * Pure Java 8; owns module descriptors, lifecycle, phase order, generation,
 * per-module status and fault isolation. No Minecraft/Settings/thread types.
 */
public final class ModuleRuntime {
    public enum Phase {
        TICK,
        RENDER
    }

    public enum State {
        ENABLED,
        DISABLED,
        PAUSED,
        UNSUPPORTED,
        FAILED
    }

    public interface Module {
        void tick(TickContext context);

        void render(RenderContext context);

        default void leaveWorld() {
        }

        default void reset() {
        }
    }

    public interface Factory {
        Module create(CapabilityView capabilities);
    }

    public static final class TickContext {
        public final long generation;
        public final long tick;

        public TickContext(long generation, long tick) {
            this.generation = generation;
            this.tick = tick;
        }
    }

    public static final class RenderContext {
        public final long generation;
        public final long frame;
        public final float partialTicks;

        public RenderContext(long generation, long frame, float partialTicks) {
            this.generation = generation;
            this.frame = frame;
            this.partialTicks = partialTicks;
        }
    }

    public static final class Status {
        public final String id;
        public final State state;
        public final String reason;

        Status(String id, State state, String reason) {
            this.id = id;
            this.state = state;
            this.reason = reason;
        }
    }

    /**
     * Host-owned capability registry; names are explicit strings, never scanned by reflection.
     */
    public static final class Capabilities {
        private final Map<String, Object> views = new LinkedHashMap<String, Object>();

        public Capabilities register(String name, Object view) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("capability name");
            }
            if (view == null) {
                throw new IllegalArgumentException("capability view: " + name);
            }
            if (views.containsKey(name)) {
                throw new IllegalArgumentException("duplicate capability: " + name);
            }
            views.put(name, view);
            return this;
        }

        private boolean has(String name) {
            return views.containsKey(name);
        }

        private Object get(String name) {
            return views.get(name);
        }
    }

    /**
     * Per-module scoped view: only capabilities declared by the module are visible.
     */
    public static final class CapabilityView {
        private final Map<String, Object> views;

        private CapabilityView(Map<String, Object> views) {
            this.views = views;
        }

        public Object get(String name) {
            return name == null ? null : views.get(name);
        }

        public boolean has(String name) {
            return name != null && views.containsKey(name);
        }
    }

    public static final class ModuleSpec {
        final String id;
        final Factory factory;
        final Set<String> requires;
        final EnumSet<Phase> phases;
        final Runnable cleanup;
        final boolean enabled;

        private ModuleSpec(Builder builder) {
            this.id = builder.id;
            this.factory = builder.factory;
            this.requires = Collections.unmodifiableSet(
                    new LinkedHashSet<String>(builder.requires));
            this.phases = EnumSet.copyOf(builder.phases);
            this.cleanup = builder.cleanup;
            this.enabled = builder.enabled;
        }

        public static Builder builder(String id) {
            return new Builder(id);
        }

        public static final class Builder {
            private final String id;
            private final Set<String> requires = new LinkedHashSet<String>();
            private final EnumSet<Phase> phases = EnumSet.noneOf(Phase.class);
            private Factory factory;
            private Runnable cleanup;
            private boolean enabled = true;

            private Builder(String id) {
                this.id = id;
            }

            public Builder factory(Factory factory) {
                this.factory = factory;
                return this;
            }

            public Builder requires(String... names) {
                if (names == null) {
                    throw new IllegalArgumentException("requires");
                }
                for (String name : names) {
                    if (name == null || name.trim().isEmpty()) {
                        throw new IllegalArgumentException("capability name");
                    }
                    requires.add(name);
                }
                return this;
            }

            public Builder phase(Phase... phases) {
                if (phases == null) {
                    throw new IllegalArgumentException("phases");
                }
                for (Phase phase : phases) {
                    if (phase == null) {
                        throw new IllegalArgumentException("phase");
                    }
                    this.phases.add(phase);
                }
                return this;
            }

            public Builder enabled(boolean enabled) {
                this.enabled = enabled;
                return this;
            }

            public Builder cleanup(Runnable cleanup) {
                this.cleanup = cleanup;
                return this;
            }

            public ModuleSpec build() {
                if (id == null || id.trim().isEmpty()) {
                    throw new IllegalArgumentException("module id");
                }
                if (factory == null) {
                    throw new IllegalArgumentException("factory: " + id);
                }
                if (phases.isEmpty()) {
                    throw new IllegalArgumentException("phases: " + id);
                }
                return new ModuleSpec(this);
            }
        }
    }

    private static final class Entry {
        final ModuleSpec spec;
        Module module;
        State state;
        String reason;
        String fault;
        boolean desiredEnabled;

        Entry(ModuleSpec spec) {
            this.spec = spec;
            this.desiredEnabled = spec.enabled;
            if (spec.enabled) {
                this.state = State.PAUSED;
                this.reason = "not-started";
            } else {
                this.state = State.DISABLED;
                this.reason = "disabled";
            }
        }
    }

    private final Capabilities capabilities;
    private final Map<String, Entry> entries = new LinkedHashMap<String, Entry>();
    private boolean started;
    private boolean worldActive;
    private long generation;
    private long tickCount;
    private long frameCount;

    public ModuleRuntime(Capabilities capabilities) {
        if (capabilities == null) {
            throw new IllegalArgumentException("capabilities");
        }
        this.capabilities = capabilities;
    }

    public ModuleRuntime register(ModuleSpec spec) {
        if (spec == null) {
            throw new IllegalArgumentException("spec");
        }
        if (started) {
            throw new IllegalStateException("runtime already started");
        }
        if (entries.containsKey(spec.id)) {
            throw new IllegalArgumentException("duplicate module: " + spec.id);
        }
        entries.put(spec.id, new Entry(spec));
        return this;
    }

    public Status status(String id) {
        Entry entry = requireEntry(id);
        return new Status(id, entry.state, entry.reason);
    }

    public long generation() {
        return generation;
    }

    public void start() {
        if (started) {
            return;
        }
        started = true;
        generation++;
        for (Entry entry : entries.values()) {
            if (!entry.desiredEnabled) {
                entry.fault = null;
                entry.state = State.DISABLED;
                entry.reason = "disabled";
                continue;
            }
            createIfSupported(entry);
        }
    }

    private boolean createIfSupported(Entry entry) {
        String missing = null;
        for (String capability : entry.spec.requires) {
            if (!capabilities.has(capability)) {
                missing = capability;
                break;
            }
        }
        if (missing != null) {
            entry.module = null;
            entry.fault = null;
            entry.state = State.UNSUPPORTED;
            entry.reason = "missing-capability:" + missing;
            return false;
        }
        Map<String, Object> scoped = new LinkedHashMap<String, Object>();
        for (String capability : entry.spec.requires) {
            scoped.put(capability, capabilities.get(capability));
        }
        Module module;
        try {
            module = entry.spec.factory.create(new CapabilityView(scoped));
        } catch (RuntimeException error) {
            entry.module = null;
            fail(entry, "create", error);
            return false;
        }
        if (module == null) {
            entry.module = null;
            failReason(entry, "create: null-module");
            return false;
        }
        entry.module = module;
        entry.fault = null;
        entry.state = State.ENABLED;
        entry.reason = null;
        return true;
    }

    public TickContext tick() {
        TickContext context = new TickContext(generation, ++tickCount);
        if (!started || !worldActive) {
            return context;
        }
        for (Entry entry : entries.values()) {
            if (entry.state != State.ENABLED
                    || !entry.spec.phases.contains(Phase.TICK)) {
                continue;
            }
            try {
                entry.module.tick(context);
            } catch (RuntimeException error) {
                fail(entry, "tick", error);
            }
        }
        return context;
    }

    public RenderContext render(float partialTicks) {
        RenderContext context = new RenderContext(generation, ++frameCount,
                partialTicks);
        if (started && worldActive) {
            dispatchRender(context);
        }
        return context;
    }

    /**
     * Host-supplied frame path; stale generations are rejected without module calls.
     */
    public boolean render(RenderContext context) {
        if (!started || !worldActive || context == null
                || context.generation != generation) {
            return false;
        }
        if (context.frame > frameCount) {
            frameCount = context.frame;
        }
        dispatchRender(context);
        return true;
    }

    private void dispatchRender(RenderContext context) {
        for (Entry entry : entries.values()) {
            if (entry.state != State.ENABLED
                    || !entry.spec.phases.contains(Phase.RENDER)) {
                continue;
            }
            try {
                entry.module.render(context);
            } catch (RuntimeException error) {
                fail(entry, "render", error);
            }
        }
    }

    public boolean worldActive() {
        return worldActive;
    }

    /**
     * Enters a world generation; calling it while active is a direct A -> B
     * switch that still runs leave/reset semantics.
     */
    public void enterWorld() {
        boolean switching = worldActive;
        worldActive = true;
        generation++;
        resetWorldModules(switching);
    }

    /**
     * Leaves the current world: generation advances, active modules are
     * notified, and tick/render stop dispatching until enterWorld().
     */
    public void leaveWorld() {
        if (!worldActive) {
            return;
        }
        worldActive = false;
        generation++;
        resetWorldModules(true);
    }

    private void resetWorldModules(boolean notifyLeave) {
        for (Entry entry : entries.values()) {
            if (entry.module == null) {
                continue;
            }
            if (entry.fault != null) {
                resetFailed(entry, "reset");
                continue;
            }
            if (!notifyLeave
                    || (entry.state != State.ENABLED
                    && entry.state != State.PAUSED)) {
                continue;
            }
            try {
                entry.module.leaveWorld();
            } catch (RuntimeException error) {
                fail(entry, "leave", error);
            }
        }
    }

    private boolean resetFailed(Entry entry, String phase) {
        try {
            entry.module.reset();
        } catch (RuntimeException error) {
            fail(entry, phase, error);
            return false;
        }
        entry.fault = null;
        if (entry.desiredEnabled) {
            entry.state = State.ENABLED;
            entry.reason = null;
        } else {
            entry.state = State.DISABLED;
            entry.reason = "disabled";
        }
        return true;
    }

    public boolean setEnabled(String id, boolean enabled) {
        Entry entry = requireEntry(id);
        entry.desiredEnabled = enabled;
        if (!started) {
            entry.state = enabled ? State.PAUSED : State.DISABLED;
            entry.reason = enabled ? "not-started" : "disabled";
            return true;
        }
        if (!enabled) {
            entry.state = State.DISABLED;
            entry.reason = "disabled";
            return true;
        }
        if (entry.fault != null) {
            entry.state = State.FAILED;
            entry.reason = entry.fault;
            return false;
        }
        if (entry.state == State.ENABLED) {
            return true;
        }
        if (entry.state == State.FAILED) {
            return false;
        }
        if (entry.module == null) {
            return createIfSupported(entry);
        }
        entry.state = State.ENABLED;
        entry.reason = null;
        return true;
    }

    public boolean pause(String id, String reason) {
        Entry entry = requireEntry(id);
        if (!started || entry.state != State.ENABLED) {
            return false;
        }
        entry.state = State.PAUSED;
        entry.reason = reason == null || reason.trim().isEmpty()
                ? "paused" : reason;
        return true;
    }

    public boolean resume(String id) {
        Entry entry = requireEntry(id);
        if (!started || entry.state != State.PAUSED || entry.module == null) {
            return false;
        }
        entry.state = State.ENABLED;
        entry.reason = null;
        return true;
    }

    /**
     * Explicit recovery for a failed/unsupported module; failures stay skipped until this.
     */
    public boolean recover(String id) {
        Entry entry = requireEntry(id);
        if (!started || !entry.desiredEnabled) {
            return false;
        }
        if (entry.module == null) {
            if (entry.state == State.UNSUPPORTED || entry.state == State.FAILED) {
                return createIfSupported(entry);
            }
            return false;
        }
        if (entry.fault != null || entry.state == State.FAILED) {
            return resetFailed(entry, "recover");
        }
        return entry.state == State.ENABLED;
    }

    /**
     * Runs optional explicit cleanup once per constructed module and stops updates.
     */
    public void shutdown() {
        if (!started) {
            return;
        }
        worldActive = false;
        generation++;
        for (Entry entry : entries.values()) {
            Module module = entry.module;
            entry.module = null;
            if (module == null) {
                entry.fault = null;
                entry.state = State.DISABLED;
                entry.reason = "stopped";
                continue;
            }
            try {
                if (entry.spec.cleanup != null) {
                    entry.spec.cleanup.run();
                }
            } catch (RuntimeException error) {
                fail(entry, "cleanup", error);
                continue;
            }
            entry.fault = null;
            entry.state = State.DISABLED;
            entry.reason = "stopped";
        }
        started = false;
    }

    private static void fail(Entry entry, String phase, RuntimeException error) {
        failReason(entry, phase + ": " + error);
    }

    private static void failReason(Entry entry, String reason) {
        entry.fault = reason;
        entry.state = State.FAILED;
        entry.reason = reason;
    }

    private Entry requireEntry(String id) {
        Entry entry = id == null ? null : entries.get(id);
        if (entry == null) {
            throw new IllegalArgumentException("unknown module: " + id);
        }
        return entry;
    }
}
