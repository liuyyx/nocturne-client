package nocturne.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

// P11.5 InvManager 纯模型:只整理主背包(默认 9..35),热键栏 0..8 受保护。
// P11.5 InvManager pure model: sorts main inventory (default 9..35), hotbar 0..8 protected.
public final class InvManager {
    public static final class Config {
        public int minDelayMs = 95;
        public int maxDelayMs = 135;
        public int protectedSlots = 9;
    }

    public static final class Stack {
        public final String key;
        public final int count;
        public final int maxStack;
        public final int category;

        public Stack(String key, int count, int maxStack, int category) {
            this.key = key == null ? "" : key;
            this.count = count;
            this.maxStack = Math.max(1, maxStack);
            this.category = category;
        }

        public static Stack empty() {
            return new Stack("", 0, 1, 0);
        }

        public boolean isEmpty() {
            return key.isEmpty() || count <= 0;
        }

        public boolean sameItem(Stack other) {
            return other != null && !isEmpty() && !other.isEmpty() && key.equals(other.key);
        }

        public boolean matches(Stack other) {
            if (other == null) {
                return false;
            }
            if (isEmpty() || other.isEmpty()) {
                return isEmpty() && other.isEmpty();
            }
            return key.equals(other.key) && count == other.count && maxStack == other.maxStack
                    && category == other.category;
        }
    }

    public static final class Click {
        public final int slot;
        public final int button;
        public final int mode;

        public Click(int slot, int button, int mode) {
            this.slot = slot;
            this.button = button;
            this.mode = mode;
        }
    }

    public static final class Move {
        public final List<Click> clicks;
        /** Expected logical inventory state after this move was fully applied. */
        public final Stack[] expected;

        public Move(List<Click> clicks) {
            this(clicks, null);
        }

        public Move(List<Click> clicks, Stack[] expected) {
            this.clicks = Collections.unmodifiableList(clicks);
            this.expected = expected;
        }
    }

    public static final class Plan {
        public final List<Move> moves;
        public final List<Click> clicks;
        public final Stack[] result;

        public Plan(List<Move> moves, Stack[] result) {
            this.moves = Collections.unmodifiableList(moves);
            List<Click> flattened = new ArrayList<Click>();
            for (Move move : moves) {
                flattened.addAll(move.clicks);
            }
            this.clicks = Collections.unmodifiableList(flattened);
            this.result = result;
        }
    }

    private final Config config;

    public InvManager(Config config) {
        this.config = config;
    }

    public Config config() {
        return config;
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

    public Plan plan(Stack[] slots) {
        int size = slots.length;
        int start = Math.max(0, Math.min(config.protectedSlots, size));
        Stack[] sim = new Stack[size];
        for (int i = 0; i < size; i++) {
            sim[i] = slots[i] == null ? Stack.empty() : slots[i];
        }
        List<Move> moves = new ArrayList<Move>();

        // 合并可叠加的重复堆；受保护栏位不参与。
        for (int i = start; i < size; i++) {
            if (sim[i].isEmpty()) {
                continue;
            }
            for (int j = i + 1; j < size; j++) {
                if (sim[j].isEmpty() || !sim[i].sameItem(sim[j]) || sim[i].count >= sim[i].maxStack) {
                    continue;
                }
                Stack source = sim[j];
                int moved = Math.min(sim[i].maxStack - sim[i].count, source.count);
                if (moved <= 0) {
                    continue;
                }
                List<Click> moveClicks = new ArrayList<Click>();
                moveClicks.add(new Click(j, 0, 0));
                moveClicks.add(new Click(i, 0, 0));
                int remaining = source.count - moved;
                sim[i] = new Stack(sim[i].key, sim[i].count + moved, sim[i].maxStack, sim[i].category);
                sim[j] = Stack.empty();
                if (remaining > 0) {
                    moveClicks.add(new Click(j, 0, 0));
                    sim[j] = new Stack(source.key, remaining, source.maxStack, source.category);
                }
                moves.add(new Move(moveClicks, snapshotStacks(sim)));
            }
        }

        List<Stack> items = new ArrayList<Stack>();
        for (int i = start; i < size; i++) {
            if (!sim[i].isEmpty()) {
                items.add(sim[i]);
            }
        }
        Collections.sort(items, new Comparator<Stack>() {
            @Override
            public int compare(Stack left, Stack right) {
                int category = Integer.compare(left.category, right.category);
                if (category != 0) {
                    return category;
                }
                int key = left.key.compareTo(right.key);
                if (key != 0) {
                    return key;
                }
                return Integer.compare(right.count, left.count);
            }
        });
        Stack[] target = new Stack[size];
        for (int i = 0; i < size; i++) {
            target[i] = i < start ? sim[i] : Stack.empty();
        }
        for (int i = 0; i < items.size() && start + i < size; i++) {
            target[start + i] = items.get(i);
        }

        for (int i = start; i < size; i++) {
            if (target[i].isEmpty() || sim[i].matches(target[i])) {
                continue;
            }
            int source = -1;
            for (int j = i + 1; j < size; j++) {
                if (sim[j].matches(target[i])) {
                    source = j;
                    break;
                }
            }
            if (source < 0) {
                continue;
            }
            List<Click> moveClicks = new ArrayList<Click>();
            if (sim[i].isEmpty()) {
                moveClicks.add(new Click(source, 0, 0));
                moveClicks.add(new Click(i, 0, 0));
                sim[i] = sim[source];
                sim[source] = Stack.empty();
            } else {
                moveClicks.add(new Click(source, 0, 0));
                moveClicks.add(new Click(i, 0, 0));
                moveClicks.add(new Click(source, 0, 0));
                Stack old = sim[i];
                sim[i] = sim[source];
                sim[source] = old;
            }
            moves.add(new Move(moveClicks, snapshotStacks(sim)));
        }
        return new Plan(moves, sim);
    }

    private static Stack[] snapshotStacks(Stack[] source) {
        Stack[] copy = new Stack[source.length];
        System.arraycopy(source, 0, copy, 0, source.length);
        return copy;
    }

    public boolean sorted(Stack[] slots) {
        int start = Math.max(0, Math.min(config.protectedSlots, slots.length));
        int lastCategory = Integer.MIN_VALUE;
        String lastKey = "";
        int lastCount = Integer.MAX_VALUE;
        boolean sawEmpty = false;
        for (int i = start; i < slots.length; i++) {
            Stack stack = slots[i] == null ? Stack.empty() : slots[i];
            if (stack.isEmpty()) {
                sawEmpty = true;
                continue;
            }
            if (sawEmpty) {
                return false;
            }
            if (stack.category < lastCategory
                    || stack.category == lastCategory && stack.key.compareTo(lastKey) < 0
                    || stack.category == lastCategory && stack.key.equals(lastKey) && stack.count > lastCount) {
                return false;
            }
            lastCategory = stack.category;
            lastKey = stack.key;
            lastCount = stack.count;
        }
        return true;
    }
}
