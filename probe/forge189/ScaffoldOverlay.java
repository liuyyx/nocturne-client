package nocturne;

import nocturne.movement.Scaffold;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;

// Forge 1.8.9 P11.3 Scaffold 宿主适配；纯逻辑在 nocturne.movement.Scaffold。
// Forge 1.8.9 P11.3 Scaffold host adapter; pure logic lives in nocturne.movement.Scaffold.
final class ScaffoldOverlay {
    private final Object game;
    private final Field worldField;
    private final Field playerField;
    private final Field screenField;
    private final Settings settings;
    private final Method local;
    private final Field controllerField;
    private final Field inventoryField;
    private final Field mainInventoryField;
    private final Field currentItemField;
    private final Field stackSizeField;
    private final Field yaw;
    private final Field posX;
    private final Field posY;
    private final Field posZ;
    private final Method getItem;
    private final Method isAirBlock;
    private final Method place;
    private final Method unlocalizedName;
    private final Constructor<?> blockPosCtor;
    private final Constructor<?> vec3Ctor;
    private final Field itemBlockBlock;
    private final Class<?> itemBlock;
    private final Class<?> blockClass;
    private final Object faceNorth;
    private final Object faceSouth;
    private final Object faceWest;
    private final Object faceEast;
    private final Scaffold model;
    private final boolean debug;
    private boolean enabled = true;
    private boolean keyHeld;
    private String state = "";
    private Object lastWorld;
    private int previousSlot = -1;

    ScaffoldOverlay(Object game, Field worldField, Field playerField, Field screenField,
                    Settings settings, Method local)
            throws ReflectiveOperationException {
        this.game = game;
        this.worldField = worldField;
        this.playerField = playerField;
        this.screenField = screenField;
        this.settings = settings;
        this.local = local;
        Class<?> mc = game.getClass();
        controllerField = mc.getField("field_71442_b");
        Class<?> playerClass = Class.forName("net.minecraft.entity.player.EntityPlayer");
        inventoryField = playerClass.getField("field_71071_by");
        Class<?> inventoryClass = inventoryField.getType();
        mainInventoryField = inventoryClass.getField("field_70462_a");
        currentItemField = inventoryClass.getField("field_70461_c");
        Class<?> entityClass = Class.forName("net.minecraft.entity.Entity");
        yaw = entityClass.getField("field_70177_z");
        posX = entityClass.getField("field_70165_t");
        posY = entityClass.getField("field_70163_u");
        posZ = entityClass.getField("field_70161_v");
        Class<?> stackClass = Class.forName("net.minecraft.item.ItemStack");
        stackSizeField = stackClass.getField("field_77994_a");
        getItem = stackClass.getMethod("func_77973_b");
        itemBlock = Class.forName("net.minecraft.item.ItemBlock");
        blockClass = Class.forName("net.minecraft.block.Block");
        itemBlockBlock = itemBlock.getField("field_150939_a");
        unlocalizedName = blockClass.getMethod("func_149739_a");
        Class<?> blockPos = Class.forName("net.minecraft.util.BlockPos");
        blockPosCtor = blockPos.getConstructor(int.class, int.class, int.class);
        Class<?> vec3 = Class.forName("net.minecraft.util.Vec3");
        vec3Ctor = vec3.getConstructor(double.class, double.class, double.class);
        Class<?> facing = Class.forName("net.minecraft.util.EnumFacing");
        faceNorth = facing.getField("NORTH").get(null);
        faceSouth = facing.getField("SOUTH").get(null);
        faceWest = facing.getField("WEST").get(null);
        faceEast = facing.getField("EAST").get(null);
        isAirBlock = worldField.getType().getMethod("func_175623_d", blockPos);
        Class<?> controller = Class.forName("net.minecraft.client.multiplayer.PlayerControllerMP");
        Class<?> playerSp = Class.forName("net.minecraft.client.entity.EntityPlayerSP");
        Class<?> worldClient = Class.forName("net.minecraft.client.multiplayer.WorldClient");
        place = controller.getMethod("func_178890_a", playerSp, worldClient, stackClass,
                blockPos, facing, vec3);
        // settings 存在时禁用 legacy env 配置，由 syncConfig 应用 GUI 值。
        // With settings, skip legacy env config; syncConfig applies GUI values.
        model = new Scaffold(settings == null ? configure() : new Scaffold.Config());
        debug = "1".equals(System.getenv("NOCTURNE_SCAFFOLD_DEBUG"));
        enabled = settings == null ? true : settings.flag("scaffold", false);
        syncConfig();
    }

    private void syncConfig() {
        if (settings == null) {
            return;
        }
        model.config().placeDelayTicks = settings.number("scaffoldDelay", model.config().placeDelayTicks);
    }

