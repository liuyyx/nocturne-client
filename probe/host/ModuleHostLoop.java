package nocturne;

/**
 * Host world-sync and module tick loop shared by Fabric hosts.
 * Pure Java 8; no Minecraft/Forge/Fabric types. Allows a null runtime so
 * fixture hosts keep a safe no-op loop when settings are disabled.
 */
final class ModuleHostLoop {
    private final ModuleRuntime modules;
    private Object world;

    ModuleHostLoop(ModuleRuntime modules) {
        this.modules = modules;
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
        modules.recoverDue();
        modules.tick();
    }
}
