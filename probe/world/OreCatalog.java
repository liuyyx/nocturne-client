package nocturne.world;

/** Ore catalog and stable block IDs for the frozen 1.8.9 probe scope. */
public final class OreCatalog {
    public static final int BLOCK_COAL = 16;
    public static final int BLOCK_IRON = 15;
    public static final int BLOCK_GOLD = 14;
    public static final int BLOCK_DIAMOND = 56;
    public static final int BLOCK_REDSTONE = 73;
    public static final int BLOCK_REDSTONE_LIT = 74;
    public static final int BLOCK_LAPIS = 21;
    public static final int BLOCK_EMERALD = 129;
    public static final int BLOCK_QUARTZ = 153;

    public enum Ore {
        COAL("coal", "Coal Ore", BLOCK_COAL),
        IRON("iron", "Iron Ore", BLOCK_IRON),
        GOLD("gold", "Gold Ore", BLOCK_GOLD),
        DIAMOND("diamond", "Diamond Ore", BLOCK_DIAMOND),
        REDSTONE("redstone", "Redstone Ore", BLOCK_REDSTONE),
        LAPIS("lapis", "Lapis Ore", BLOCK_LAPIS),
        EMERALD("emerald", "Emerald Ore", BLOCK_EMERALD),
        QUARTZ("quartz", "Quartz Ore", BLOCK_QUARTZ);

        public final String id;
        public final String label;
        public final int blockId;

        Ore(String id, String label, int blockId) {
            this.id = id;
            this.label = label;
            this.blockId = blockId;
        }
    }

    private OreCatalog() {
    }

    public static Ore ore(int blockId) {
        if (blockId == BLOCK_REDSTONE_LIT) {
            return Ore.REDSTONE;
        }
        for (Ore ore : Ore.values()) {
            if (ore.blockId == blockId) {
                return ore;
            }
        }
        return null;
    }

    public static boolean supportedIn(String version) {
        return "1.8.9".equals(version);
    }

    public static String supportNote(String version) {
        if ("1.8.9".equals(version)) {
            return "supported: coal/iron/gold/diamond/redstone/lapis/emerald/quartz";
        }
        return "UNKNOWN: not wired in this probe; verify in P12";
    }
}
