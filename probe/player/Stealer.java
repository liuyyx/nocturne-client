package nocturne.player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// P11.4 Stealer 纯模型:箱子筛选、装备比较、容量与节流/自动关闭。
// P11.4 Stealer pure model: chest filtering, gear comparison, room and pacing/auto-close.
public final class Stealer {
    public static final class Config {
        public int minDelayMs = 110;
        public int maxDelayMs = 140;
        public int closeDelayMs = 100;
        public boolean autoClose = true;
        public boolean pickEnderChest = false;
        public boolean usefulOnly = true;
    }

    public enum Kind { ARMOR, SWORD, PICKAXE, AXE, SHOVEL, BOW, OTHER }
    public enum Action { NONE, TAKE, CLOSE }

    public static final class Candidate {
        public final int slot;
        public final String name;
        public final int count;
        public final int maxStack;
        public final boolean useful;
        public final Kind kind;
        public final double score;
        public final boolean hasRoom;

        public Candidate(int slot, String name, int count, int maxStack,
                         boolean useful, Kind kind, double score, boolean hasRoom) {
            this.slot = slot;
            this.name = name;
            this.count = count;
            this.maxStack = maxStack;
            this.useful = useful;
            this.kind = kind;
            this.score = score;
            this.hasRoom = hasRoom;
        }
    }

    public static final class Decision {
        public final Action action;
        public final int slot;
        public final String reason;

        public Decision(Action action, int slot, String reason) {
            this.action = action;
            this.slot = slot;
            this.reason = reason;
        }
    }

    private static final Decision NONE = new Decision(Action.NONE, -1, "");
    private final Config config;
    private int currentMenu = -1;
    private long nextTakeAt;
    private long closeAt = -1;
    private int takeCount;

    public Stealer(Config config) {
        this.config = config;
    }

    public Config config() {
        return config;
    }

    public int takeCount() {
        return takeCount;
    }

    public int currentMenu() {
        return currentMenu;
    }

    public void reset() {
        currentMenu = -1;
        nextTakeAt = 0;
        closeAt = -1;
        takeCount = 0;
    }

    public static boolean acceptsTitle(String title, int rows, boolean pickEnderChest) {
        return acceptsTitle(null, title, rows, pickEnderChest);
    }

    public static boolean acceptsTitle(String titleKey, String title, int rows,
                                       boolean pickEnderChest) {
        String key = normalizeKey(titleKey);
        if (key != null) {
            return acceptsKey(key, rows, pickEnderChest);
        }
        if (title == null) {
            return false;
        }
        String name = title.trim();
        if (rows == 6) {
            return "Large Chest".equals(name) || "container.chestDouble".equals(name);
        }
        if (rows != 3) {
            return false;
        }
        return "Chest".equals(name) || "container.chest".equals(name)
                || pickEnderChest && ("Ender Chest".equals(name)
                        || isEnderChestKey(name));
    }

    public static String keyForLocalizedTitle(String title, int rows, boolean pickEnderChest,
                                              String localizedChest, String localizedLarge,
                                              String localizedEnder) {
        if (title == null) {
            return null;
        }
        String name = title.trim();
        if (name.isEmpty()) {
            return null;
        }
        if (rows == 6) {
            if (matchesLocalized(name, localizedLarge)) {
                return "container.chestDouble";
            }
            if (!isLocalized(localizedLarge) && "Large Chest".equals(name)) {
                return "container.chestDouble";
            }
            return null;
        }
        if (rows != 3) {
            return null;
        }
        if (matchesLocalized(name, localizedChest)) {
            return "container.chest";
        }
        if (!isLocalized(localizedChest) && "Chest".equals(name)) {
            return "container.chest";
        }
        if (pickEnderChest) {
            if (matchesLocalized(name, localizedEnder)) {
                return "container.enderchest";
            }
            if (!isLocalized(localizedEnder) && "Ender Chest".equals(name)) {
                return "container.enderchest";
            }
        }
        return null;
    }

    public static boolean acceptsTitle(String title, int rows, boolean pickEnderChest,
                                       String localizedChest, String localizedLarge,
                                       String localizedEnder) {
        return acceptsTitle(null, title, rows, pickEnderChest,
                localizedChest, localizedLarge, localizedEnder);
    }

