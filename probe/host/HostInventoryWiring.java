package nocturne;

import nocturne.player.InvManager;

/**
 * Narrow wiring between host capability interfaces and the shared inventory runtime.
 * Pure Java 8; no Minecraft/Forge/Fabric types.
 */
final class HostInventoryWiring {
    private HostInventoryWiring() {
    }

    static InventoryCapabilities.Sink sink(final Settings settings) {
        return new InventoryCapabilities.Sink() {
            @Override
            public void runtime(String id, String token) {
                if (settings != null) {
                    settings.runtime(id, token);
                }
            }

            @Override
            public void log(String message) {
                System.out.println(message);
            }
        };
    }

    static HudCapabilities.InventoryGuard hudGuard(final InventoryRuntime runtime) {
        return new HudCapabilities.InventoryGuard() {
            @Override
            public boolean inventoryFaulted() {
                return runtime.isFaulted(InventoryRuntime.Module.HUD_INVENTORY);
            }

            @Override
            public void inventoryFault(RuntimeException error) {
                runtime.fault(InventoryRuntime.Module.HUD_INVENTORY, error, null);
            }
        };
    }

    static StealerCapabilities.RuntimeBridge stealerBridge(final InventoryRuntime runtime) {
        return new StealerCapabilities.RuntimeBridge() {
            @Override
            public long generation() {
                return runtime.generation();
            }

            @Override
            public boolean pendingConfirmation() {
                return runtime.pendingConfirmation();
            }

            @Override
            public boolean take(int slot, long expectedGeneration) {
                return runtime.submit(InventoryRuntime.Owner.STEALER,
                        expectedGeneration, InventoryRuntime.WriteAction.TAKE,
                        slot, 0, 0) == InventoryRuntime.WriteResult.ACCEPTED;
            }

            @Override
            public boolean close(long expectedGeneration) {
                return runtime.submit(InventoryRuntime.Owner.STEALER,
                        expectedGeneration, InventoryRuntime.WriteAction.CLOSE,
                        -1, 0, 0) == InventoryRuntime.WriteResult.ACCEPTED;
            }

            @Override
            public void state(String token) {
                runtime.reportModuleToken(InventoryRuntime.Module.STEALER, token);
            }
        };
    }

    static InvManagerCapabilities.RuntimeBridge invManagerBridge(final InventoryRuntime runtime) {
        return new InvManagerCapabilities.RuntimeBridge() {
            @Override
            public long generation() {
                return runtime.generation();
            }

            @Override
            public boolean pendingConfirmation() {
                return runtime.pendingConfirmation();
            }

            @Override
            public boolean click(int slot, int button, int mode, long expectedGeneration) {
                return runtime.submit(InventoryRuntime.Owner.INV_MANAGER,
                        expectedGeneration, InventoryRuntime.WriteAction.CLICK,
                        slot, button, mode) == InventoryRuntime.WriteResult.ACCEPTED;
            }

            @Override
            public boolean click(int slot, int button, int mode, long expectedGeneration,
                    InvManager.Stack[] expectedPlayer) {
                return runtime.submit(InventoryRuntime.Owner.INV_MANAGER,
                        expectedGeneration, InventoryRuntime.WriteAction.CLICK,
                        slot, button, mode, expectedPlayer) == InventoryRuntime.WriteResult.ACCEPTED;
            }

            @Override
            public void state(String token) {
                runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, token);
            }
        };
    }

    static void registerResets(InventoryRuntime runtime, Runnable stealerReset,
            Runnable invManagerReset, Runnable hudReset) {
        runtime.registerReset(InventoryRuntime.Module.STEALER, stealerReset);
        runtime.registerReset(InventoryRuntime.Module.INV_MANAGER, invManagerReset);
        if (hudReset != null) {
            runtime.registerReset(InventoryRuntime.Module.HUD_INVENTORY, hudReset);
        }
    }

    static void logFault(InventoryRuntime runtime, String id, String reason,
            boolean retryNextTick) {
        String message = "[Nocturne] " + id + " module fault: " + reason
                + (retryNextTick ? " (retry next tick)" : "");
        if (runtime != null) {
            runtime.logLine(message);
        } else {
            System.out.println(message);
        }
    }

    /**
     * Explicit recovery for InventoryRuntime-owned Stealer/InvManager modules.
     * 显式恢复由 InventoryRuntime 负责的 Stealer/InvManager 模块；
     * 仅在 worldActive 且 inventory 未 fault 时按 Stealer→InvManager 顺序恢复。
     */
    static void recoverInventoryModules(ModuleRuntime modules, InventoryRuntime inventory) {
        if (modules == null || inventory == null || !modules.worldActive()) {
            return;
        }
        recoverInventoryModule(modules, inventory, ModuleCatalog.ID_STEALER,
                InventoryRuntime.Module.STEALER);
        recoverInventoryModule(modules, inventory, ModuleCatalog.ID_INV_MANAGER,
                InventoryRuntime.Module.INV_MANAGER);
    }

    private static void recoverInventoryModule(ModuleRuntime modules,
            InventoryRuntime inventory, String id, InventoryRuntime.Module module) {
        if (!inventory.isFaulted(module)
                && modules.status(id).state == ModuleRuntime.State.FAILED) {
            modules.recover(id);
        }
    }
}
