package nocturne;

import net.minecraft.*;
import org.lwjgl.glfw.GLFW;

/** Fabric 1.14.4 host bindings for the shared Scaffold presenter. */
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
        return player == null ? 0.0f : player.field_6031;
    }

    @Override
    public double x() {
        class_746 player = game.field_1724;
        if (player == null) {
            return 0.0;
        }
        // 1.14.4 无 method_23317/23318/23321，使用 method_19538() 当前位置。
        // 1.14.4 has no method_23317/23318/23321; use method_19538() current position.
        return player.method_19538().field_1352;
    }

    @Override
    public double y() {
        class_746 player = game.field_1724;
        return player == null ? 0.0 : player.method_19538().field_1351;
    }

    @Override
    public double z() {
        class_746 player = game.field_1724;
        return player == null ? 0.0 : player.method_19538().field_1350;
    }

    @Override
    public ScaffoldCapabilities.Slot slot(int index) {
        class_746 player = game.field_1724;
        if (player == null) {
            return new ScaffoldCapabilities.Slot(true, 0, false, "");
        }
        class_1661 inventory = player.field_7514;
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
        return player == null ? -1 : player.field_7514.field_7545;
    }

    @Override
    public void setSelectedSlot(int slot) {
        class_746 player = game.field_1724;
        if (player != null) {
            player.field_7514.field_7545 = slot;
        }
    }

    private static String blockName(class_1747 item) {
        class_2248 block = item.method_7711();
        class_2960 id = class_2378.field_11146.method_10221(block);
        if (id != null) {
            return id.method_12832();
        }
        String name = item.method_7876();
        if (name.startsWith("block.minecraft.")) {
            return name.substring("block.minecraft.".length());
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
        return level.method_8320(new class_2338(x, y, z)).method_11588();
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
        // 1.14.4 ActionResult 枚举：SUCCESS=field_5812（无 method_23665，javap 核对）。
        // 1.14.4 ActionResult enum: SUCCESS=field_5812 (no method_23665, javap verified).
        return result == class_1269.field_5812;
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
        // 1.14.4 窗口字段为 field_1704（无 method_22683，javap 核对）。
        // 1.14.4 window is field_1704 (no method_22683, javap verified).
        long window = game.field_1704.method_4490();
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