    public static boolean acceptsTitle(String titleKey, String title, int rows,
                                       boolean pickEnderChest, String localizedChest,
                                       String localizedLarge, String localizedEnder) {
        String key = normalizeKey(titleKey);
        if (key != null) {
            return acceptsKey(key, rows, pickEnderChest);
        }
        if (keyForLocalizedTitle(title, rows, pickEnderChest,
                localizedChest, localizedLarge, localizedEnder) != null) {
            return true;
        }
        if (!isLocalized(localizedChest) && !isLocalized(localizedLarge)
                && !isLocalized(localizedEnder)) {
            return acceptsTitle(title, rows, pickEnderChest);
        }
        return false;
    }

    private static boolean acceptsKey(String key, int rows, boolean pickEnderChest) {
        if (rows == 6) {
            return "container.chestDouble".equals(key);
        }
        if (rows != 3) {
            return false;
        }
        return "container.chest".equals(key)
                || pickEnderChest && isEnderChestKey(key);
    }

    private static boolean matchesLocalized(String name, String localized) {
        return isLocalized(localized) && name.equals(localized.trim());
    }

    private static boolean isLocalized(String text) {
        if (text == null) {
            return false;
        }
        String value = text.trim();
        return !value.isEmpty() && !value.startsWith("container.");
    }

    private static String normalizeKey(String titleKey) {
        if (titleKey == null) {
            return null;
        }
        String key = titleKey.trim();
        if (key.startsWith("minecraft:")) {
            key = key.substring(10);
        }
        return key.isEmpty() ? null : key;
    }

    private static boolean isEnderChestKey(String key) {
        return "container.enderchest".equals(key) || "container.enderChest".equals(key);
    }

    public static int delayFor(Config config, long random) {
        int min = Math.max(0, config.minDelayMs);
        int max = Math.max(min, config.maxDelayMs);
        int span = max - min;
        if (span == 0) {
            return min;
        }
        long value = random < 0 ? -random : random;
        return min + (int) (value % (span + 1));
    }

    public Decision step(long now, boolean active, int menuKey, boolean titleAccepted,
                         List<Candidate> candidates, Map<Kind, Double> inventoryBest, long random) {
        if (!active || menuKey < 0 || !titleAccepted) {
            reset();
            return NONE;
        }
        if (menuKey != currentMenu) {
            currentMenu = menuKey;
            nextTakeAt = now + delayFor(config, random);
            closeAt = -1;
            takeCount = 0;
        }
        if (now < nextTakeAt) {
            return NONE;
        }

        Map<Kind, Double> bestInChest = new HashMap<Kind, Double>();
        for (Candidate candidate : candidates) {
            if (candidate == null || candidate.count <= 0 || candidate.kind == Kind.OTHER) {
                continue;
            }
            Double previous = bestInChest.get(candidate.kind);
            if (previous == null || candidate.score > previous) {
                bestInChest.put(candidate.kind, candidate.score);
            }
        }

        Candidate chosen = null;
        for (Candidate candidate : candidates) {
            if (candidate == null || candidate.count <= 0 || !candidate.hasRoom) {
                continue;
            }
            if (config.usefulOnly && !candidate.useful) {
                continue;
            }
            if (candidate.kind != Kind.OTHER) {
                Double inventoryScore = inventoryBest == null ? null : inventoryBest.get(candidate.kind);
                if (inventoryScore != null && candidate.score <= inventoryScore) {
                    continue;
                }
                Double chestScore = bestInChest.get(candidate.kind);
                if (chestScore != null && candidate.score < chestScore) {
                    continue;
                }
            }
            chosen = candidate;
            break;
        }

        if (chosen != null) {
            takeCount++;
            nextTakeAt = now + delayFor(config, random);
            closeAt = -1;
            return new Decision(Action.TAKE, chosen.slot, "take");
        }

        if (!config.autoClose) {
            closeAt = -1;
            return NONE;
        }
        if (closeAt < 0) {
            closeAt = now + Math.max(0, config.closeDelayMs);
        }
        if (now >= closeAt) {
            closeAt = -1;
            return new Decision(Action.CLOSE, -1, "no_eligible");
        }
        return NONE;
    }
}
