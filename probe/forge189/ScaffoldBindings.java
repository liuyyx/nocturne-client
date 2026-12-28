package nocturne;

import org.lwjgl.opengl.Display;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Forge 1.8.9 reflection adapter for the shared ScaffoldPresenter.
 * The shared presenter only sees ScaffoldCapabilities interfaces and pure data.
 */
final class ScaffoldBindings implements ScaffoldCapabilities.Context,
        ScaffoldCapabilities.SettingsView, ScaffoldCapabilities.PlayerView,
        ScaffoldCapabilities.InventoryView, ScaffoldCapabilities.WorldView,
        ScaffoldCapabilities.Placement, ScaffoldCapabilities.ScreenView,
        ScaffoldCapabilities.WindowView, ScaffoldCapabilities.RuntimeReporter,
        ScaffoldCapabilities.Log {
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
    private final Object blockRegistry;
    private final Method registryNameMethod;
    private final Constructor<?> blockPosCtor;
    private final Constructor<?> vec3Ctor;
    private final Field itemBlockBlock;
    private final Class<?> itemBlock;
    private final Object faceNorth;
    private final Object faceSouth;
    private final Object faceWest;
    private final Object faceEast;
    private final boolean debug;
    private boolean previousAir;
    private boolean lastAir;
    private int airQueries;
    private int lastSupportX;
    private int lastSupportY;
    private int lastSupportZ;

    ScaffoldBindings(Object game, Field worldField, Field playerField, Field screenField,
            Settings settings, Method local) throws ReflectiveOperationException {
        this.game = game;
        this.worldField = worldField;
        this.playerField = playerField;
        this.screenField = screenField;
        this.settings = settings;
        this.local = local;
        Class<?> mc = game.getClass();
        this.controllerField = mc.getField("field_71442_b");
        Class<?> playerClass = Class.forName("net.minecraft.entity.player.EntityPlayer");
        this.inventoryField = playerClass.getField("field_71071_by");
        Class<?> inventoryClass = inventoryField.getType();
        this.mainInventoryField = inventoryClass.getField("field_70462_a");
        this.currentItemField = inventoryClass.getField("field_70461_c");
        Class<?> entityClass = Class.forName("net.minecraft.entity.Entity");
        this.yaw = entityClass.getField("field_70177_z");
        this.posX = entityClass.getField("field_70165_t");
        this.posY = entityClass.getField("field_70163_u");
        this.posZ = entityClass.getField("field_70161_v");
        Class<?> stackClass = Class.forName("net.minecraft.item.ItemStack");
        this.stackSizeField = stackClass.getField("field_77994_a");
        this.getItem = stackClass.getMethod("func_77973_b");
        this.itemBlock = Class.forName("net.minecraft.item.ItemBlock");
        Class<?> blockClass = Class.forName("net.minecraft.block.Block");
        this.itemBlockBlock = itemBlock.getField("field_150939_a");
        this.unlocalizedName = blockClass.getMethod("func_149739_a");
        Object registry = null;
        Method registryName = null;
        Field registryField = publicField(blockClass, "field_149771_c", "blockRegistry", "REGISTRY");
        if (registryField != null) {
            try {
                registryField.setAccessible(true);
                registry = registryField.get(null);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                registry = null;
            }
        }
        if (registry != null) {
            registryName = findRegistryNameMethod(registry.getClass());
        }
        this.blockRegistry = registry;
        this.registryNameMethod = registryName;
        Class<?> blockPos = Class.forName("net.minecraft.util.BlockPos");
        this.blockPosCtor = blockPos.getConstructor(int.class, int.class, int.class);
        Class<?> vec3 = Class.forName("net.minecraft.util.Vec3");
        this.vec3Ctor = vec3.getConstructor(double.class, double.class, double.class);
        Class<?> facing = Class.forName("net.minecraft.util.EnumFacing");
        this.faceNorth = facing.getField("NORTH").get(null);
        this.faceSouth = facing.getField("SOUTH").get(null);
        this.faceWest = facing.getField("WEST").get(null);
        this.faceEast = facing.getField("EAST").get(null);
        this.isAirBlock = worldField.getType().getMethod("func_175623_d", blockPos);
        Class<?> controller =
                Class.forName("net.minecraft.client.multiplayer.PlayerControllerMP");
        Class<?> playerSp =
                Class.forName("net.minecraft.client.entity.EntityPlayerSP");
        Class<?> worldClient =
                Class.forName("net.minecraft.client.multiplayer.WorldClient");
        this.place = controller.getMethod("func_178890_a", playerSp, worldClient, stackClass,
                blockPos, facing, vec3);
        this.debug = debugEnabled();
    }

    private static boolean debugEnabled() {
        String value = System.getenv("NOCTURNE_SCAFFOLD_DEBUG");
        return value != null && !value.isEmpty();
    }

    private static Field publicField(Class<?> type, String... names) {
        for (String name : names) {
            try {
                return type.getField(name);
            } catch (NoSuchFieldException ignored) {
                // try declared field / next alias
            }
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException | RuntimeException ignored) {
                // try next alias
            }
        }
        return null;
    }

    private static Method findRegistryNameMethod(Class<?> type) {
        for (Method method : type.getMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (parameters.length != 1 || parameters[0] != Object.class) {
                continue;
            }
            if ("func_177774_c".equals(method.getName())
                    || "getNameForObject".equals(method.getName())
                    || "getKeyForObject".equals(method.getName())) {
                return method;
            }
        }
        return null;
    }

    private String registryBlockName(Object block) {
        if (block == null || blockRegistry == null || registryNameMethod == null) {
            return null;
        }
        try {
            Object key = registryNameMethod.invoke(blockRegistry, block);
            if (key == null) {
                return null;
            }
            String text = String.valueOf(key);
            return text.isEmpty() || "null".equals(text) ? null : text;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static IllegalStateException failure(String operation, ReflectiveOperationException error) {
        return new IllegalStateException("scaffold " + operation + " failed", error);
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
        try {
            return playerField.get(game) != null;
        } catch (ReflectiveOperationException error) {
            throw failure("player present", error);
        }
    }

    @Override
    public float yaw() {
        try {
            Object player = playerField.get(game);
            return player == null ? 0.0f : yaw.getFloat(player);
        } catch (ReflectiveOperationException error) {
            throw failure("player yaw", error);
        }
    }

    @Override
    public double x() {
        return position(posX, "player x");
    }

    @Override
    public double y() {
        return position(posY, "player y");
    }

    @Override
    public double z() {
        return position(posZ, "player z");
    }

    private double position(Field field, String operation) {
        try {
            Object player = playerField.get(game);
            return player == null ? 0.0 : field.getDouble(player);
        } catch (ReflectiveOperationException error) {
            throw failure(operation, error);
        }
    }

    @Override
    public ScaffoldCapabilities.Slot slot(int index) {
        try {
            Object player = playerField.get(game);
            if (player == null) {
                return new ScaffoldCapabilities.Slot(true, 0, false, "");
            }
            Object inventory = inventoryField.get(player);
            Object[] slots = inventory == null ? null
                    : (Object[]) mainInventoryField.get(inventory);
            Object stack = slots != null && index >= 0 && index < slots.length
                    ? slots[index] : null;
            if (stack == null) {
                return new ScaffoldCapabilities.Slot(true, 0, false, "");
            }
            int count = stackSizeField.getInt(stack);
            if (count <= 0) {
                return new ScaffoldCapabilities.Slot(true, 0, false, "");
            }
            Object item = getItem.invoke(stack);
            if (!itemBlock.isInstance(item)) {
                return new ScaffoldCapabilities.Slot(false, count, false, "");
            }
            Object block = itemBlockBlock.get(item);
            String rawName = null;
            try {
                rawName = (String) unlocalizedName.invoke(block);
            } catch (ReflectiveOperationException ignored) {
                rawName = null;
            }
            String registryName = registryBlockName(block);
            String blockName = normalizeBlockName(
                    registryName != null ? registryName : rawName);
            if (debug) {
                String rawText = rawName == null ? "null" : rawName;
                String blockText = block == null ? "null" : block.getClass().getName();
                System.out.println("[Nocturne] scaffold slot debug index=" + index
                        + " raw=" + rawText + " norm=" + blockName + " block=" + blockText);
            }
            return new ScaffoldCapabilities.Slot(false, count, true, blockName);
        } catch (ReflectiveOperationException error) {
            throw failure("slot", error);
        }
    }

    /**
     * Normalize Forge 1.8.9 unlocalized block names to canonical modern block IDs.
     * Handles camelCase, existing snake_case, tile./minecraft: prefixes and 1.8.9 aliases.
     */
    static String normalizeBlockName(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        while (value.endsWith(".name")) {
            value = value.substring(0, value.length() - ".name".length()).trim();
        }
        if (value.isEmpty()) {
            return "";
        }
        if (value.startsWith("tile.")) {
            value = value.substring("tile.".length());
        } else if (value.startsWith("minecraft:")) {
            value = value.substring("minecraft:".length());
        }
        StringBuilder out = new StringBuilder(value.length() + 8);
        boolean pendingUnderscore = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == ':') {
                out.append(c);
                pendingUnderscore = false;
                continue;
            }
            if (c == '_' || c == '-' || c == '.' || c == ' ') {
                if (out.length() > 0) {
                    pendingUnderscore = true;
                }
                continue;
            }
            if (!Character.isLetterOrDigit(c)) {
                continue;
            }
            if (Character.isUpperCase(c)) {
                char prev = i > 0 ? value.charAt(i - 1) : 0;
                char next = i + 1 < value.length() ? value.charAt(i + 1) : 0;
                boolean prevLowerOrDigit = Character.isLowerCase(prev) || Character.isDigit(prev);
                boolean prevUpper = Character.isUpperCase(prev);
                boolean nextLower = Character.isLowerCase(next);
                char last = out.length() == 0 ? 0 : out.charAt(out.length() - 1);
                if (out.length() > 0 && last != '_' && last != ':'
                        && (prevLowerOrDigit || (prevUpper && nextLower))) {
                    out.append('_');
                }
                pendingUnderscore = false;
                out.append(Character.toLowerCase(c));
            } else {
                char last = out.length() == 0 ? 0 : out.charAt(out.length() - 1);
                if (pendingUnderscore && out.length() > 0 && last != '_' && last != ':') {
                    out.append('_');
                }
                pendingUnderscore = false;
                out.append(Character.toLowerCase(c));
            }
        }
        String normalized = aliasBlockName(out.toString());
        if (debugEnabled() && normalized.endsWith("_name")) {
            System.out.println("[Nocturne] scaffold normalize debug raw=" + raw
                    + " norm=" + normalized);
        }
        return normalized;
    }

    private static String aliasBlockName(String name) {
        switch (name) {
            case "enchantment_table":
                return "enchanting_table";
            case "snow":
                return "snow_layer";
            case "ore_coal":
                return "coal_ore";
            case "ore_diamond":
                return "diamond_ore";
            case "ore_emerald":
                return "emerald_ore";
            case "ore_gold":
                return "gold_ore";
            case "ore_iron":
                return "iron_ore";
            case "ore_lapis":
                return "lapis_ore";
            case "ore_redstone":
                return "redstone_ore";
            case "chest_trap":
                return "trapped_chest";
            case "noteblock":
                return "note_block";
            case "weighted_plate_light":
                return "light_weighted_pressure_plate";
            case "weighted_plate_heavy":
                return "heavy_weighted_pressure_plate";
            case "trip_wire":
                return "tripwire";
            case "trip_wire_source":
                return "tripwire_hook";
            case "double_plant":
                return "sunflower";
            case "tall_grass":
                return "tallgrass";
            case "fence":
                return "oak_fence";
            default:
                return name;
        }
    }

    @Override
    public int selectedSlot() {
        try {
            Object player = playerField.get(game);
            if (player == null) {
                return -1;
            }
            Object inventory = inventoryField.get(player);
            return inventory == null ? -1 : currentItemField.getInt(inventory);
        } catch (ReflectiveOperationException error) {
            throw failure("selected slot", error);
        }
    }

    @Override
    public void setSelectedSlot(int slot) {
        try {
            Object player = playerField.get(game);
            if (player == null) {
                return;
            }
            Object inventory = inventoryField.get(player);
            if (inventory != null) {
                currentItemField.setInt(inventory, slot);
            }
        } catch (ReflectiveOperationException error) {
            throw failure("set selected slot", error);
        }
    }

    @Override
    public Object worldObject() {
        try {
            return worldField.get(game);
        } catch (ReflectiveOperationException error) {
            throw failure("world", error);
        }
    }

    @Override
    public boolean singleplayer() {
        try {
            return Boolean.TRUE.equals(local.invoke(game));
        } catch (ReflectiveOperationException error) {
            throw failure("singleplayer", error);
        }
    }

    @Override
    public boolean blockAir(int x, int y, int z) {
        try {
            Object level = worldField.get(game);
            if (level == null) {
                return true;
            }
            Object pos = blockPosCtor.newInstance(x, y, z);
            boolean result = Boolean.TRUE.equals(isAirBlock.invoke(level, pos));
            previousAir = lastAir;
            lastAir = result;
            airQueries++;
            return result;
        } catch (ReflectiveOperationException error) {
            throw failure("block air", error);
        }
    }

    @Override
    public boolean available() {
        try {
            return controllerField.get(game) != null;
        } catch (ReflectiveOperationException error) {
            throw failure("placement available", error);
        }
    }

    @Override
    public boolean place(double hitX, double hitY, double hitZ, int face,
            int supportX, int supportY, int supportZ) {
        try {
            Object player = playerField.get(game);
            Object level = worldField.get(game);
            Object controller = controllerField.get(game);
            if (player == null || level == null || controller == null) {
                return false;
            }
            Object inventory = inventoryField.get(player);
            Object[] slots = inventory == null ? null
                    : (Object[]) mainInventoryField.get(inventory);
            int selected = inventory == null ? -1 : currentItemField.getInt(inventory);
            Object stack = slots != null && selected >= 0 && selected < slots.length
                    ? slots[selected] : null;
            if (stack == null) {
                return false;
            }
            int dx = 0;
            int dz = 0;
            Object facing = facing(face);
            if (face == ScaffoldCapabilities.Placement.FACE_SOUTH) {
                dz = 1;
            } else if (face == ScaffoldCapabilities.Placement.FACE_WEST) {
                dx = -1;
            } else if (face == ScaffoldCapabilities.Placement.FACE_NORTH) {
                dz = -1;
            } else if (face == ScaffoldCapabilities.Placement.FACE_EAST) {
                dx = 1;
            } else {
                return false;
            }
            Object targetPos = blockPosCtor.newInstance(supportX + dx, supportY, supportZ + dz);
            Object hit = vec3Ctor.newInstance(hitX, hitY, hitZ);
            lastSupportX = supportX;
            lastSupportY = supportY;
            lastSupportZ = supportZ;
            Object placed = place.invoke(controller, player, level, stack, targetPos, facing, hit);
            return Boolean.TRUE.equals(placed);
        } catch (ReflectiveOperationException error) {
            throw failure("place", error);
        }
    }

    private Object facing(int face) {
        if (face == ScaffoldCapabilities.Placement.FACE_SOUTH) {
            return faceSouth;
        }
        if (face == ScaffoldCapabilities.Placement.FACE_WEST) {
            return faceWest;
        }
        if (face == ScaffoldCapabilities.Placement.FACE_NORTH) {
            return faceNorth;
        }
        if (face == ScaffoldCapabilities.Placement.FACE_EAST) {
            return faceEast;
        }
        throw new IllegalArgumentException("scaffold face " + face);
    }

    @Override
    public boolean screenOpen() {
        try {
            return screenField.get(game) != null;
        } catch (ReflectiveOperationException error) {
            throw failure("screen", error);
        }
    }

    @Override
    public boolean focused() {
        return Display.isActive();
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
        if (debug && message != null && message.startsWith("[Nocturne] scaffold place ")
                && airQueries >= 2) {
            System.out.println("[Nocturne] scaffold target support=" + lastSupportX + ","
                    + lastSupportY + "," + lastSupportZ + " targetAir=" + previousAir
                    + " supportSolid=" + !lastAir + " slot=" + selectedSlot()
                    + " state=active");
        }
    }
}
