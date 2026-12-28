package nocturne;

import java.nio.file.Path;
import java.util.List;

/** Host-independent HUD capabilities and pure data transfer objects. */
public final class HudCapabilities {
    public static final int DEFAULT_PANEL_BACKGROUND = 0xD9111216;
    public static final int DEFAULT_PANEL_ACCENT = 0xFF26C69C;
    public static final int DEFAULT_INVENTORY_SLOT = 0xFF212329;
    public static final int LEGACY_PANEL_BACKGROUND = 0xD1121417;
    public static final int LEGACY_PANEL_ACCENT = 0xF226C69C;
    public static final int LEGACY_INVENTORY_SLOT = 0xEB212429;

    private HudCapabilities() {
    }

    public static int legacyInventoryItemColor(int hash) {
        int r = Math.round((0.35f + ((hash >> 16) & 0x3F) / 100f) * 255f);
        int g = Math.round((0.35f + ((hash >> 8) & 0x3F) / 100f) * 255f);
        int b = Math.round((0.35f + (hash & 0x3F) / 100f) * 255f);
        return 0xF2000000 | (r << 16) | (g << 8) | b;
    }

    public interface Context {
        SettingsView settings();

        Path stateDir();

        WorldView world();

        ScreenView screen();

        PlayerView player();

        InventoryView inventory();

        List<PotionEffect> potions();

        KeyState keys();

        FontView font();

        Render render();

        RuntimeReporter runtime();

        /** Host supports the shared HUD editor/layout mutation surface. */
        default boolean supportsEditor() {
            return false;
        }

        /** Forge target HUD shows the compact health line without ARM/FOOD. */
        default boolean compactTarget() {
            return false;
        }

        /** Forge preserves TargetHud empty/fade transitions. */
        default boolean targetFade() {
            return false;
        }

        /** Forge does not create the Fabric-ready notification on startup. */
        default boolean readyNotice() {
            return true;
        }

        /** Fabric reports idle when an enabled HUD has no content; Forge reports active. */
        default boolean runtimeRequiresContent() {
            return true;
        }

        default int panelBackground() {
            return DEFAULT_PANEL_BACKGROUND;
        }

        default int panelAccent() {
            return DEFAULT_PANEL_ACCENT;
        }

        default int inventorySlotBackground() {
            return DEFAULT_INVENTORY_SLOT;
        }

        default int inventoryItemColor(int hash) {
            return 0xFF000000 | ((0x60 + ((hash >> 16) & 0x5F)) << 16)
                    | ((0x60 + ((hash >> 8) & 0x5F)) << 8)
                    | (0x60 + (hash & 0x5F));
        }
    }

    public interface SettingsView {
        boolean flag(String id, boolean fallback);

        String overlayKey();

        int nameScale();

        boolean chinese();
    }

    public interface WorldView {
        boolean inWorld();

        long id();
    }

    public interface ScreenView {
        boolean ready();

        boolean open();
    }

    public interface PlayerView {
        Target target();

        int armor();

        int food();
    }

    public static final class Target {
        public final String id;
        public final String name;
        public final float health;
        public final float maxHealth;
        public final boolean self;

        public Target(String id, String name, float health, float maxHealth, boolean self) {
            this.id = id;
            this.name = name;
            this.health = health;
            this.maxHealth = maxHealth;
            this.self = self;
        }
    }

    public interface InventoryView {
        List<Slot> slots();

        int selectedSlot();
    }

    public static final class Slot {
        public final String item;
        public final int count;

        public Slot(String item, int count) {
            this.item = item == null ? "" : item;
            this.count = count;
        }
    }

    public static final class PotionEffect {
        public final String id;
        public final String name;
        public final int amplifier;
        public final int durationTicks;
        public final boolean infinite;

        public PotionEffect(String id, String name, int amplifier, int durationTicks,
                boolean infinite) {
            this.id = id;
            this.name = name;
            this.amplifier = amplifier;
            this.durationTicks = durationTicks;
            this.infinite = infinite;
        }
    }

    public interface KeyState {
        // GLFW 键码/鼠标键码，Host 直接透传给 GLFW。
        // GLFW key/mouse codes, passed through to GLFW by the host.
        int KEY_W = 87;
        int KEY_A = 65;
        int KEY_S = 83;
        int KEY_D = 68;
        int KEY_SPACE = 32;
        int KEY_LEFT_SHIFT = 340;
        int KEY_RIGHT_SHIFT = 344;
        int MOUSE_LEFT = 0;
        int MOUSE_RIGHT = 1;

        boolean focused();

        boolean keyDown(int glfwKey);

        boolean mouseDown(int glfwButton);
    }

    public interface FontView {
        int textWidth(String text);

        int fontHeight();

        default int lineHeight() {
            return Math.max(1, fontHeight()) + 1;
        }
    }

    public interface Render {
        void fill(int x, int y, int w, int h, int color);

        void outline(int x, int y, int w, int h, int color);

        default void outline(int x, int y, int w, int h, int color, int width) {
            outline(x, y, w, h, color);
        }

        void text(String text, int x, int y, int color);

        void centered(String text, int x, int y, int color);
    }

    public interface RuntimeReporter {
        void runtime(String id, String token);
    }

    /**
     * Optional inventory-only fault gate. Implementations mark only the HUD
     * inventory component unavailable; other HUD components keep rendering.
     */
    public interface InventoryGuard {
        boolean inventoryFaulted();

        void inventoryFault(RuntimeException error);
    }
}
