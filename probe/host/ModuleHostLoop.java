package nocturne;

/**
 * Host world-sync, inventory recovery and module tick loop shared by Fabric hosts.
 * Fabric 宿主共享的世界同步、库存模块恢复与模块 tick 循环。
 * Pure Java 8; no Minecraft/Forge/Fabric types. Allows a null runtime so
 * fixture hosts keep a safe no-op loop when settings are disabled.
 */
final class ModuleHostLoop {
    private final ModuleRuntime modules;
    private final InventoryRuntime inventory;
    private Object world;

    ModuleHostLoop(ModuleRuntime modules, InventoryRuntime inventory) {
        this.modules = modules;
        this.inventory = inventory;
    }

    void sync(Object nextWorld, boolean inWorld) {
        if (modules == null) {
            return;
        }
        if (!inWorld) {
            leave();
            return;
        }
        if (!modules.worldActive() || nextWorld != world) {
            modules.enterWorld();
            world = nextWorld;
        }
    }

    void leave() {
        if (modules != null && modules.worldActive()) {
            modules.leaveWorld();
        }
        world = null;
    }

    void tick(Object nextWorld, boolean inWorld) {
        sync(nextWorld, inWorld);
        if (modules == null) {
            return;
        }
        HostInventoryWiring.recoverInventoryModules(modules, inventory);
        modules.recoverDue();
        modules.tick();
    }
}
