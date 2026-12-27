package nocturne;

import java.util.List;

/**
 * Shared production tick order for Forge Probe and Fabric Host:
 * observe -> isolated module tasks -> commit -> finally focus/overlay hook.
 * Pure Java 8; no Minecraft/Forge/Fabric/Settings types.
 */
public final class InventoryTickRunner {
    public static final class Task {
        final InventoryRuntime.Module module;
        final String name;
        final Runnable action;
        final Runnable cleanup;

        private Task(InventoryRuntime.Module module, String name, Runnable action,
                Runnable cleanup) {
            this.module = module;
            this.name = name;
            this.action = action;
            this.cleanup = cleanup;
        }

        public static Task isolated(InventoryRuntime.Module module, Runnable action,
                Runnable cleanup) {
            return new Task(module, module == null ? "" : module.id, action, cleanup);
        }

        public static Task guarded(String name, Runnable action) {
            return new Task(null, name == null ? "" : name, action, null);
        }
    }

    private final InventoryRuntime runtime;
    private String lastGuardedFault;

    public InventoryTickRunner(InventoryRuntime runtime) {
        if (runtime == null) {
            throw new IllegalArgumentException("runtime");
        }
        this.runtime = runtime;
    }

    public void tick(InventoryCapabilities.Source source, List<Task> tasks,
            Runnable finallyHook) {
        try {
            try {
                runtime.observe(source.observe());
            } catch (RuntimeException error) {
                runtime.observationFailed(error);
            }
            if (tasks != null) {
                for (Task task : tasks) {
                    if (task == null || task.action == null) {
                        continue;
                    }
                    if (task.module != null) {
                        runtime.runIsolated(task.module, task.action, task.cleanup);
                    } else {
                        try {
                            task.action.run();
                        } catch (RuntimeException error) {
                            reportGuarded(task.name, error);
                        }
                    }
                }
            }
            try {
                runtime.commitTick();
            } catch (RuntimeException error) {
                runtime.observationFailed(error);
            }
        } finally {
            if (finallyHook != null) {
                try {
                    finallyHook.run();
                } catch (RuntimeException error) {
                    reportGuarded("finally", error);
                }
            }
        }
    }

    private void reportGuarded(String name, RuntimeException error) {
        String reason = name + ": " + error;
        if (!reason.equals(lastGuardedFault)) {
            lastGuardedFault = reason;
            runtime.logLine("[Nocturne] " + reason);
        }
    }
}
