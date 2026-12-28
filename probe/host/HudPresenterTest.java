package nocturne;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nocturne.hud.HudLayout;

/** Pure Java 8 fake-host checks for the shared HUD presenter. */
public final class HudPresenterTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class FakeGuard implements HudCapabilities.InventoryGuard {
        boolean faulted;
        int faults;

        @Override
        public boolean inventoryFaulted() {
            return faulted;
        }

        @Override
        public void inventoryFault(RuntimeException error) {
            faulted = true;
            faults++;
        }
    }

    private static final class FakeHost implements HudCapabilities.Context,
            HudCapabilities.SettingsView, HudCapabilities.WorldView, HudCapabilities.ScreenView,
            HudCapabilities.PlayerView, HudCapabilities.InventoryView, HudCapabilities.KeyState,
            HudCapabilities.FontView, HudCapabilities.Render, HudCapabilities.RuntimeReporter {
        final Path stateDir;
        final Map<String, Boolean> flags = new HashMap<>();
        final List<String> runtimeEvents = new ArrayList<>();
        final List<String> texts = new ArrayList<>();
        final List<String> fillEvents = new ArrayList<>();
        final List<HudCapabilities.Slot> slots = new ArrayList<>();
        final List<HudCapabilities.PotionEffect> potions = new ArrayList<>();
        final Set<Integer> keysDown = new HashSet<>();
        final Set<Integer> buttonsDown = new HashSet<>();
        boolean chinese;
        String overlayKey = "RSHIFT";
        int nameScale = 100;
        boolean inWorld = true;
        long worldId = 7L;
        boolean ready = true;
        boolean open;
        HudCapabilities.Target target;
        int armor;
        int food;
        boolean focused = true;
        RuntimeException slotsFailure;
        int slotsCalls;
        boolean supportsEditor;
        boolean compactTarget;
        boolean targetFade;
        boolean readyNotice = true;
        boolean runtimeRequiresContent = true;
        int panelBackground = HudCapabilities.DEFAULT_PANEL_BACKGROUND;
        int panelAccent = HudCapabilities.DEFAULT_PANEL_ACCENT;
        int inventorySlot = HudCapabilities.DEFAULT_INVENTORY_SLOT;
        Integer forcedItemColor;

        FakeHost(Path stateDir) {
            this.stateDir = stateDir;
            for (String id : new String[] {"hudTarget", "hudArrayList", "hudKeybinds",
                    "hudKeystrokes", "hudPotions", "hudNotifications", "hudInventory"}) {
                flags.put(id, true);
            }
            for (String id : new String[] {"killAura", "scaffold", "stealer", "invManager",
                    "names", "worldEsp", "worldTraj", "worldOre"}) {
                flags.put(id, false);
            }
            for (int i = 0; i < 36; i++) {
                slots.add(new HudCapabilities.Slot("", 0));
            }
        }

        void hudOnly(String... enabled) {
            Set<String> keep = new HashSet<>(Arrays.asList(enabled));
            for (String id : new String[] {"hudTarget", "hudArrayList", "hudKeybinds",
                    "hudKeystrokes", "hudPotions", "hudNotifications", "hudInventory"}) {
                flags.put(id, keep.contains(id));
            }
        }

        String lastRuntime(String id) {
            String prefix = id + ":";
            String last = null;
            for (String event : runtimeEvents) {
                if (event.startsWith(prefix)) {
                    last = event.substring(prefix.length());
                }
            }
            return last;
        }

        @Override
        public HudCapabilities.SettingsView settings() {
            return this;
        }

        @Override
        public Path stateDir() {
            return stateDir;
        }

        @Override
        public HudCapabilities.WorldView world() {
            return this;
        }

        @Override
        public HudCapabilities.ScreenView screen() {
            return this;
        }

        @Override
        public HudCapabilities.PlayerView player() {
            return this;
        }

        @Override
        public HudCapabilities.InventoryView inventory() {
            return this;
        }

        @Override
        public List<HudCapabilities.PotionEffect> potions() {
            return potions;
        }

        @Override
        public HudCapabilities.KeyState keys() {
            return this;
        }

        @Override
        public HudCapabilities.FontView font() {
            return this;
        }

        @Override
        public HudCapabilities.Render render() {
            return this;
        }

        @Override
        public HudCapabilities.RuntimeReporter runtime() {
            return this;
        }

        @Override
        public boolean supportsEditor() {
            return supportsEditor;
        }

        @Override
        public boolean compactTarget() {
            return compactTarget;
        }

        @Override
        public boolean targetFade() {
            return targetFade;
        }

        @Override
        public boolean readyNotice() {
            return readyNotice;
        }

        @Override
        public boolean runtimeRequiresContent() {
            return runtimeRequiresContent;
        }

        @Override
        public int panelBackground() {
            return panelBackground;
        }

        @Override
        public int panelAccent() {
            return panelAccent;
        }

        @Override
        public int inventorySlotBackground() {
            return inventorySlot;
        }

        @Override
        public int inventoryItemColor(int hash) {
            if (forcedItemColor != null) {
                return forcedItemColor.intValue();
            }
            return HudCapabilities.Context.super.inventoryItemColor(hash);
        }

        @Override
        public boolean flag(String id, boolean fallback) {
            Boolean value = flags.get(id);
            return value == null ? fallback : value;
        }

        @Override
        public String overlayKey() {
            return overlayKey;
        }

        @Override
        public int nameScale() {
            return nameScale;
        }

        @Override
        public boolean chinese() {
            return chinese;
        }

        @Override
        public boolean inWorld() {
            return inWorld;
        }

        @Override
        public long id() {
            return worldId;
        }

        @Override
        public boolean ready() {
            return ready;
        }

        @Override
        public boolean open() {
            return open;
        }

        @Override
        public HudCapabilities.Target target() {
            return target;
        }

        @Override
        public int armor() {
            return armor;
        }

        @Override
        public int food() {
            return food;
        }

        @Override
        public List<HudCapabilities.Slot> slots() {
            slotsCalls++;
            if (slotsFailure != null) {
                throw slotsFailure;
            }
            return new ArrayList<>(slots);
        }

        @Override
        public int selectedSlot() {
            return 0;
        }

        @Override
        public boolean focused() {
            return focused;
        }

        @Override
        public boolean keyDown(int glfwKey) {
            return keysDown.contains(glfwKey);
        }

        @Override
        public boolean mouseDown(int glfwButton) {
            return buttonsDown.contains(glfwButton);
        }

        @Override
        public int textWidth(String text) {
            return text == null ? 0 : text.length() * 6;
        }

        @Override
        public int fontHeight() {
            return 9;
        }

        @Override
        public void fill(int x, int y, int w, int h, int color) {
            fillEvents.add(Integer.toHexString(color) + "@" + x + "," + y + "," + w + "," + h);
        }

        @Override
        public void outline(int x, int y, int w, int h, int color) {
            fillEvents.add("outline:" + color + "@" + x + "," + y);
        }

        @Override
        public void text(String text, int x, int y, int color) {
            texts.add(text);
        }

        @Override
        public void centered(String text, int x, int y, int color) {
            texts.add(text);
        }

        @Override
        public void runtime(String id, String token) {
            runtimeEvents.add(id + ":" + token);
        }
    }

    private static Path tempDir() throws Exception {
        return Files.createTempDirectory("hud-presenter-test-");
    }

    private static boolean containsText(FakeHost host, String text) {
        return host.texts.contains(text);
    }

    private static void editorConfigLanguageAndNotices() throws Exception {
        Path dir = tempDir();
        Files.write(dir.resolve("hud-keybinds.conf"), ("nocturne-keybinds 1\n"
                + "bind editor HUD editor F8\n"
                + "bind attack Attack G\n").getBytes(StandardCharsets.UTF_8));
        FakeHost host = new FakeHost(dir);
        host.supportsEditor = true;
        host.compactTarget = true;
        host.targetFade = true;
        host.readyNotice = false;
        host.runtimeRequiresContent = false;
        HudPresenter presenter = new HudPresenter(host);
        check("F8".equals(presenter.keyFor("editor", "F7")), "custom editor key loaded");
        check("F9".equals(presenter.keyFor("language", "F9")), "language default added");
        check("RSHIFT".equals(presenter.keyFor("menu", "RSHIFT")), "menu default added");
        check("G".equals(presenter.keyFor("attack", "-")), "custom binding loaded");
        presenter.render(640, 360);
        HudLayout.Item original = presenter.item("array_list");
        int originalX = original.x;
        int originalY = original.y;
        presenter.beginEdit();
        presenter.setSelected("keybinds");
        presenter.moveItem("keybinds", 40, 50);
        presenter.resizeItem("keybinds", 120, 80);
        presenter.nudgeSelected(4, 0);
        presenter.setEditorKeyLabel("F8");
        host.texts.clear();
        presenter.render(640, 360);
        check(presenter.editing(), "editor remains active");
        check(host.texts.toString().contains("F8 save"), "editor bar uses current key");
        check(host.texts.toString().contains("selected=keybinds"), "editor selected label");
        check(host.fillEvents.toString().contains("outline:"), "editor draws outline");
        presenter.saveLayout();
        presenter.commitEdit();
        check(Files.exists(dir.resolve("hud.conf")), "hud.conf saved");
        check(Files.exists(dir.resolve("hud-keybinds.conf")), "hud-keybinds.conf saved");
        String layoutText = new String(Files.readAllBytes(dir.resolve("hud.conf")),
                StandardCharsets.UTF_8);
        check(layoutText.contains("item keybinds 44 52 120 80"), "layout coordinates saved");
        String bindText = new String(Files.readAllBytes(dir.resolve("hud-keybinds.conf")),
                StandardCharsets.UTF_8);
        check(bindText.contains("bind editor HUD editor F8"), "editor binding preserved");
        check(bindText.contains("bind language Language F9"), "language binding saved");

        presenter.beginEdit();
        presenter.moveItem("array_list", 200, 200);
        presenter.cancelEdit();
        check(presenter.item("array_list").x == originalX
                && presenter.item("array_list").y == originalY, "editor cancel restores layout");

        FakeHost secondHost = new FakeHost(dir);
        secondHost.supportsEditor = true;
        secondHost.compactTarget = true;
        secondHost.targetFade = true;
        secondHost.readyNotice = false;
        secondHost.runtimeRequiresContent = false;
        HudPresenter reloaded = new HudPresenter(secondHost);
        check("F8".equals(reloaded.keyFor("editor", "F7")), "editor key survives reload");
        reloaded.render(640, 360);
        check(reloaded.item("keybinds").x == 44 && reloaded.item("keybinds").y == 52
                && reloaded.item("keybinds").w == 120 && reloaded.item("keybinds").h == 80,
                "layout reloaded from disk");

        secondHost.flags.put("killAura", true);
        secondHost.flags.put("hudArrayList", true);
        secondHost.chinese = true;
        secondHost.texts.clear();
        reloaded.render(640, 360);
        check(containsText(secondHost, "杀戮光环"), "chinese array label rendered");
        secondHost.chinese = false;
        secondHost.texts.clear();
        reloaded.render(640, 360);
        check(containsText(secondHost, "Kill Aura"), "english array label restored");
        check(!containsText(secondHost, "杀戮光环"), "old language label not retained");

        reloaded.pushNotice("notice-1", "Held notice", "info", false, 4f);
        secondHost.texts.clear();
        reloaded.render(640, 360);
        check(containsText(secondHost, "Held notice"), "notification rendered");
        check(reloaded.noticesVisible() >= 1, "notification visible count");
        check(secondHost.runtimeEvents.toString().contains("hudNotifications:active"),
                "forge notification runtime active");
        Files.deleteIfExists(dir.resolve("hud.conf"));
        Files.deleteIfExists(dir.resolve("hud-keybinds.conf"));
        Files.deleteIfExists(dir);
    }

    private static void runtimeModesLeaveAndFabricSemantics() throws Exception {
        Path dir = tempDir();
        FakeHost forge = new FakeHost(dir);
        forge.supportsEditor = true;
        forge.readyNotice = false;
        forge.runtimeRequiresContent = false;
        forge.hudOnly();
        forge.runtimeEvents.clear();
        HudPresenter presenter = new HudPresenter(forge);
        presenter.render(640, 360);
        check("null".equals(forge.lastRuntime("hudTarget")), "all HUD off clears target runtime");
        check("null".equals(forge.lastRuntime("hudInventory")), "all HUD off clears inventory runtime");
        check(!containsText(forge, "Kill Aura"), "all HUD off skips module draw");

        forge.hudOnly("hudTarget");
        forge.target = null;
        forge.runtimeEvents.clear();
        presenter.render(640, 360);
        check("active".equals(forge.lastRuntime("hudTarget")), "forge enabled HUD reports active");
        check("active".equals(forge.lastRuntime("hudInventory")) == false,
                "disabled inventory reports null");

        forge.runtimeEvents.clear();
        forge.inWorld = false;
        presenter.render(640, 360);
        check("null".equals(forge.lastRuntime("hudTarget")), "early render clears runtime");
        forge.inWorld = true;
        forge.ready = false;
        presenter.tick();
        check("null".equals(forge.lastRuntime("hudTarget")), "tick clears runtime when not ready");
        forge.ready = true;
        forge.target = new HudCapabilities.Target("p", "Steve", 20f, 20f, true);
        presenter.render(640, 360);
        check("active".equals(forge.lastRuntime("hudTarget")), "runtime active after recovery");
        forge.open = true;
        forge.runtimeEvents.clear();
        presenter.render(640, 360);
        check("active".equals(forge.lastRuntime("hudTarget")),
                "open screen keeps HUD runtime active");
        forge.open = false;
        forge.runtimeEvents.clear();
        presenter.leaveWorld();
        check("null".equals(forge.lastRuntime("hudTarget")), "leaveWorld clears target runtime");
        check("null".equals(forge.lastRuntime("hudInventory")), "leaveWorld clears inventory runtime");
        check(presenter.item("target_hud").enabled, "leaveWorld keeps layout item state");

        FakeHost fabric = new FakeHost(dir);
        fabric.supportsEditor = false;
        fabric.targetFade = false;
        fabric.compactTarget = false;
        fabric.readyNotice = true;
        fabric.runtimeRequiresContent = true;
        fabric.hudOnly("hudTarget", "hudNotifications");
        fabric.target = null;
        HudPresenter fabricPresenter = new HudPresenter(fabric);
        check("NONE".equals(fabricPresenter.keyFor("editor", "NONE")),
                "fabric does not advertise editor binding");
        check("NONE".equals(fabricPresenter.keyFor("language", "NONE")),
                "fabric does not advertise language binding");
        fabric.runtimeEvents.clear();
        fabricPresenter.render(640, 360);
        check("idle".equals(fabric.lastRuntime("hudTarget")), "fabric empty target reports idle");
        check("active".equals(fabric.lastRuntime("hudNotifications")),
                "fabric ready notice reports active");
        fabric.target = new HudCapabilities.Target("player", "Steve", 20f, 20f, true);
        fabric.armor = 7;
        fabric.food = 13;
        fabricPresenter.item("target_hud").w = 200;
        fabric.texts.clear();
        fabricPresenter.render(640, 360);
        check(containsText(fabric, "HP 20/20 ARM 7 FOOD 13"),
                "fabric target shows armor and food");
        check(!fabric.texts.contains("No target"), "fabric does not draw forge empty target");
        Files.deleteIfExists(dir);
    }

    private static void targetEmptyFadeAndCompact() throws Exception {
        Path dir = tempDir();
        FakeHost forge = new FakeHost(dir);
        forge.supportsEditor = true;
        forge.readyNotice = false;
        forge.compactTarget = true;
        forge.targetFade = true;
        forge.runtimeRequiresContent = false;
        forge.hudOnly("hudTarget");
        forge.target = new HudCapabilities.Target("player", "Steve", 14f, 20f, true);
        HudPresenter presenter = new HudPresenter(forge);
        presenter.render(640, 360);
        Thread.sleep(40L);
        forge.texts.clear();
        presenter.render(640, 360);
        check(containsText(forge, "14/20"), "forge compact target shows health");
        check(!forge.texts.toString().contains("ARM"), "forge compact target omits armor/food");
        forge.target = null;
        forge.texts.clear();
        presenter.render(640, 360);
        check(containsText(forge, "No target"), "target removal fades through empty state");
        for (int i = 0; i < 4; i++) {
            Thread.sleep(110L);
            forge.texts.clear();
            presenter.render(640, 360);
        }
        check(!containsText(forge, "No target"), "empty target fades out");
        Files.deleteIfExists(dir);
    }

    private static void inventoryConfirmedAndFaultIsolation() throws Exception {
        Path dir = tempDir();
        FakeHost forge = new FakeHost(dir);
        forge.supportsEditor = true;
        forge.readyNotice = false;
        forge.runtimeRequiresContent = false;
        forge.hudOnly("hudArrayList", "hudInventory");
        forge.flags.put("killAura", true);
        FakeGuard guard = new FakeGuard();
        forge.slots.set(0, new HudCapabilities.Slot("diamond_sword", 2));
        forge.slots.set(1, new HudCapabilities.Slot("apple", 5));
        HudPresenter presenter = new HudPresenter(forge, guard);
        forge.texts.clear();
        presenter.render(640, 360);
        check(containsText(forge, "Kill Aura"), "other HUD component rendered");
        check(containsText(forge, "2"), "confirmed slot count 2 rendered");
        check(containsText(forge, "5"), "confirmed slot count 5 rendered");
        check("active".equals(forge.lastRuntime("hudInventory")),
                "confirmed inventory reports active");

        forge.slots.set(0, new HudCapabilities.Slot("diamond_sword", 3));
        forge.texts.clear();
        presenter.render(640, 360);
        check(containsText(forge, "3"), "confirmed update visible next frame");
        int callsBeforeFault = forge.slotsCalls;
        forge.slotsFailure = new RuntimeException("inventory fault");
        forge.texts.clear();
        presenter.render(640, 360);
        check(guard.faults == 1 && guard.faulted, "inventory fault caught once");
        check(!forge.fillEvents.isEmpty(), "presenter continues after fault");
        check(containsText(forge, "Kill Aura"), "other components continue after inventory fault");
        check(!containsText(forge, "3"), "faulted inventory not drawn from old snapshot");
        presenter.render(640, 360);
        check(forge.slotsCalls == callsBeforeFault + 1, "faulted inventory skips repeated reads");

        guard.faulted = false;
        forge.slotsFailure = null;
        forge.slots.set(0, new HudCapabilities.Slot("diamond_sword", 9));
        forge.texts.clear();
        presenter.render(640, 360);
        check(containsText(forge, "9"), "recovered inventory shows new confirmed count");
        check(forge.slotsCalls > callsBeforeFault + 1, "recovery resumes confirmed reads");
        Files.deleteIfExists(dir);
    }

    private static void allOffEditingAndPalette() throws Exception {
        Path dir = tempDir();
        FakeHost forge = new FakeHost(dir);
        forge.supportsEditor = true;
        forge.readyNotice = false;
        forge.compactTarget = true;
        forge.targetFade = true;
        forge.runtimeRequiresContent = false;
        forge.hudOnly();
        forge.target = new HudCapabilities.Target("player", "Steve", 14f, 20f, true);
        HudPresenter presenter = new HudPresenter(forge);
        presenter.render(640, 360);
        check(!forge.texts.toString().contains("selected="), "all-off non-edit has no editor ui");
        forge.fillEvents.clear();
        forge.texts.clear();
        presenter.beginEdit();
        presenter.render(640, 360);
        check(forge.fillEvents.toString().contains("outline:"),
                "all-off editing still draws editor outlines");
        check(forge.texts.toString().contains("selected=target_hud"),
                "all-off editing still draws editor hint");
        check(!presenter.item("target_hud").enabled, "all-off layout starts disabled");
        presenter.toggleSelected();
        check(presenter.item("target_hud").enabled, "G enables selected item");
        forge.texts.clear();
        presenter.render(640, 360);
        check(presenter.item("target_hud").enabled, "editing keeps G toggled enabled");
        check(containsText(forge, "14/20"),
                "editing shows target even with zero fade alpha");
        presenter.toggleSelected();
        presenter.render(640, 360);
        check(!presenter.item("target_hud").enabled, "second G toggles item off while editing");
        presenter.resetLayout();
        check(presenter.item("target_hud").enabled, "R reset restores layout enabled in editing");
        presenter.cancelEdit();

        check(HudCapabilities.LEGACY_PANEL_BACKGROUND == 0xD1121417,
                "legacy panel background alpha/rgb");
        check(HudCapabilities.LEGACY_PANEL_ACCENT == 0xF226C69C,
                "legacy panel accent alpha/rgb");
        check(HudCapabilities.LEGACY_INVENTORY_SLOT == 0xEB212429,
                "legacy inventory slot alpha/rgb");
        int legacy = HudCapabilities.legacyInventoryItemColor(0x123456);
        check((legacy >>> 24) == 0xF2, "legacy inventory color alpha 0.95");
        int r = Math.round((0.35f + ((0x123456 >> 16) & 0x3F) / 100f) * 255f);
        check(((legacy >> 16) & 255) == r, "legacy inventory color red formula");

        FakeHost sentinel = new FakeHost(dir);
        sentinel.supportsEditor = true;
        sentinel.readyNotice = false;
        sentinel.hudOnly("hudInventory");
        sentinel.panelBackground = 0x11223344;
        sentinel.panelAccent = 0x55667788;
        sentinel.inventorySlot = 0x99AABBCC;
        sentinel.forcedItemColor = 0xDDEEFF00;
        sentinel.slots.set(0, new HudCapabilities.Slot("stone", 1));
        sentinel.texts.clear();
        new HudPresenter(sentinel).render(640, 360);
        String fills = sentinel.fillEvents.toString();
        check(fills.contains("11223344@"), "panel background uses capability hook");
        check(fills.contains("55667788@"), "panel accent uses capability hook");
        check(fills.contains("99aabbcc@"), "inventory slot uses capability hook");
        check(fills.contains("ddeeff00@"), "inventory item color uses capability hook");
        Files.deleteIfExists(dir);
    }

    private static void firstFrameEditSaveAndSettingsSync() throws Exception {
        Path dir = tempDir();
        FakeHost host = new FakeHost(dir);
        host.supportsEditor = true;
        host.readyNotice = false;
        host.runtimeRequiresContent = false;
        for (String id : new String[] {"hudTarget", "hudKeybinds", "hudKeystrokes",
                "hudPotions", "hudNotifications", "hudInventory"}) {
            host.flags.put(id, false);
        }
        host.flags.put("hudArrayList", true);
        HudPresenter presenter = new HudPresenter(host);
        presenter.beginEdit();
        check(!presenter.item("target_hud").enabled,
                "first-frame edit initializes disabled target from settings");
        check(presenter.item("array_list").enabled,
                "first-frame edit initializes enabled array from settings");
        presenter.moveItem("array_list", 200, 200);
        presenter.saveLayout();
        presenter.commitEdit();
        String saved = new String(Files.readAllBytes(dir.resolve("hud.conf")),
                StandardCharsets.UTF_8);
        check(saved.contains("item target_hud 8 8 116 30 0"),
                "first-frame edit save writes disabled target");
        check(saved.contains("item array_list 200 200 100 68 1"),
                "first-frame edit save writes moved enabled array");

        Path dir2 = tempDir();
        FakeHost changing = new FakeHost(dir2);
        changing.supportsEditor = true;
        changing.readyNotice = false;
        changing.runtimeRequiresContent = false;
        changing.hudOnly();
        HudPresenter editor = new HudPresenter(changing);
        editor.render(640, 360);
        editor.beginEdit();
        changing.flags.put("hudArrayList", true);
        editor.render(640, 360);
        check(editor.item("array_list").enabled,
                "settings enable syncs into editing layout");
        changing.flags.put("hudArrayList", false);
        editor.render(640, 360);
        check(!editor.item("array_list").enabled,
                "settings disable syncs into editing layout");
        editor.setSelected("array_list");
        editor.toggleSelected();
        changing.flags.put("hudArrayList", false);
        editor.render(640, 360);
        check(editor.item("array_list").enabled,
                "G override is retained over settings while editing");
        editor.resetLayout();
        editor.render(640, 360);
        check(editor.item("array_list").enabled && editor.item("target_hud").enabled,
                "R reset override is retained over settings while editing");
        editor.cancelEdit();
        editor.render(640, 360);
        check(!editor.item("array_list").enabled && !editor.item("target_hud").enabled,
                "cancel clears overrides and non-edit rendering restores settings");
        Files.deleteIfExists(dir.resolve("hud.conf"));
        Files.deleteIfExists(dir.resolve("hud-keybinds.conf"));
        Files.deleteIfExists(dir);
        Files.deleteIfExists(dir2);
    }

    public static void main(String[] args) throws Exception {
        editorConfigLanguageAndNotices();
        runtimeModesLeaveAndFabricSemantics();
        targetEmptyFadeAndCompact();
        inventoryConfirmedAndFaultIsolation();
        allOffEditingAndPalette();
        firstFrameEditSaveAndSettingsSync();
        System.out.println("HudPresenterTest passed: " + checks + " checks");
    }
}
