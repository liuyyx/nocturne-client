package nocturne.hud;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class HudTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) throws Exception {
        layout();
        runtimeStates();
        target();
        arrayList();
        keybinds();
        keystrokes();
        potions();
        notifications();
        inventory();
        System.out.println("HudTest passed: " + checks + " checks");
    }

    private static void layout() throws Exception {
        for (int[] size : new int[][] {{640, 360}, {960, 540}, {1280, 720}}) {
            HudLayout l = HudLayout.defaults(size[0], size[1]);
            check(l.avoidsVanillaZones(), "default layout avoids vanilla zones at " + size[0] + "x" + size[1]);
            check(l.item("target_hud").enabled, "target default enabled");
            for (String id : HudLayout.IDS) {
                check(l.item(id) != null, "component exists: " + id);
            }
        }
        HudLayout l = HudLayout.defaults(640, 360);
        l.beginEdit();
        HudLayout.Item target = l.item("target_hud");
        int oldX = target.x;
        l.move("target_hud", 3, 1);
        check(target.x % HudLayout.SNAP == 0 && target.y % HudLayout.SNAP == 0, "drag snaps to grid");
        l.move("target_hud", -9999, -9999);
        check(target.x == 0 && target.y == 0, "drag clamps top-left");
        l.move("target_hud", 9999, 9999);
        check(target.x + target.w <= 640 && target.y + target.h <= 360, "drag clamps bottom-right");
        l.resize("target_hud", 9999, 9999);
        check(target.w <= 640 && target.h <= 360 && target.x + target.w <= 640,
            "resize clamps to viewport");
        l.cancelEdit();
        check(l.item("target_hud").x == oldX && l.item("target_hud").y == 8,
            "cancel restores snapshot");
        l.raise("target_hud");
        List<HudLayout.Item> order = l.ordered();
        check(order.get(order.size() - 1).id.equals("target_hud"), "raise brings to front");
        check(l.hit(20, 20).id.equals("target_hud"), "topmost hit wins");
        l.lower("target_hud");
        check(l.ordered().get(0).id.equals("target_hud"), "lower sends to back");
        l.toggle("keybinds");
        check(!l.item("keybinds").enabled, "toggle disables component");

        Path dir = Files.createTempDirectory("hud-test-");
        Path file = dir.resolve("hud.conf");
        l.beginEdit();
        l.move("array_list", -100, 100);
        int savedX = l.item("array_list").x;
        int savedY = l.item("array_list").y;
        l.commitEdit();
        l.save(file);
        HudLayout loaded = HudLayout.load(file, 640, 360);
        check(loaded.item("array_list").x == savedX && loaded.item("array_list").y == savedY,
            "layout round-trip");
        check(!loaded.item("keybinds").enabled, "enabled round-trip");
        check(loaded.item("array_list").x + loaded.item("array_list").w <= 640,
            "saved item inside viewport");
        HudLayout resized = HudLayout.load(file, 480, 300);
        for (HudLayout.Item item : resized.ordered()) {
            check(item.x >= 0 && item.y >= 0 && item.x + item.w <= 480 && item.y + item.h <= 300,
                "resolution change clamps " + item.id);
        }
        resized.resetDefaults();
        for (HudLayout.Item item : resized.ordered()) {
            check(item.x >= 0 && item.y >= 0 && item.x + item.w <= 480 && item.y + item.h <= 300,
                "reset restores in-bounds defaults");
        }
        Files.deleteIfExists(file);
        Files.deleteIfExists(dir);
    }

    private static void runtimeStates() {
        check(HudLayout.runtimeState(false, true) == null, "disabled HUD runtime is null");
        check("idle".equals(HudLayout.runtimeState(true, false)), "enabled empty HUD runtime is idle");
        check("active".equals(HudLayout.runtimeState(true, true)), "enabled content HUD runtime is active");
        TargetHud target = new TargetHud();
        check("idle".equals(HudLayout.runtimeState(true, target.current() != null)),
            "target idle without target");
        target.setWorld("w");
        target.setTarget(new TargetHud.Target("t", "T", "skin", 20f, 20f));
        check("active".equals(HudLayout.runtimeState(true, target.current() != null)),
            "target active with target");
        NotificationHud notices = new NotificationHud();
        check("idle".equals(HudLayout.runtimeState(true, notices.active() > 0)),
            "notifications idle empty");
        notices.push("n", "hello", "info", false, 1f);
        check("active".equals(HudLayout.runtimeState(true, notices.active() > 0)),
            "notifications active non-empty");
        PotionHud potions = new PotionHud();
        check("idle".equals(HudLayout.runtimeState(true, potions.size() > 0)), "potions idle empty");
        potions.add("speed", "Speed", 1, 100, false);
        check("active".equals(HudLayout.runtimeState(true, potions.size() > 0)), "potions active non-empty");
    }

    private static void target() {
        TargetHud hud = new TargetHud();
        hud.setWorld("world-1");
        TargetHud.Target a = new TargetHud.Target("A", "Aria", "skin-a", 14f, 20f);
        hud.setTarget(a);
        hud.update(0.25f);
        check(hud.current() == a && hud.alpha() == 1f, "target A shown");
        check(hud.current().shownHealth() == 14f, "target A health matches");
        TargetHud.Target b = new TargetHud.Target("B", "BartholomewLongName", "skin-b", 0f, 40f);
        hud.setTarget(b);
        hud.update(0.25f);
        check(hud.current() == b && hud.current().shownHealth() == 0f, "target B replaced A without stale values");
        check(hud.current().maxHealth == 40f, "max health change");
        hud.setTarget(null);
        check(hud.isShowingEmpty() && hud.emptyAlpha() == 1f, "empty state begins fade");
        hud.update(0.1f);
        float fading = hud.emptyAlpha();
        hud.setTarget(null);
        check(hud.emptyAlpha() == fading, "repeated empty does not reset fade");
        hud.update(0.5f);
        check(!hud.isShowingEmpty(), "empty state fades out");
        hud.setTarget(a);
        hud.update(0.05f);
        check(hud.current() == a && hud.alpha() > 0f, "target fades in");
        float alpha = hud.alpha();
        hud.setTarget(new TargetHud.Target("A", "Aria", "skin-a", 14f, 20f));
        check(hud.alpha() == alpha, "identical target update keeps fade");
        hud.setTarget(a);
        hud.setWorld("world-2");
        check(hud.current() == null && !hud.isShowingEmpty(), "world switch clears immediately");
        check(hud.transitions() >= 4, "transitions counted");
    }

    private static void arrayList() {
        ArrayListHud hud = new ArrayListHud();
        List<ArrayListHud.Entry> entries = new ArrayList<>();
        entries.add(new ArrayListHud.Entry("b", "Beta", "乙", true));
        entries.add(new ArrayListHud.Entry("a", "AlphaLong", "甲长", true));
        entries.add(new ArrayListHud.Entry("c", "Gamma", "丙", true));
        entries.add(new ArrayListHud.Entry("d", "Equal2", "等二", true));
        entries.add(new ArrayListHud.Entry("e", "Equal1", "等一", true));
        entries.add(new ArrayListHud.Entry("z", "Off", "关", false));
        hud.setEntries(entries);
        List<String> en = hud.ordered(new ArrayListHud.Width() {
            @Override
            public int width(String text) {
                if ("Equal1".equals(text) || "Equal2".equals(text)) {
                    return 60;
                }
                return text.length() * 10;
            }
        });
        check(en.size() == 5, "disabled entry excluded");
        check(en.get(0).equals("AlphaLong"), "longest first");
        check(en.indexOf("Equal2") < en.indexOf("Equal1"), "equal width stable by ID");
        check(en.get(4).equals("Beta") || en.get(4).equals("Gamma"), "short entries sorted");
        hud.setChinese(true);
        List<String> zh = hud.ordered(null);
        check(zh.contains("甲长") && !zh.contains("AlphaLong"), "language switch uses zh text");
        hud.setEnabled("a", false);
        hud.setEnabled("a", true);
        check(hud.activeCount() == 5, "disable/enable restores count");
        check(hud.ordered(null).size() == 5, "no duplicate after re-enable");
    }

    private static void keybinds() throws Exception {
        KeybindHud hud = new KeybindHud();
        hud.add("sprint", "Sprint", "R");
        hud.add("array", "ArrayList", "Insert");
        hud.rebind("sprint", "V");
        check(hud.bindings().get(0).key.equals("V"), "rebind updates key");
        hud.unbind("array");
        check(hud.bindings().size() == 1, "unbind removes binding");
        hud.add("menu", "Menu", "V");
        check("sprint".equals(hud.conflictOf("menu")), "conflict reported");
        check(!hud.conflictLabels().isEmpty(), "conflict labels non-empty");
        Path dir = Files.createTempDirectory("keybind-test-");
        Path file = dir.resolve("keybinds.conf");
        hud.save(file);
        KeybindHud loaded = KeybindHud.load(file);
        check(loaded.bindings().size() == 2, "keybind persistence count");
        check(loaded.bindings().get(0).key.equals("V"), "keybind persistence key");
        check("sprint".equals(loaded.conflictOf("menu")), "conflict survives restart");
        KeybindHud cleared = new KeybindHud();
        cleared.add("only", "Only", "K");
        cleared.unbind("only");
        cleared.save(file);
        KeybindHud emptyReload = KeybindHud.load(file);
        check(emptyReload.bindings().isEmpty(), "empty binding table round-trip");
        KeybindHud spaced = new KeybindHud();
        spaced.add("editor", "HUD editor", "F8");
        spaced.add("menu", "Menu", "Right Shift");
        spaced.add("attack", "Attack", "G");
        spaced.save(file);
        KeybindHud spacedReload = KeybindHud.load(file);
        check(spacedReload.bindings().size() == 3, "spaced label binding count");
        check("HUD editor".equals(spacedReload.bindings().get(0).label)
                && "F8".equals(spacedReload.bindings().get(0).key),
            "spaced label round-trip");
        check("Menu".equals(spacedReload.bindings().get(1).label)
                && "Right Shift".equals(spacedReload.bindings().get(1).key),
            "multi-word key round-trip");
        check("F8".equals(spacedReload.keyFor("editor", "F7")), "editor key lookup");
        check("F7".equals(spacedReload.keyFor("missing", "F7")), "missing key fallback");
        check("F7".equals(new KeybindHud().keyFor("editor", "F7")), "empty keybinds fallback");
        KeybindHud unbound = new KeybindHud();
        unbound.add("editor", "HUD editor", "none");
        check("F7".equals(unbound.keyFor("editor", "F7")), "none key fallback");
        check("F8".equals(KeybindHud.lwjglKeyName("f8")), "LWJGL F8 name");
        check("RSHIFT".equals(KeybindHud.lwjglKeyName("Right Shift")), "LWJGL multi-word name");
        check("G".equals(KeybindHud.lwjglKeyName("g")), "LWJGL letter name");
        check("ESCAPE".equals(KeybindHud.lwjglKeyName("esc")), "LWJGL escape alias");
        check("".equals(KeybindHud.lwjglKeyName("")), "empty key name");
        Files.deleteIfExists(file);
        Files.deleteIfExists(dir);
    }

    private static void keystrokes() {
        KeystrokesHud hud = new KeystrokesHud();
        hud.press("W");
        hud.press("A");
        check(hud.isPressed("W") && hud.isPressed("A"), "combo pressed");
        hud.release("W");
        check(!hud.isPressed("W") && hud.isPressed("A"), "single release");
        hud.setFocused(false);
        check(hud.pressed().isEmpty() && !hud.focused(), "focus loss releases all");
        hud.press("W");
        check(!hud.isPressed("W"), "unfocused input ignored");
        hud.setFocused(true);
        hud.press("Space");
        check(hud.isPressed("Space"), "press after refocus");
        hud.releaseAll();
        check(hud.pressed().isEmpty(), "releaseAll clears");
    }

    private static void potions() {
        PotionHud hud = new PotionHud();
        hud.add("speed", "Speed", 1, 200, false);
        check(hud.effects().get(0).durationText().equals("0:10"), "duration seconds");
        hud.refresh("speed", 400);
        check(hud.effects().get(0).durationText().equals("0:20"), "refresh duration");
        hud.upgrade("speed", 2);
        check(hud.effects().get(0).level().equals(" III"), "upgrade level");
        hud.add("night", "Night Vision", 0, 0, true);
        check(effect(hud, "night").durationText().equals("∞"), "infinite marker");
        hud.tick(100);
        check(hud.size() == 2, "partial tick keeps effects");
        hud.tick(300);
        check(hud.size() == 1, "expired effect removed");
        check(effect(hud, "night") != null, "infinite effect remains");
        hud.clear();
        check(hud.size() == 0, "clear removes all effects");
    }

    private static PotionHud.Effect effect(PotionHud hud, String id) {
        for (PotionHud.Effect effect : hud.effects()) {
            if (effect.id.equals(id)) {
                return effect;
            }
        }
        return null;
    }

    private static void notifications() {
        NotificationHud hud = new NotificationHud();
        for (int i = 0; i < 20; i++) {
            hud.push("n" + i, "Message " + i + (i % 3 == 0 ? " with a very long payload" : ""),
                i % 2 == 0 ? "info" : "warn", i == 1, 1.0f + (i % 3));
        }
        check(hud.visible().size() == NotificationHud.MAX_VISIBLE, "visible bounded");
        check(hud.pending() == 15, "20 notices keep 15 queued");
        check(hud.active() <= NotificationHud.MAX_VISIBLE + NotificationHud.MAX_QUEUE,
            "queue bounded");
        check("n0".equals(hud.visible().get(0).id) && "n4".equals(hud.visible().get(4).id),
            "visible keeps push order");
        hud.push("n0", "Updated duplicate", "info", false, 1.0f);
        NotificationHud.Notice merged = null;
        for (NotificationHud.Notice notice : hud.visible()) {
            if ("n0".equals(notice.id)) {
                merged = notice;
            }
        }
        check(merged != null && merged.count == 2 && merged.message.equals("Updated duplicate"),
            "duplicate merged");
        boolean failure = false;
        for (NotificationHud.Notice notice : hud.visible()) {
            failure |= notice.failure;
        }
        check(failure, "failure flag visible");
        NotificationHud queued = new NotificationHud();
        for (int i = 0; i < NotificationHud.MAX_VISIBLE + NotificationHud.MAX_QUEUE + 4; i++) {
            queued.push("q" + i, "Queued " + i, "info", false, 1f);
        }
        check(queued.active() == NotificationHud.MAX_VISIBLE + NotificationHud.MAX_QUEUE,
            "overflow drops oldest and stays bounded");
        queued.push("q5", "Queued 5 merged in queue", "info", false, 1f);
        check(queued.pending() == NotificationHud.MAX_QUEUE, "queued duplicate replaces in place");
        for (int i = 0; i < 100; i++) {
            hud.tick(1.0f);
            queued.tick(1.0f);
        }
        check(hud.active() == 0 && hud.visible().isEmpty() && hud.pending() == 0,
            "queue drains to zero");
        check(queued.active() == 0, "overflow queue drains");
    }

    private static void inventory() {
        InventoryHud hud = new InventoryHud();
        check(hud.isEmpty() && hud.slots().size() == InventoryHud.SLOTS, "empty inventory");
        List<InventoryHud.Slot> half = new ArrayList<>();
        for (int i = 0; i < 18; i++) {
            half.add(new InventoryHud.Slot("minecraft:stone", 64));
        }
        hud.setInventory(half);
        check(hud.occupied() == 18 && hud.totalItems() == 18 * 64, "half inventory counts");
        hud.setCount(0, 3);
        check(hud.slots().get(0).count == 3 && hud.totalItems() == 17 * 64 + 3, "stack count change");
        check(half.get(0).count == 64, "display copy does not mutate source");
        List<InventoryHud.Slot> full = new ArrayList<>();
        for (int i = 0; i < InventoryHud.SLOTS; i++) {
            full.add(new InventoryHud.Slot("minecraft:dirt", 64));
        }
        hud.setInventory(full);
        check(hud.occupied() == 36 && hud.totalItems() == 36 * 64, "full inventory");
        hud.clear();
        check(hud.isEmpty() && hud.totalItems() == 0, "world switch clears old slots");
    }
}
