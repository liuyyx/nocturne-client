package nocturne;

import java.util.Optional;
import net.minecraft.*;
import nocturne.movement.Scaffold;
import org.lwjgl.glfw.GLFW;

// Fabric 1.21.6 Scaffold 宿主适配；纯逻辑在 nocturne.movement.Scaffold。
// Fabric 1.21.6 Scaffold host adapter; pure logic lives in nocturne.movement.Scaffold.
final class ScaffoldOverlay {
    private final Settings settings;
    private final Scaffold model;
    private boolean enabled;
    private String state = "";
    private class_638 lastWorld;
    private int previousSlot = -1;

    ScaffoldOverlay(Settings settings) {
        this.settings = settings;
        this.model = new Scaffold(new Scaffold.Config());
        this.enabled = settings.flag("scaffold", false);
        syncConfig();
    }

    private void syncConfig() {
        model.config().placeDelayTicks =
                settings.number("scaffoldDelay", model.config().placeDelayTicks);
    }

    private static String runtimeToken(String state) {
        if ("active".equals(state)) {
            return "active";
        }
        if ("idle".equals(state)) {
            return "idle";
        }
        if ("no_material".equals(state)) {
            return "no-material";
        }
        if ("paused:screen".equals(state)) {
            return "paused-screen";
        }
        if ("paused:inactive".equals(state)) {
            return "paused-inactive";
        }
        return null;
    }

    private void transition(String next) {
        if (!next.equals(state)) {
            state = next;
            System.out.println("[Nocturne] scaffold state=" + state);
            settings.runtime("scaffold", runtimeToken(state));
        }
    }

    private void restoreSlot(class_1657 player) {
        if (previousSlot < 0 || player == null) {
            previousSlot = -1;
            return;
        }
        // 1.21.6 起 field_7545 为 private，使用 method_61496(int) 设置选中槽。
        // Since 1.21.6 field_7545 is private; use method_61496(int) to set the selected slot.
        player.method_31548().method_61496(previousSlot);
        previousSlot = -1;
    }

    private static String blockName(class_1747 item) {
        class_2248 block = item.method_7711();
        Optional<class_5321<class_2248>> key = block.method_40142().method_40230();
        if (key.isPresent()) {
            return key.get().method_29177().method_12832();
        }
        String name = item.method_7876();
        if (name.startsWith("block.minecraft.")) {
            return name.substring("block.minecraft.".length());
        }
        return name;
    }

    void tick(class_310 game) {
        class_638 level = game.field_1687;
        class_746 player = game.field_1724;
        if (level != null && player != null && !game.method_1542()) {
            model.cancel();
            restoreSlot(player);
            transition("unsupported");
            lastWorld = null;
            return;
        }
        boolean next = settings.flag("scaffold", false);
        if (next != enabled) {
            enabled = next;
            model.reset();
            restoreSlot(player);
            System.out.println("[Nocturne] scaffold enabled=" + enabled);
        }
        syncConfig();
        if (level != lastWorld) {
            lastWorld = level;
            model.reset();
            restoreSlot(player);
            System.out.println("[Nocturne] scaffold world changed");
        }
        if (!enabled) {
            transition("disabled");
            return;
        }
        if (level == null || player == null) {
            model.cancel();
            transition("idle");
            return;
        }
        if (game.field_1755 != null) {
            model.cancel();
            restoreSlot(player);
            transition("paused:screen");
            return;
        }
        if (GLFW.glfwGetWindowAttrib(game.method_22683().method_4490(), GLFW.GLFW_FOCUSED)
                != GLFW.GLFW_TRUE) {
            model.cancel();
            restoreSlot(player);
            transition("paused:inactive");
            return;
        }
        float yaw = player.method_36454();
        int quarter = (int) Math.round(yaw / 90.0) & 3;
        int dx = 0;
        int dz = 0;
        class_2350 face;
        if (quarter == 0) {
            dz = 1;
            face = class_2350.field_11035;
        } else if (quarter == 1) {
            dx = -1;
            face = class_2350.field_11039;
        } else if (quarter == 2) {
            dz = -1;
            face = class_2350.field_11043;
        } else {
            dx = 1;
            face = class_2350.field_11034;
        }
        // javap：method_23317=x，method_23318=y，method_23321=z；method_23319 是 getRandomY。
        // javap: method_23317=x, method_23318=y, method_23321=z; method_23319 is getRandomY.
        int px = (int) Math.floor(player.method_23317());
        int py = (int) Math.floor(player.method_23318()) - 1;
        int pz = (int) Math.floor(player.method_23321());
        int tx = px + dx;
        int tz = pz + dz;
        class_2338 targetPos = new class_2338(tx, py, tz);
        class_2338 supportPos = new class_2338(px, py, pz);
        boolean targetAir = level.method_8320(targetPos).method_26215();
        boolean supportSolid = !level.method_8320(supportPos).method_26215();
        int slot = -1;
        class_1799 stack = null;
        class_1661 inventory = player.method_31548();
        for (int i = 0; i < 9; i++) {
            class_1799 candidate = inventory.method_5438(i);
            if (candidate.method_7960() || candidate.method_7947() <= 0) {
                continue;
            }
            class_1792 item = candidate.method_7909();
            if (!(item instanceof class_1747)) {
                continue;
            }
            class_1747 blockItem = (class_1747) item;
            if (!model.blacklisted(blockName(blockItem))) {
                slot = i;
                stack = candidate;
                break;
            }
        }
        if (slot < 0) {
            restoreSlot(player);
            model.step(System.currentTimeMillis(), true, false, targetAir, supportSolid, null);
            transition("no_material");
            return;
        }
        transition("active");
        long now = System.currentTimeMillis();
        Scaffold.Candidate candidate = targetAir && supportSolid
                ? new Scaffold.Candidate(tx, py, tz, px, py, pz, quarter) : null;
        Scaffold.Action action = model.step(now, true, true, targetAir, supportSolid, candidate);
        if (action == Scaffold.Action.NO_MATERIAL) {
            restoreSlot(player);
            transition("no_material");
            return;
        }
        if (action != Scaffold.Action.PLACE) {
            return;
        }
        // 1.21.6 起 field_7545 为 private，使用 method_67532() 读取选中槽。
        // Since 1.21.6 field_7545 is private; use method_67532() to read the selected slot.
        int current = inventory.method_67532();
        if (previousSlot < 0) {
            previousSlot = current;
        }
        if (current != slot) {
            inventory.method_61496(slot);
        }
        int before = stack.method_7947();
        double hitX = px + 0.5
                + (face == class_2350.field_11034 ? 0.5
                : face == class_2350.field_11039 ? -0.5 : 0.0);
        double hitY = py + 0.5;
        double hitZ = pz + 0.5
                + (face == class_2350.field_11035 ? 0.5
                : face == class_2350.field_11043 ? -0.5 : 0.0);
        class_3965 hit = new class_3965(new class_243(hitX, hitY, hitZ), face,
                supportPos, false);
        boolean ok = false;
        if (game.field_1761 != null) {
            class_1269 result = game.field_1761.method_2896(player,
                    class_1268.field_5808, hit);
            ok = result != null && result.method_23665();
        }
        class_1799 afterStack = inventory.method_5438(slot);
        int after = afterStack.method_7960() ? 0 : afterStack.method_7947();
        System.out.println("[Nocturne] scaffold place x=" + tx + " y=" + py + " z=" + tz
                + " slot=" + slot + " before=" + before + " after=" + after
                + " ok=" + ok + " placed=" + model.placedCount());
    }
}
