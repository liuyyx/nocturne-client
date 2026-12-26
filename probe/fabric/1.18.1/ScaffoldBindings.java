package nocturne;

import net.minecraft.*;
import org.lwjgl.glfw.GLFW;

/** Fabric 1.18.1 host bindings for the shared Scaffold presenter. */
final class ScaffoldBindings implements ScaffoldCapabilities.Context,
        ScaffoldCapabilities.SettingsView, ScaffoldCapabilities.PlayerView,
        ScaffoldCapabilities.InventoryView, ScaffoldCapabilities.WorldView,
        ScaffoldCapabilities.Placement, ScaffoldCapabilities.ScreenView,
        ScaffoldCapabilities.WindowView, ScaffoldCapabilities.RuntimeReporter,
        ScaffoldCapabilities.Log {
    private final class_310 game;
    private final Settings settings;

    ScaffoldBindings(class_310 game, Settings settings) {
        this.game = game;
        this.settings = settings;
    }

    @Override
    public ScaffoldCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.PlayerView player() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.InventoryView inventory() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.WorldView world() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.Placement placement() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.ScreenView screen() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.WindowView window() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.RuntimeReporter runtime() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.Log log() {
        return this;
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public int number(String id, int fallback) {
        return settings.number(id, fallback);
    }

    @Override
    public boolean present() {
        return game.field_1724 != null;
    }

    @Override
    public float yaw() {
        class_746 player = game.field_1724;
        return player == null ? 0.0f : player.method_36454();
    }

    @Override
    public double x() {
        class_746 player = game.field_1724;
        return player == null ? 0.0 : player.method_23317();
    }

    @Override
    public double y() {
        class_746 player = game.field_1724;
        return player == null ? 0.0 : player.method_23318();
    }

    @Override
    public double z() {
        class_746 player = game.field_1724;
        return player == null ? 0.0 : player.method_23321();
    }

    @Override
    public ScaffoldCapabilities.Slot slot(int index) {
        class_746 player = game.field_1724;
        if (player == null) {
            return new ScaffoldCapabilities.Slot(true, 0, false, "");
        }
        class_1661 inventory = player.method_31548();
        class_1799 stack = inventory.method_5438(index);
        if (stack == null || stack.method_7960() || stack.method_7947() <= 0) {
            return new ScaffoldCapabilities.Slot(true, 0, false, "");
        }
        int count = stack.method_7947();
        class_1792 item = stack.method_7909();
        if (!(item instanceof class_1747)) {
            return new ScaffoldCapabilities.Slot(false, count, false, "");
        }
        return new ScaffoldCapabilities.Slot(false, count, true, blockName((class_1747) item));
    }

    @Override
    public int selectedSlot() {
        class_746 player = game.field_1724;
        return player == null ? -1 : player.method_31548().field_7545;
    }

    @Override
    public void setSelectedSlot(int slot) {
        class_746 player = game.field_1724;
        if (player != null) {
            player.method_31548().field_7545 = slot;
        }
    }

    private static String blockName(class_1747 item) {
        // 1.18.1 Block 无 1.19 的 registryEntryKey().flatMap；使用物品翻译键规范化。
        // 1.18.1 Block lacks 1.19 registryEntryKey().flatMap; normalize item translation key.
        String name = item.method_7876();
        if (name == null) {
            return "";
        }
        if (name.startsWith("block.minecraft.")) {
            return name.substring("block.minecraft.".length());
        }
        if (name.startsWith("block.")) {
            return name.substring("block.".length());
        }
        if (name.startsWith("item.minecraft.")) {
            return name.substring("item.minecraft.".length());
        }
        if (name.startsWith("item.")) {
            return name.substring("item.".length());
        }
        return name;
    }

    @Override
    public Object worldObject() {
        return game.field_1687;
    }

    @Override
    public boolean singleplayer() {
        return game.method_1542();
    }

    @Override
    public boolean blockAir(int x, int y, int z) {
        class_638 level = game.field_1687;
        if (level == null) {
            return true;
        }
        return level.method_8320(new class_2338(x, y, z)).method_26215();
    }

    @Override
    public boolean available() {
        return game.field_1761 != null;
    }

    @Override
    public boolean place(double hitX, double hitY, double hitZ, int face,
            int supportX, int supportY, int supportZ) {
        class_638 level = game.field_1687;
        class_746 player = game.field_1724;
        class_636 controller = game.field_1761;
        if (player == null || level == null || controller == null) {
            return false;
        }
        class_3965 hit = new class_3965(new class_243(hitX, hitY, hitZ), face(face),
                new class_2338(supportX, supportY, supportZ), false);
        class_1269 result = controller.method_2896(player, level, class_1268.field_5808, hit);
        return result != null && result.method_23665();
    }

    private static class_2350 face(int face) {
        if (face == ScaffoldCapabilities.Placement.FACE_SOUTH) {
            return class_2350.field_11035;
        }
        if (face == ScaffoldCapabilities.Placement.FACE_WEST) {
            return class_2350.field_11039;
        }
        if (face == ScaffoldCapabilities.Placement.FACE_NORTH) {
            return class_2350.field_11043;
        }
        return class_2350.field_11034;
    }

    @Override
    public boolean screenOpen() {
        return game.field_1755 != null;
    }

    @Override
    public boolean focused() {
        long window = game.method_22683().method_4490();
        return GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }
}