    private static Scaffold.Config configure() {
        Scaffold.Config config = new Scaffold.Config();
        String delay = System.getenv("NOCTURNE_SCAFFOLD_DELAY");
        if (delay != null) {
            try {
                config.placeDelayTicks = Integer.parseInt(delay);
            } catch (NumberFormatException ignored) {
                System.err.println("[Nocturne] scaffold invalid delay: " + delay);
            }
        }
        return config;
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
            if (settings != null) {
                settings.runtime("scaffold", runtimeToken(state));
            }
        }
    }

    private void restoreSlot(Object player) throws IllegalAccessException {
        if (previousSlot < 0 || player == null) {
            previousSlot = -1;
            return;
        }
        Object inventory = inventoryField.get(player);
        currentItemField.setInt(inventory, previousSlot);
        previousSlot = -1;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) throws ReflectiveOperationException {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Object level = worldField.get(game);
        Object player = playerField.get(game);
        if (level != null && player != null && !(Boolean) local.invoke(game)) {
            model.cancel();
            restoreSlot(player);
            transition("unsupported");
            lastWorld = null;
            return;
        }
        boolean playing = screenField.get(game) == null && level != null && player != null;
        if (settings != null) {
            boolean next = settings.flag("scaffold", false);
            if (next != enabled) {
                enabled = next;
                model.reset();
                restoreSlot(player);
                System.out.println("[Nocturne] scaffold enabled=" + enabled);
            }
            syncConfig();
        } else {
            boolean down = playing && Keyboard.isKeyDown(Keyboard.KEY_J);
            if (down && !keyHeld) {
                enabled = !enabled;
                model.reset();
                restoreSlot(player);
                System.out.println("[Nocturne] scaffold enabled=" + enabled);
            }
            keyHeld = down;
        }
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
        if (screenField.get(game) != null) {
            model.cancel();
            restoreSlot(player);
            transition("paused:screen");
            return;
        }
        if (!Display.isActive()) {
            model.cancel();
            restoreSlot(player);
            transition("paused:inactive");
            return;
        }
        float yawValue = yaw.getFloat(player);
        int quarter = (int) Math.round(yawValue / 90.0) & 3;
        int dx = 0;
        int dz = 0;
        Object face;
        if (quarter == 0) {
            dz = 1;
            face = faceSouth;
        } else if (quarter == 1) {
            dx = -1;
            face = faceWest;
        } else if (quarter == 2) {
            dz = -1;
            face = faceNorth;
        } else {
            dx = 1;
            face = faceEast;
        }
        int px = (int) Math.floor(posX.getDouble(player));
        int py = (int) Math.floor(posY.getDouble(player)) - 1;
        int pz = (int) Math.floor(posZ.getDouble(player));
        int tx = px + dx;
        int tz = pz + dz;
        Object targetPos = blockPosCtor.newInstance(tx, py, tz);
        Object supportPos = blockPosCtor.newInstance(px, py, pz);
        boolean targetAir = (Boolean) isAirBlock.invoke(level, targetPos);
        boolean supportSolid = !(Boolean) isAirBlock.invoke(level, supportPos);
        int slot = -1;
        Object stack = null;
        Object inventory = inventoryField.get(player);
        Object[] slots = (Object[]) mainInventoryField.get(inventory);
        for (int i = 0; i < 9 && i < slots.length; i++) {
            Object candidateStack = slots[i];
            if (candidateStack == null || stackSizeField.getInt(candidateStack) <= 0) {
                continue;
            }
            Object item = getItem.invoke(candidateStack);
            if (!itemBlock.isInstance(item)) {
                continue;
            }
            Object block = itemBlockBlock.get(item);
            String name = (String) unlocalizedName.invoke(block);
            if (!model.blacklisted(name)) {
                slot = i;
                stack = candidateStack;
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
        int current = currentItemField.getInt(inventory);
        if (previousSlot < 0) {
            previousSlot = current;
        }
        if (current != slot) {
            currentItemField.setInt(inventory, slot);
        }
        int before = stackSizeField.getInt(stack);
        double hitX = px + 0.5 + (face == faceEast ? 0.5 : face == faceWest ? -0.5 : 0.0);
        double hitY = py + 0.5;
        double hitZ = pz + 0.5 + (face == faceSouth ? 0.5 : face == faceNorth ? -0.5 : 0.0);
        Object hit = vec3Ctor.newInstance(hitX, hitY, hitZ);
        Object controller = controllerField.get(game);
        Object placed = place.invoke(controller, player, level, stack, targetPos, face, hit);
        int after = stackSizeField.getInt(stack);
        System.out.println("[Nocturne] scaffold place x=" + tx + " y=" + py + " z=" + tz
                + " slot=" + slot + " before=" + before + " after=" + after
                + " ok=" + placed + " placed=" + model.placedCount());
        if (debug) {
            System.out.println("[Nocturne] scaffold target support=" + px + "," + py + "," + pz
                    + " targetAir=" + targetAir + " supportSolid=" + supportSolid
                    + " slot=" + slot + " state=" + state);
        }
    }
}
