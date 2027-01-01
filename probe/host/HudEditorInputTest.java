package nocturne;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nocturne.hud.HudLayout;

/** Pure Java 8 checks for the shared HUD editor input state machine. */
public final class HudEditorInputTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class FakeHost implements HudCapabilities.Context,
            HudCapabilities.SettingsView, HudCapabilities.WorldView, HudCapabilities.ScreenView,
            HudCapabilities.PlayerView, HudCapabilities.InventoryView, HudCapabilities.KeyState,
            HudCapabilities.FontView, HudCapabilities.Render, HudCapabilities.RuntimeReporter {
        final Path stateDir;
        final Map<String, Boolean> flags = new HashMap<String, Boolean>();
        final Set<Integer> keysDown = new HashSet<Integer>();
        final Set<Integer> buttonsDown = new HashSet<Integer>();
        final List<HudCapabilities.Slot> slots = new ArrayList<HudCapabilities.Slot>();
        final List<HudCapabilities.PotionEffect> potions =
                new ArrayList<HudCapabilities.PotionEffect>();
        boolean focused = true;
        boolean ready = true;
        boolean open;
        boolean inWorld = true;
        boolean chinese;

        FakeHost(Path stateDir) {
            this.stateDir = stateDir;
            for (int i = 0; i < 36; i++) {
                slots.add(new HudCapabilities.Slot("", 0));
            }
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
            return true;
        }

        @Override
        public boolean flag(String id, boolean fallback) {
            Boolean value = flags.get(id);
            return value == null ? fallback : value.booleanValue();
        }

        @Override
        public String overlayKey() {
            return "RSHIFT";
        }

        @Override
        public int nameScale() {
            return 100;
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
            return 1L;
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
            return null;
        }

        @Override
        public int armor() {
            return 0;
        }

        @Override
        public int food() {
            return 20;
        }

        @Override
        public List<HudCapabilities.Slot> slots() {
            return slots;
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
        }

        @Override
        public void outline(int x, int y, int w, int h, int color) {
        }

        @Override
        public void text(String text, int x, int y, int color) {
        }

        @Override
        public void centered(String text, int x, int y, int color) {
        }

        @Override
        public void runtime(String id, String token) {
        }
    }

    private static Path tempDir() throws Exception {
        return Files.createTempDirectory("hud-editor-input-test-");
    }

    private static void key(FakeHost host, HudEditorInput input, int code, boolean down) {
        if (down) {
            host.keysDown.add(code);
        } else {
            host.keysDown.remove(code);
        }
        input.tick(host.ready && !host.open && host.inWorld, 0, 0);
    }

    private static void tap(FakeHost host, HudEditorInput input, int code) {
        key(host, input, code, true);
        key(host, input, code, false);
    }

    private static void mappingAndMath() throws Exception {
        check(HudEditorInput.keyCodeFor("F7", -1) == HudEditorInput.KEY_F7, "F7 mapping");
        check(HudEditorInput.keyCodeFor("F8", -1) == 297, "F8 mapping");
        check(HudEditorInput.keyCodeFor("f8", -1) == 297, "lowercase F8 mapping");
        check(HudEditorInput.keyCodeFor("Right Shift", -1) == 344, "multi-word shift mapping");
        check(HudEditorInput.keyCodeFor("INVALID", -1) == -1, "invalid token rejected");
        check(HudEditorInput.keyCodeFor("none", -1) == -1, "none token rejected");
        check(HudEditorInput.keyCodeFor(null, 296) == 296, "null token fallback");
        check(HudEditorInput.logicalCursor(0, 100, 50) == 0, "cursor origin");
        check(HudEditorInput.logicalCursor(50, 100, 50) == 25, "cursor half");
        check(HudEditorInput.logicalCursor(99.9, 100, 50) == 49, "cursor edge clamp");
        check(HudEditorInput.logicalCursor(-10, 100, 50) == 0, "cursor negative clamp");
        check(HudEditorInput.logicalCursor(150, 100, 50) == 49, "cursor overflow clamp");
        check(HudEditorInput.logicalCursor(10, 0, 50) == 0, "zero window size");
        check(HudEditorInput.logicalCursor(Double.NaN, 100, 50) == 0, "NaN cursor");
        // Real 1.21.1 window geometry: 1248x744 window, 416x248 scaled HUD.
        int[] converted = HudEditorInput.windowCursor(234, 410, 1248, 744, 416, 248);
        check(converted[0] == 78 && converted[1] == 136,
                "window cursor maps to HUD (78,136)");
        int[] convertedEnd = HudEditorInput.windowCursor(504, 430, 1248, 744, 416, 248);
        check(convertedEnd[0] == 168 && convertedEnd[1] == 143,
                "window cursor end maps to HUD (168,143)");
        Path dir = tempDir();
        FakeHost host = new FakeHost(dir);
        HudEditorInput input = new HudEditorInput(new HudPresenter(host), host);
        check(input.editorKeyCode() == HudEditorInput.KEY_F7, "default editor key F7");
        Files.deleteIfExists(dir);
    }

    private static void toggleKeysAndPersistence() throws Exception {
        Path dir = tempDir();
        hostKeybinds(dir, "bind editor HUD editor F8\n");
        FakeHost host = new FakeHost(dir);
        HudPresenter presenter = new HudPresenter(host);
        HudEditorInput input = new HudEditorInput(presenter, host);
        check(input.editorKeyCode() == 297, "configured F8 editor key");
        check("F8".equals(input.editorKeyLabel()), "configured F8 label");
        key(host, input, HudEditorInput.KEY_F7, true);
        check(!presenter.editing(), "F7 ignored when editor bound to F8");
        key(host, input, HudEditorInput.KEY_F7, false);
        key(host, input, HudEditorInput.KEY_F8, true);
        check(presenter.editing(), "F8 opens editor");
        key(host, input, HudEditorInput.KEY_F8, false);
        check(presenter.selected().equals("target_hud"), "default selection");

        int originalX = presenter.item("target_hud").x;
        tap(host, input, HudEditorInput.KEY_RIGHT);
        check(presenter.item("target_hud").x == originalX + HudEditorInput.NUDGE,
                "right arrow nudges selected");
        tap(host, input, HudEditorInput.KEY_LEFT);
        check(presenter.item("target_hud").x == originalX, "left arrow nudges back");
        tap(host, input, HudEditorInput.KEY_DOWN);
        tap(host, input, HudEditorInput.KEY_UP);
        check(presenter.item("target_hud").y == 8, "vertical arrows nudge");
        tap(host, input, HudEditorInput.KEY_G);
        check(!presenter.selectedEnabled(), "G toggles selected off");
        tap(host, input, HudEditorInput.KEY_G);
        check(presenter.selectedEnabled(), "G toggles selected on");
        presenter.setSelected("array_list");
        int zBefore = presenter.item("array_list").z;
        tap(host, input, HudEditorInput.KEY_LEFT_BRACKET);
        check(presenter.item("array_list").z < zBefore, "left bracket lowers");
        tap(host, input, HudEditorInput.KEY_RIGHT_BRACKET);
        check(presenter.item("array_list").z > zBefore, "right bracket raises");
        presenter.setSelected("target_hud");
        tap(host, input, HudEditorInput.KEY_R);
        check(presenter.item("target_hud").x == 8 && presenter.item("target_hud").y == 8,
                "R resets layout");

        host.keysDown.add(HudEditorInput.KEY_LEFT_CONTROL);
        tap(host, input, HudEditorInput.KEY_S);
        host.keysDown.remove(HudEditorInput.KEY_LEFT_CONTROL);
        check(Files.exists(dir.resolve("hud.conf")), "Ctrl+S writes hud.conf");
        check(Files.exists(dir.resolve("hud-keybinds.conf")), "Ctrl+S writes hud-keybinds.conf");

        tap(host, input, HudEditorInput.KEY_ESCAPE);
        check(!presenter.editing(), "Esc cancels editor");

        key(host, input, HudEditorInput.KEY_F8, true);
        check(presenter.editing(), "F8 reopens editor");
        key(host, input, HudEditorInput.KEY_F8, false);
        tap(host, input, HudEditorInput.KEY_RIGHT);
        key(host, input, HudEditorInput.KEY_F8, true);
        check(!presenter.editing(), "F8 closes editor");
        key(host, input, HudEditorInput.KEY_F8, false);
        String saved = new String(Files.readAllBytes(dir.resolve("hud.conf")),
                StandardCharsets.UTF_8);
        check(saved.contains("item target_hud 12 8 "), "F8 close saves layout");
        Files.deleteIfExists(dir.resolve("hud.conf"));
        Files.deleteIfExists(dir.resolve("hud-keybinds.conf"));
        Files.deleteIfExists(dir);
    }

    private static void invalidBindingAndFocus() throws Exception {
        Path dir = tempDir();
        hostKeybinds(dir, "bind editor HUD editor NOTAKEY\n");
        FakeHost host = new FakeHost(dir);
        HudPresenter presenter = new HudPresenter(host);
        HudEditorInput input = new HudEditorInput(presenter, host);
        check(input.editorKeyCode() == HudEditorInput.KEY_F7, "invalid binding falls back to F7");
        check("F7".equals(input.editorKeyLabel()), "invalid binding label F7");
        host.focused = false;
        key(host, input, HudEditorInput.KEY_F7, true);
        check(!presenter.editing(), "unfocused F7 ignored");
        key(host, input, HudEditorInput.KEY_F7, false);
        host.focused = true;
        host.open = true;
        key(host, input, HudEditorInput.KEY_F7, true);
        check(!presenter.editing(), "screen-open F7 ignored");
        key(host, input, HudEditorInput.KEY_F7, false);
        host.open = false;
        key(host, input, HudEditorInput.KEY_F7, true);
        check(presenter.editing(), "F7 opens editor");
        key(host, input, HudEditorInput.KEY_F7, false);
        Files.deleteIfExists(dir.resolve("hud-keybinds.conf"));
        Files.deleteIfExists(dir.resolve("hud.conf"));
        Files.deleteIfExists(dir);
    }

    private static void windowCursorDragsInventoryAndResize() throws Exception {
        Path dir = tempDir();
        FakeHost host = new FakeHost(dir);
        HudPresenter presenter = new HudPresenter(host);
        HudEditorInput input = new HudEditorInput(presenter, host);
        key(host, input, HudEditorInput.KEY_F7, true);
        key(host, input, HudEditorInput.KEY_F7, false);
        int[] start = HudEditorInput.windowCursor(234, 410, 1248, 744, 416, 248);
        int[] end = HudEditorInput.windowCursor(504, 430, 1248, 744, 416, 248);
        input.mouse(true, start[0], start[1]);
        check("inventory_hud".equals(presenter.selected()),
                "converted real cursor hits inventory_hud");
        input.mouse(true, end[0], end[1]);
        input.mouse(false, end[0], end[1]);
        HudLayout.Item inventory = presenter.item("inventory_hud");
        check(inventory.x == 100 && inventory.y == 112,
                "converted real drag moves inventory_hud");
        input.mouse(true, inventory.x + inventory.w - 2, inventory.y + inventory.h - 2);
        input.mouse(true, inventory.x + inventory.w + 18, inventory.y + inventory.h + 18);
        input.mouse(false, inventory.x + inventory.w + 18, inventory.y + inventory.h + 18);
        check(inventory.w == 160 && inventory.h == 84,
                "converted real corner drag resizes inventory_hud");
        check(input.cancel(), "cancel reports active edit");
        check(!presenter.editing(), "cancel closes editor once");
        Files.deleteIfExists(dir);
    }

    private static void mouseDragResizeAndBoundaries() throws Exception {
        Path dir = tempDir();
        FakeHost host = new FakeHost(dir);
        HudPresenter presenter = new HudPresenter(host);
        HudEditorInput input = new HudEditorInput(presenter, host);
        key(host, input, HudEditorInput.KEY_F7, true);
        key(host, input, HudEditorInput.KEY_F7, false);

        host.buttonsDown.add(0);
        input.tick(true, 20, 20);
        check(presenter.selected().equals("target_hud"), "mouse selects hit item");
        input.tick(true, 32, 28);
        host.buttonsDown.remove(0);
        input.tick(true, 32, 28);
        check(presenter.item("target_hud").x == 20 && presenter.item("target_hud").y == 16,
                "mouse drag moves snapped item");

        host.buttonsDown.add(0);
        input.tick(true, 131, 40);
        input.tick(true, 143, 48);
        host.buttonsDown.remove(0);
        input.tick(true, 143, 48);
        check(presenter.item("target_hud").w == 128 && presenter.item("target_hud").h == 40,
                "corner drag resizes item");

        host.buttonsDown.add(0);
        input.tick(true, 25, 20);
        input.tick(true, -200, -200);
        host.buttonsDown.remove(0);
        input.tick(true, 0, 0);
        check(presenter.item("target_hud").x == 0 && presenter.item("target_hud").y == 0,
                "drag is clamped at viewport origin");

        host.buttonsDown.add(0);
        input.tick(true, 126, 38);
        input.tick(true, 400, 200);
        host.buttonsDown.remove(0);
        input.tick(true, 0, 0);
        HudLayout.Item item = presenter.item("target_hud");
        check(item.w > 128 && item.h > 40, "corner drag grows item");
        check(item.x + item.w <= 640 && item.y + item.h <= 360,
                "resize/move stays inside viewport");
        check(item.w >= 56 && item.h >= 24, "resize respects minimum size");
        Files.deleteIfExists(dir);
    }

    private static void hostKeybinds(Path dir, String extra) throws Exception {
        Files.write(dir.resolve("hud-keybinds.conf"),
                ("nocturne-keybinds 1\n" + extra).getBytes(StandardCharsets.UTF_8));
    }

    public static void main(String[] args) throws Exception {
        mappingAndMath();
        toggleKeysAndPersistence();
        invalidBindingAndFocus();
        windowCursorDragsInventoryAndResize();
        mouseDragResizeAndBoundaries();
        System.out.println("HudEditorInputTest passed: " + checks + " checks");
    }
}
