package nocturne.hud;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// HUD 组件的纯布局模型：不依赖 Minecraft，可独立单测。
// Pure HUD layout model, independent of Minecraft for deterministic tests.
public final class HudLayout {
    public static final String[] IDS = {
        "target_hud", "array_list", "keybinds", "keystrokes",
        "potion_hud", "notifications", "inventory_hud"
    };
    public static final int SNAP = 4;
    public static final int MIN_W = 56;
    public static final int MIN_H = 24;

    public static final class Item {
        public final String id;
        public int x;
        public int y;
        public int w;
        public int h;
        public boolean enabled;
        public int z;

        Item(String id, int x, int y, int w, int h, boolean enabled, int z) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.enabled = enabled;
            this.z = z;
        }

        Item copy() {
            return new Item(id, x, y, w, h, enabled, z);
        }

        public boolean contains(int px, int py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }

        public boolean intersects(int rx, int ry, int rw, int rh) {
            return x < rx + rw && x + w > rx && y < ry + rh && y + h > ry;
        }
    }

    private final LinkedHashMap<String, Item> items = new LinkedHashMap<>();
    private int viewportW;
    private int viewportH;
    private HudLayout snapshot;

    public HudLayout(int viewportW, int viewportH) {
        this.viewportW = Math.max(1, viewportW);
        this.viewportH = Math.max(1, viewportH);
        resetDefaults();
        clampAll();
    }

    public static HudLayout defaults(int viewportW, int viewportH) {
        return new HudLayout(viewportW, viewportH);
    }

    public int width() {
        return viewportW;
    }

    public int height() {
        return viewportH;
    }

    public Item item(String id) {
        return items.get(id);
    }

    public List<Item> ordered() {
        List<Item> out = new ArrayList<>(items.values());
        Collections.sort(out, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                if (a.z != b.z) {
                    return a.z < b.z ? -1 : 1;
                }
                return a.id.compareTo(b.id);
            }
        });
        return out;
    }

    public void ensure(int width, int height) {
        viewportW = Math.max(1, width);
        viewportH = Math.max(1, height);
        boolean changed = false;
        for (String id : IDS) {
            if (!items.containsKey(id)) {
                items.put(id, defaultItem(id, viewportW, viewportH, items.size() + 1));
                changed = true;
            }
        }
        if (changed) {
            resetMissingZ();
        }
        clampAll();
    }

    public void resetDefaults() {
        items.clear();
        int z = 1;
        for (String id : IDS) {
            items.put(id, defaultItem(id, viewportW, viewportH, z++));
        }
        clampAll();
    }

    private static Item defaultItem(String id, int w, int h, int z) {
        if ("target_hud".equals(id)) {
            return new Item(id, 8, 8, 116, 30, true, z);
        }
        if ("array_list".equals(id)) {
            return new Item(id, Math.max(8, w - 108), 8, 100, 68, true, z);
        }
        if ("keybinds".equals(id)) {
            return new Item(id, 8, 44, 96, 54, true, z);
        }
        if ("keystrokes".equals(id)) {
            return new Item(id, Math.max(8, w - 80), Math.max(8, h - 66), 72, 58, true, z);
        }
        if ("potion_hud".equals(id)) {
            return new Item(id, Math.max(8, (w - 140) / 2), 8, 140, 42, true, z);
        }
        if ("notifications".equals(id)) {
            return new Item(id, Math.max(8, (w - 150) / 2), 54, 150, 66, true, z);
        }
        return new Item(id, 8, 104, 140, 64, true, z); // inventory_hud
    }

    private void resetMissingZ() {
        int z = 1;
        for (String id : IDS) {
            Item item = items.get(id);
            if (item != null && item.z <= 0) {
                item.z = z;
            }
            z++;
        }
    }

    public void setViewport(int width, int height) {
        ensure(width, height);
    }

    public void beginEdit() {
        snapshot = copy();
    }

    public void cancelEdit() {
        if (snapshot == null) {
            return;
        }
        items.clear();
        for (Map.Entry<String, Item> entry : snapshot.items.entrySet()) {
            items.put(entry.getKey(), entry.getValue().copy());
        }
        viewportW = snapshot.viewportW;
        viewportH = snapshot.viewportH;
        snapshot = null;
    }

    public void commitEdit() {
        snapshot = null;
    }

    public HudLayout copy() {
        HudLayout copy = new HudLayout(viewportW, viewportH);
        copy.items.clear();
        for (Map.Entry<String, Item> entry : items.entrySet()) {
            copy.items.put(entry.getKey(), entry.getValue().copy());
        }
        return copy;
    }

    public void toggle(String id) {
        Item item = items.get(id);
        if (item != null) {
            item.enabled = !item.enabled;
        }
    }

    public void setEnabled(String id, boolean enabled) {
        Item item = items.get(id);
        if (item != null) {
            item.enabled = enabled;
        }
    }

    public void move(String id, int dx, int dy) {
        Item item = items.get(id);
        if (item == null) {
            return;
        }
        item.x = snapTo(item.x + dx);
        item.y = snapTo(item.y + dy);
        clamp(item);
    }

    public void resize(String id, int dw, int dh) {
        Item item = items.get(id);
        if (item == null) {
            return;
        }
        item.w = snapTo(Math.max(MIN_W, item.w + dw));
        item.h = snapTo(Math.max(MIN_H, item.h + dh));
        clamp(item);
    }

    public void moveTo(String id, int x, int y) {
        Item item = items.get(id);
        if (item == null) {
            return;
        }
        item.x = snapTo(x);
        item.y = snapTo(y);
        clamp(item);
    }

    public void resizeTo(String id, int w, int h) {
        Item item = items.get(id);
        if (item == null) {
            return;
        }
        item.w = snapTo(Math.max(MIN_W, w));
        item.h = snapTo(Math.max(MIN_H, h));
        clamp(item);
    }

    public void nudge(String id, int dx, int dy) {
        move(id, dx, dy);
    }

    public void raise(String id) {
        Item item = items.get(id);
        if (item == null) {
            return;
        }
        List<Item> list = ordered();
        int max = 0;
        for (Item other : list) {
            max = Math.max(max, other.z);
        }
        item.z = max + 1;
        normalizeZ();
    }

    public void lower(String id) {
        Item item = items.get(id);
        if (item == null) {
            return;
        }
        int min = Integer.MAX_VALUE;
        for (Item other : items.values()) {
            min = Math.min(min, other.z);
        }
        item.z = min - 1;
        normalizeZ();
    }

    private void normalizeZ() {
        List<Item> list = ordered();
        int z = 1;
        for (Item item : list) {
            item.z = z++;
        }
    }

    public Item hit(int x, int y) {
        List<Item> list = ordered();
        for (int i = list.size() - 1; i >= 0; i--) {
            Item item = list.get(i);
            if (item.contains(x, y)) {
                return item;
            }
        }
        return null;
    }

    public static int snapTo(int value) {
        return Math.round(value / (float) SNAP) * SNAP;
    }

    private void clampAll() {
        for (Item item : items.values()) {
            clamp(item);
        }
    }

    private void clamp(Item item) {
        item.w = Math.max(MIN_W, Math.min(item.w, Math.max(MIN_W, viewportW)));
        item.h = Math.max(MIN_H, Math.min(item.h, Math.max(MIN_H, viewportH)));
        item.x = Math.max(0, Math.min(item.x, Math.max(0, viewportW - item.w)));
        item.y = Math.max(0, Math.min(item.y, Math.max(0, viewportH - item.h)));
    }

    // 检查默认布局是否避开原版计分板、聊天与快捷栏区域。
    // Check that the default layout avoids vanilla scoreboard, chat and hotbar zones.
    public boolean avoidsVanillaZones() {
        int chatW = Math.min(viewportW, 320);
        int chatH = Math.min(viewportH, 180);
        int hotbarX = (viewportW - 182) / 2;
        int hotbarY = viewportH - 22;
        int scoreW = Math.min(200, viewportW);
        int scoreX = viewportW - scoreW;
        int scoreY = viewportH / 2 - 80;
        int scoreH = Math.min(160, viewportH);
        for (Item item : items.values()) {
            if (!item.enabled) {
                continue;
            }
            if (item.intersects(0, viewportH - chatH, chatW, chatH)) {
                return false;
            }
            if (item.intersects(hotbarX, hotbarY, 182, 22)) {
                return false;
            }
            if (item.intersects(scoreX, Math.max(0, scoreY), scoreW, scoreH)) {
                return false;
            }
        }
        return true;
    }

    public void save(Path path) throws IOException {
        StringBuilder text = new StringBuilder();
        text.append("nocturne-hud 1\n");
        text.append("viewport ").append(viewportW).append(' ').append(viewportH).append('\n');
        for (Item item : ordered()) {
            text.append("item ").append(item.id).append(' ')
                .append(item.x).append(' ').append(item.y).append(' ')
                .append(item.w).append(' ').append(item.h).append(' ')
                .append(item.enabled ? 1 : 0).append(' ').append(item.z).append('\n');
        }
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = path.resolveSibling(path.getFileName().toString() + ".new");
        Files.write(temp, text.toString().getBytes(StandardCharsets.UTF_8));
        Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    public static HudLayout load(Path path, int width, int height) throws IOException {
        HudLayout layout = new HudLayout(width, height);
        if (!Files.exists(path)) {
            return layout;
        }
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !"nocturne-hud 1".equals(lines.get(0).trim())) {
            throw new IOException("Unsupported HUD layout");
        }
        LinkedHashMap<String, Item> loaded = new LinkedHashMap<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] p = line.split(" ");
            if (p.length == 3 && "viewport".equals(p[0])) {
                continue;
            }
            if (p.length != 8 || !"item".equals(p[0])) {
                throw new IOException("Invalid HUD layout line: " + line);
            }
            String id = p[1];
            if (!isKnown(id)) {
                continue;
            }
            Item item = new Item(id, Integer.parseInt(p[2]), Integer.parseInt(p[3]),
                Integer.parseInt(p[4]), Integer.parseInt(p[5]),
                "1".equals(p[6]), Integer.parseInt(p[7]));
            loaded.put(id, item);
        }
        if (!loaded.isEmpty()) {
            layout.items.clear();
            layout.items.putAll(loaded);
        }
        layout.ensure(width, height);
        return layout;
    }

    public static String runtimeState(boolean enabled, boolean hasContent) {
        if (!enabled) {
            return null;
        }
        return hasContent ? "active" : "idle";
    }

    private static boolean isKnown(String id) {
        for (String known : IDS) {
            if (known.equals(id)) {
                return true;
            }
        }
        return false;
    }
}
