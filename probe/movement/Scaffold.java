package nocturne.movement;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

// P11.3 Scaffold 纯模型：配置、材料/目标校验、放置节奏与取消状态。
// P11.3 Scaffold pure model: config, material/target validation, pacing and cancel state.
public final class Scaffold {
    public enum Mode {
        TELLY_BRIDGE, GOD_BRIDGE, WALK
    }

    public enum Action {
        NONE, PLACE, NO_MATERIAL, CANCELLED
    }

    public static final class Config {
        public Mode mode = Mode.TELLY_BRIDGE;
        public boolean swapBack = true;
        public int placeDelayTicks = 1;
        public int placeDelayRandom = 2;
        public int rotationSpeed = 127;
        public boolean swingHand = true;
        public boolean safeWalk = false;
        public boolean emergencyPlacement = true;
        public final Set<String> blacklist = new HashSet<String>(Arrays.asList(
                "air", "water", "lava", "enchanting_table", "glass_pane", "iron_bars",
                "snow_layer", "coal_ore", "diamond_ore", "emerald_ore", "chest",
                "trapped_chest", "torch", "anvil", "note_block", "jukebox", "tnt",
                "gold_ore", "iron_ore", "lapis_ore", "stone_pressure_plate",
                "light_weighted_pressure_plate", "heavy_weighted_pressure_plate",
                "stone_button", "lever", "tallgrass", "tripwire", "tripwire_hook",
                "rail", "cornflower", "red_mushroom", "brown_mushroom", "vine",
                "sunflower", "ladder", "furnace", "sand", "cactus", "dispenser",
                "dropper", "crafting_table", "web", "pumpkin", "cobblestone_wall",
                "oak_fence", "redstone_torch", "flower_pot", "scaffolding"));
    }

    public static final class Candidate {
        public final int x;
        public final int y;
        public final int z;
        public final int supportX;
        public final int supportY;
        public final int supportZ;
        public final int face;

        public Candidate(int x, int y, int z, int supportX, int supportY, int supportZ, int face) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.supportX = supportX;
            this.supportY = supportY;
            this.supportZ = supportZ;
            this.face = face;
        }
    }

    private final Config config;
    private Candidate target;
    private long nextPlaceAt;
    private int placedCount;
    private boolean exhausted;

    public Scaffold(Config config) {
        this.config = config;
    }

    public Config config() {
        return config;
    }

    public Candidate target() {
        return target;
    }

    public int placedCount() {
        return placedCount;
    }

    public boolean exhausted() {
        return exhausted;
    }

    public boolean blacklisted(String blockName) {
        if (blockName == null) {
            return true;
        }
        String normalized = blockName.toLowerCase();
        if (normalized.startsWith("tile.")) {
            normalized = normalized.substring(5);
        }
        if (normalized.startsWith("minecraft:")) {
            normalized = normalized.substring(10);
        }
        return config.blacklist.contains(normalized);
    }

    public int nextDelayTicks(long randomValue) {
        int span = Math.max(0, config.placeDelayRandom);
        int extra = span == 0 ? 0 : (int) Math.floorMod(randomValue, span + 1L);
        return Math.max(0, config.placeDelayTicks) + extra;
    }

    public Action step(long nowMs, boolean active, boolean hasMaterial,
                       boolean targetAir, boolean supportSolid, Candidate candidate) {
        if (!active) {
            cancel();
            return Action.CANCELLED;
        }
        if (!hasMaterial) {
            target = null;
            nextPlaceAt = 0L;
            exhausted = true;
            return Action.NO_MATERIAL;
        }
        exhausted = false;
        if (candidate == null || !targetAir || !supportSolid) {
            target = null;
            return Action.NONE;
        }
        if (nowMs < nextPlaceAt) {
            return Action.NONE;
        }
        target = candidate;
        nextPlaceAt = nowMs + Math.max(0, config.placeDelayTicks) * 50L;
        placedCount++;
        return Action.PLACE;
    }

    public void cancel() {
        target = null;
        nextPlaceAt = 0L;
    }

    public void reset() {
        cancel();
        placedCount = 0;
        exhausted = false;
    }
}
