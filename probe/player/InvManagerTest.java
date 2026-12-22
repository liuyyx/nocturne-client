package nocturne.player;

import java.util.HashMap;
import java.util.Map;

public final class InvManagerTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static InvManager.Stack stack(String key, int count, int maxStack, int category) {
        return new InvManager.Stack(key, count, maxStack, category);
    }

    private static InvManager.Stack[] emptySlots() {
        InvManager.Stack[] slots = new InvManager.Stack[36];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = InvManager.Stack.empty();
        }
        return slots;
    }

    private static Map<String, Integer> totals(InvManager.Stack[] slots) {
        Map<String, Integer> result = new HashMap<String, Integer>();
        for (InvManager.Stack stack : slots) {
            if (!stack.isEmpty()) {
                Integer previous = result.get(stack.key);
                result.put(stack.key, (previous == null ? 0 : previous) + stack.count);
            }
        }
        return result;
    }

    private static void checkProtected(InvManager.Stack[] before, InvManager.Stack[] after) {
        for (int i = 0; i < 9; i++) {
            check(before[i].matches(after[i]), "protected slot changed " + i);
        }
    }

    public static void main(String[] args) {
        InvManager.Config config = new InvManager.Config();
        check(config.minDelayMs == 95, "default min delay");
        check(config.maxDelayMs == 135, "default max delay");
        check(config.protectedSlots == 9, "default protected slots");
        check(InvManager.delayFor(config, 0) == 95, "delay min");
        check(InvManager.delayFor(config, 40) == 135, "delay max");
        int sampled = InvManager.delayFor(config, 1000);
        check(sampled >= 95 && sampled <= 135, "delay range");

        InvManager manager = new InvManager(config);
        InvManager.Stack[] empty = emptySlots();
        check(manager.plan(empty).clicks.isEmpty(), "empty inventory no clicks");
        check(manager.sorted(empty), "empty sorted");

        InvManager.Stack[] ordered = emptySlots();
        ordered[0] = stack("bow", 1, 1, 0);
        ordered[9] = stack("bow", 1, 1, 0);
        ordered[10] = stack("apple", 16, 64, 1);
        ordered[11] = stack("stone", 32, 64, 2);
        ordered[12] = stack("arrow", 32, 64, 4);
        check(manager.plan(ordered).clicks.isEmpty(), "already sorted no clicks");
        check(manager.sorted(ordered), "already sorted predicate");

        InvManager.Stack[] messy = emptySlots();
        messy[0] = stack("bow", 1, 1, 0);
        messy[1] = stack("apple", 16, 64, 1);
        messy[2] = stack("stone", 7, 64, 2);
        messy[9] = stack("stone", 16, 64, 2);
        messy[10] = stack("bow", 1, 1, 0);
        messy[11] = stack("apple", 16, 64, 1);
        messy[12] = stack("stick", 16, 64, 4);
        messy[13] = stack("stone", 16, 64, 2);
        messy[14] = stack("apple", 16, 64, 1);
        messy[15] = stack("bow", 1, 1, 0);
        messy[16] = stack("arrow", 32, 64, 4);
        InvManager.Plan plan = manager.plan(messy);
        check(!plan.clicks.isEmpty(), "messy needs clicks");
        check(!plan.moves.isEmpty(), "messy needs moves");
        for (InvManager.Click click : plan.clicks) {
            check(click.slot >= 9, "protected slot clicked " + click.slot);
            check(click.button == 0 && click.mode == 0, "simple click mode");
        }
        for (InvManager.Move move : plan.moves) {
            check(move.clicks.size() == 2 || move.clicks.size() == 3, "atomic move size");
            if (move.clicks.size() == 3) {
                check(move.clicks.get(0).slot == move.clicks.get(2).slot, "swap returns to source");
            }
        }
        checkProtected(messy, plan.result);
        check(totals(messy).equals(totals(plan.result)), "totals conserved");
        check(manager.sorted(plan.result), "result sorted");
        check("bow".equals(plan.result[9].key) && "bow".equals(plan.result[10].key), "gear first");
        check("apple".equals(plan.result[11].key) && plan.result[11].count == 32, "food merged");
        check("stone".equals(plan.result[12].key) && plan.result[12].count == 32, "blocks merged");
        check("arrow".equals(plan.result[13].key) && "stick".equals(plan.result[14].key), "other ordered");
        check(plan.result[15].isEmpty(), "tail empty");
        check(manager.plan(plan.result).clicks.isEmpty(), "second pass no clicks");

        InvManager.Stack[] full = emptySlots();
        for (int i = 0; i < 9; i++) {
            full[i] = stack("bow", 1, 1, 0);
        }
        String[] names = {"stone", "apple", "arrow", "stick", "bow", "stone", "apple", "dirt", "bow"};
        int[] categories = {2, 1, 4, 4, 0, 2, 1, 2, 0};
        for (int i = 0; i < 27; i++) {
            boolean unstackable = "bow".equals(names[i % names.length]);
            full[9 + i] = stack(names[i % names.length], unstackable ? 1 : 1 + i % 7,
                    unstackable ? 1 : 64, categories[i % names.length]);
        }
        InvManager.Plan fullPlan = manager.plan(full);
        check(!fullPlan.clicks.isEmpty(), "full scrambled needs clicks");
        checkProtected(full, fullPlan.result);
        check(totals(full).equals(totals(fullPlan.result)), "full totals conserved");
        check(manager.sorted(fullPlan.result), "full result sorted");
        check(manager.plan(fullPlan.result).clicks.isEmpty(), "full second pass no clicks");

        System.out.println("InvManagerTest passed: " + checks + " checks");
    }
}
