package nocturne;

import java.lang.reflect.Field;
import java.util.Locale;

/**
 * Forge 1.8.9 adapter for the shared StealerPresenter. Live inventory/window state
 * comes from the shared InventoryRuntime observed snapshot; Forge item-specific
 * flags and names are adapted here without touching shared presenter semantics.
 */
final class StealerBindings implements StealerCapabilities.Context,
        StealerCapabilities.SettingsView, StealerCapabilities.PlayerView,
        StealerCapabilities.InventoryView, StealerCapabilities.ScreenView,
        StealerCapabilities.WorldView, StealerCapabilities.RuntimeReporter,
        StealerCapabilities.Log {
    private final Object game;
    private final Settings settings;
    private final InventoryRuntime runtime;
    private final Field controllerField;
    private String lastContainerTitleKey;

    StealerBindings(Object game, Settings settings, InventoryRuntime runtime)
            throws ReflectiveOperationException {
        this.game = game;
        this.settings = settings;
        this.runtime = runtime;
        Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft");
        this.controllerField = minecraft.getField("field_71442_b");
    }

    @Override
    public StealerCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public StealerCapabilities.PlayerView player() {
        return this;
    }

    @Override
    public StealerCapabilities.InventoryView inventory() {
        return this;
    }

    @Override
    public StealerCapabilities.ScreenView screen() {
        return this;
    }

    @Override
    public StealerCapabilities.WorldView world() {
        return this;
    }

    @Override
    public StealerCapabilities.RuntimeReporter runtime() {
        return this;
    }

    @Override
    public StealerCapabilities.Log log() {
        return this;
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public boolean present() {
        return runtime.playerPresent();
    }

    @Override
    public StealerCapabilities.ItemView slot(int index) {
        return itemView(runtime.observedPlayerSlot(index));
    }

    static StealerCapabilities.ItemView itemView(InventoryCapabilities.Item item) {
        if (item == null || item.empty) {
            return new StealerCapabilities.ItemView(true, 0, 0, "", false, null,
                    false, false, "other", true);
        }
        String name = normalizeItemName(item.name);
        // Preserve Forge R2 room semantics: same canonical item and damage can stack.
        Object key = name + ":" + item.damage;
        return new StealerCapabilities.ItemView(false, item.count, item.maxStack, name,
                item.blockItem, key, item.foodItem, item.potionItem, item.gearKind, true);
    }

    @Override
    public boolean singleplayer() {
        return runtime.singleplayer();
    }

    @Override
    public boolean chestScreen() {
        InventoryRuntime.WindowView window = runtime.window();
        return window != null
                && window.kind() == InventoryCapabilities.WindowKind.CHEST;
    }

    @Override
    public boolean controllerAvailable() {
        try {
            return controllerField.get(game) != null;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("stealer controller unavailable", error);
        }
    }

    @Override
    public StealerCapabilities.ContainerView container() {
        InventoryRuntime.WindowView window = runtime.window();
        InventoryCapabilities.Window snapshot = runtime.observedWindow();
        if (window == null || snapshot == null
                || snapshot.kind != InventoryCapabilities.WindowKind.CHEST) {
            return null;
        }
        lastContainerTitleKey = window.titleKey();
        return new ContainerBinding(runtime, window.windowId(), window.identity(),
                window.rows(), window.size(), window.title(), window.titleKey(), snapshot);
    }

    @Override
    public void close() {
        runtime.submit(InventoryRuntime.Owner.STEALER,
                InventoryRuntime.WriteAction.CLOSE, -1, 0, 0);
    }

    @Override
    public void runtime(String id, String token) {
        if ("stealer".equals(id)) {
            runtime.reportModuleToken(InventoryRuntime.Module.STEALER, token);
        } else if (settings != null) {
            settings.runtime(id, token);
        }
    }

    @Override
    public void info(String message) {
        System.out.println(formatLog(message, lastContainerTitleKey));
    }

    static String formatLog(String message, String titleKey) {
        if (message != null && message.startsWith("[Nocturne] stealer menu open ")) {
            int at = message.indexOf(" chestCount=");
            if (at >= 0) {
                String key = titleKey == null ? "?" : titleKey;
                return message.substring(0, at) + " key=" + key + message.substring(at);
            }
        }
        return message;
    }

    /**
     * Normalize Forge 1.8.9/legacy unlocalized item names to canonical modern snake IDs.
     * Handles item./tile./block./minecraft: prefixes, camelCase, and common 1.8.9 aliases.
     */
    static String normalizeItemName(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        if (value.isEmpty()) {
            return "";
        }
        while (true) {
            String lower = value.toLowerCase(Locale.ROOT);
            if (lower.startsWith("item.")) {
                value = value.substring("item.".length());
            } else if (lower.startsWith("block.")) {
                value = value.substring("block.".length());
            } else if (lower.startsWith("tile.")) {
                value = value.substring("tile.".length());
            } else {
                break;
            }
        }
        int colon = value.indexOf(':');
        if (colon >= 0) {
            value = value.substring(colon + 1);
        } else if (value.toLowerCase(Locale.ROOT).startsWith("minecraft.")) {
            value = value.substring("minecraft.".length());
        }
        if (value.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(value.length() + 8);
        boolean pendingUnderscore = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!Character.isLetterOrDigit(c)) {
                if (out.length() > 0) {
                    pendingUnderscore = true;
                }
                continue;
            }
            if (Character.isUpperCase(c)) {
                char prev = i > 0 ? value.charAt(i - 1) : 0;
                char next = i + 1 < value.length() ? value.charAt(i + 1) : 0;
                boolean boundary = Character.isLowerCase(prev) || Character.isDigit(prev)
                        || Character.isUpperCase(prev) && Character.isLowerCase(next);
                char last = out.length() == 0 ? 0 : out.charAt(out.length() - 1);
                if ((pendingUnderscore || boundary) && out.length() > 0 && last != '_') {
                    out.append('_');
                }
                pendingUnderscore = false;
                out.append(Character.toLowerCase(c));
            } else {
                char last = out.length() == 0 ? 0 : out.charAt(out.length() - 1);
                if (pendingUnderscore && out.length() > 0 && last != '_') {
                    out.append('_');
                }
                pendingUnderscore = false;
                out.append(Character.toLowerCase(c));
            }
        }
        return aliasItemName(out.toString());
    }

    private static String aliasItemName(String name) {
        switch (name) {
            case "enderpearl":
                return "ender_pearl";
            case "bucketwater":
            case "bucket_water":
            case "waterbucket":
                return "water_bucket";
            case "bucketlava":
            case "bucket_lava":
            case "lavabucket":
                return "lava_bucket";
            case "fishingrod":
                return "fishing_rod";
            case "goldenapple":
                return "golden_apple";
            case "cookedbeef":
                return "cooked_beef";
            case "cookedchicken":
                return "cooked_chicken";
            case "cookedfish":
                return "cooked_fish";
            case "cookedmutton":
                return "cooked_mutton";
            case "cookedporkchop":
                return "cooked_porkchop";
            case "cookedrabbit":
                return "cooked_rabbit";
            case "bakedpotato":
                return "baked_potato";
            case "poisonouspotato":
                return "poisonous_potato";
            case "pumpkinpie":
                return "pumpkin_pie";
            case "mushroomstew":
                return "mushroom_stew";
            case "rabbitstew":
                return "rabbit_stew";
            case "spidereye":
                return "spider_eye";
            case "rottenflesh":
                return "rotten_flesh";
            default:
                return name;
        }
    }

    private static final class ContainerBinding implements StealerCapabilities.ContainerView {
        private final InventoryRuntime runtime;
        private final int windowId;
        private final String identity;
        private final int rows;
        private final int size;
        private final String title;
        private final String titleKey;
        private final InventoryCapabilities.Window snapshot;

        ContainerBinding(InventoryRuntime runtime, int windowId, String identity, int rows,
                int size, String title, String titleKey, InventoryCapabilities.Window snapshot) {
            this.runtime = runtime;
            this.windowId = windowId;
            this.identity = identity;
            this.rows = rows;
            this.size = size;
            this.title = title;
            this.titleKey = titleKey;
            this.snapshot = snapshot;
        }

        @Override
        public int size() {
            return size;
        }

        @Override
        public int rows() {
            return rows;
        }

        @Override
        public String title() {
            return title;
        }

        @Override
        public String titleKey() {
            return titleKey;
        }

        @Override
        public int identity() {
            return identity == null ? 0 : identity.hashCode() & 0x7fffffff;
        }

        @Override
        public int windowId() {
            return windowId;
        }

        @Override
        public StealerCapabilities.ItemView slot(int index) {
            return itemView(snapshot.slot(index));
        }

        @Override
        public void take(int slot) {
            runtime.submit(InventoryRuntime.Owner.STEALER,
                    InventoryRuntime.WriteAction.TAKE, slot, 0, 0);
        }
    }
}
