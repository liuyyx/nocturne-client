package nocturne.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class StealerTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static Stealer.Candidate candidate(int slot, String name, int count, boolean useful,
                                               Stealer.Kind kind, double score, boolean room) {
        return new Stealer.Candidate(slot, name, count, 64, useful, kind, score, room);
    }

    public static void main(String[] args) {
        Stealer.Config config = new Stealer.Config();
        check(config.minDelayMs == 110, "default min delay");
        check(config.maxDelayMs == 140, "default max delay");
        check(config.closeDelayMs == 100, "default close delay");
        check(config.autoClose, "default auto close");
        check(!config.pickEnderChest, "default ender chest off");
        check(config.usefulOnly, "default useful only on");

        check(Stealer.acceptsTitle("Chest", 3, false), "chest title");
        check(Stealer.acceptsTitle("container.chest", 3, false), "chest key title");
        check(Stealer.acceptsTitle("Large Chest", 6, false), "large chest title");
        check(Stealer.acceptsTitle("container.chestDouble", 6, false), "large chest key title");
        check(!Stealer.acceptsTitle("Ender Chest", 3, false), "ender chest off");
        check(Stealer.acceptsTitle("Ender Chest", 3, true), "ender chest on");
        check(!Stealer.acceptsTitle("Furnace", 3, true), "furnace rejected");
        check(!Stealer.acceptsTitle("Large Chest", 3, false), "row mismatch");

        check(Stealer.acceptsTitle("container.chest", "箱子", 3, false),
                "localized chest key accepted");
        check(Stealer.acceptsTitle("container.chestDouble", "大箱子", 6, false),
                "localized large chest key accepted");
        check(!Stealer.acceptsTitle("container.enderchest", "末影箱", 3, false),
                "localized ender chest off");
        check(Stealer.acceptsTitle("container.enderchest", "末影箱", 3, true),
                "localized ender chest key accepted");
        check(Stealer.acceptsTitle("container.enderChest", "末影箱", 3, true),
                "ender chest key alias accepted");
        check(!Stealer.acceptsTitle("custom.chest", "Chest", 3, false),
                "custom name key rejected despite display title");
        check(!Stealer.acceptsTitle("chat.type.text", "My Chest", 3, false),
                "non-chest key rejected despite display title");
        check(!Stealer.acceptsTitle(null, "My Chest", 3, false),
                "custom display name without key rejected");
        check(Stealer.acceptsTitle(null, "Chest", 3, false),
                "null key english chest fallback");
        check(Stealer.acceptsTitle(null, "Large Chest", 6, false),
                "null key english large chest fallback");
        check(!Stealer.acceptsTitle(null, "箱子", 3, false),
                "localized title without key rejected");
        check(!Stealer.acceptsTitle("container.chest", "Large Chest", 6, false),
                "key rows mismatch rejected");
        check(!Stealer.acceptsTitle("container.chestDouble", "大箱子", 3, false),
                "large chest key wrong rows rejected");

        check(Stealer.acceptsTitle("箱子", 3, false, "箱子", "大箱子", "末影箱"),
                "localized chinese chest accepted");
        check(Stealer.acceptsTitle("大箱子", 6, false, "箱子", "大箱子", "末影箱"),
                "localized chinese large chest accepted");
        check(!Stealer.acceptsTitle("末影箱", 3, false, "箱子", "大箱子", "末影箱"),
                "localized chinese ender chest off");
        check(Stealer.acceptsTitle("末影箱", 3, true, "箱子", "大箱子", "末影箱"),
                "localized chinese ender chest accepted");
        check(Stealer.acceptsTitle("Chest", 3, false, "Chest", "Large Chest", "Ender Chest"),
                "localized english chest accepted");
        check(Stealer.acceptsTitle("Large Chest", 6, false, "Chest", "Large Chest", "Ender Chest"),
                "localized english large chest accepted");
        check(!Stealer.acceptsTitle("我的箱子", 3, false, "箱子", "大箱子", "末影箱"),
                "localized custom name rejected");
        check(!Stealer.acceptsTitle("My Chest", 3, false, "箱子", "大箱子", "末影箱"),
                "localized english custom name rejected");
        check(!Stealer.acceptsTitle("Chest", 3, false, "箱子", "大箱子", "末影箱"),
                "english title rejected on chinese locale");
        check(!Stealer.acceptsTitle("大箱子", 3, false, "箱子", "大箱子", "末影箱"),
                "localized row mismatch large chest rejected");
        check(!Stealer.acceptsTitle("箱子", 6, false, "箱子", "大箱子", "末影箱"),
                "localized row mismatch chest rejected");
        check(!Stealer.acceptsTitle("", 3, false, "箱子", "大箱子", "末影箱"),
                "localized empty title rejected");
        check(!Stealer.acceptsTitle((String) null, 3, false, "箱子", "大箱子", "末影箱"),
                "localized null title rejected");
        check(Stealer.acceptsTitle("Chest", 3, false, null, null, null),
                "unavailable localization english fallback");
        check(Stealer.acceptsTitle("container.chest", "箱子", 3, false, "箱子", "大箱子", "末影箱"),
                "localized key precedence");
        check(!Stealer.acceptsTitle("custom.chest", "箱子", 3, false, "箱子", "大箱子", "末影箱"),
                "localized custom key rejected");
        check("container.chest".equals(Stealer.keyForLocalizedTitle("箱子", 3, false,
                        "箱子", "大箱子", "末影箱")),
                "localized key derivation chest");
        check("container.chestDouble".equals(Stealer.keyForLocalizedTitle("大箱子", 6, false,
                        "箱子", "大箱子", "末影箱")),
                "localized key derivation large chest");
        check("container.enderchest".equals(Stealer.keyForLocalizedTitle("末影箱", 3, true,
                        "箱子", "大箱子", "末影箱")),
                "localized key derivation ender chest");

        check(Stealer.delayFor(config, 0) == 110, "delay min");
        check(Stealer.delayFor(config, 30) == 140, "delay max");
        int sampled = Stealer.delayFor(config, 1000);
        check(sampled >= 110 && sampled <= 140, "delay within range");
        check(Stealer.delayFor(config, -7) >= 110 && Stealer.delayFor(config, -7) <= 140,
                "negative random normalized");

        List<Stealer.Candidate> useful = Collections.singletonList(
                candidate(0, "diamond_sword", 1, true, Stealer.Kind.SWORD, 4.0, true));
        Map<Stealer.Kind, Double> emptyInv = new EnumMap<Stealer.Kind, Double>(Stealer.Kind.class);
        Stealer stealer = new Stealer(config);
        check(stealer.step(1000, true, 7, true, useful, emptyInv, 0).action == Stealer.Action.NONE,
                "initial delay blocks");
        check(stealer.step(1109, true, 7, true, useful, emptyInv, 0).action == Stealer.Action.NONE,
                "before delay blocks");
        Stealer.Decision take = stealer.step(1110, true, 7, true, useful, emptyInv, 0);
        check(take.action == Stealer.Action.TAKE && take.slot == 0, "take after delay");
        check(stealer.takeCount() == 1, "take count");
        check(stealer.step(1150, true, 7, true, useful, emptyInv, 0).action == Stealer.Action.NONE,
                "take pacing blocks");
        check(stealer.step(1220, true, 7, true, useful, emptyInv, 0).action == Stealer.Action.TAKE,
                "next take after delay");

        Stealer noClose = new Stealer(config);
        check(noClose.step(1000, true, 8, true, new ArrayList<Stealer.Candidate>(), emptyInv, 0).action == Stealer.Action.NONE,
                "empty chest initial wait");
        check(noClose.step(1110, true, 8, true, new ArrayList<Stealer.Candidate>(), emptyInv, 0).action == Stealer.Action.NONE,
                "empty chest close wait");
        check(noClose.step(1209, true, 8, true, new ArrayList<Stealer.Candidate>(), emptyInv, 0).action == Stealer.Action.NONE,
                "empty chest before close");
        Stealer.Decision close = noClose.step(1210, true, 8, true, new ArrayList<Stealer.Candidate>(), emptyInv, 0);
        check(close.action == Stealer.Action.CLOSE && "no_eligible".equals(close.reason), "empty chest closes");

        Stealer.Config manual = new Stealer.Config();
        manual.autoClose = false;
        Stealer manualStealer = new Stealer(manual);
        manualStealer.step(1000, true, 9, true, new ArrayList<Stealer.Candidate>(), emptyInv, 0);
        check(manualStealer.step(5000, true, 9, true, new ArrayList<Stealer.Candidate>(), emptyInv, 0).action == Stealer.Action.NONE,
                "auto close off");

        Stealer.Config any = new Stealer.Config();
        any.usefulOnly = false;
        Stealer anyStealer = new Stealer(any);
        List<Stealer.Candidate> junk = Collections.singletonList(
                candidate(0, "stick", 1, false, Stealer.Kind.OTHER, 0, true));
        check(anyStealer.step(1000, true, 10, true, junk, emptyInv, 0).action == Stealer.Action.NONE,
                "any filter initial wait");
        check(anyStealer.step(1110, true, 10, true, junk, emptyInv, 0).action == Stealer.Action.TAKE,
                "usefulOnly off takes junk");

        Stealer filtered = new Stealer(config);
        filtered.step(1000, true, 11, true, junk, emptyInv, 0);
        check(filtered.step(1110, true, 11, true, junk, emptyInv, 0).action == Stealer.Action.NONE,
                "usefulOnly on skips junk");

        Stealer full = new Stealer(config);
        List<Stealer.Candidate> noRoom = Collections.singletonList(
                candidate(0, "diamond_sword", 1, true, Stealer.Kind.SWORD, 4.0, false));
        full.step(1000, true, 12, true, noRoom, emptyInv, 0);
        check(full.step(1110, true, 12, true, noRoom, emptyInv, 0).action == Stealer.Action.NONE,
                "no room skipped");
        check(full.step(1210, true, 12, true, noRoom, emptyInv, 0).action == Stealer.Action.CLOSE,
                "no room auto closes");

        Stealer gear = new Stealer(config);
        List<Stealer.Candidate> chestGear = new ArrayList<Stealer.Candidate>();
        chestGear.add(candidate(0, "iron_sword", 1, true, Stealer.Kind.SWORD, 3.0, true));
        chestGear.add(candidate(1, "diamond_sword", 1, true, Stealer.Kind.SWORD, 4.0, true));
        Map<Stealer.Kind, Double> invGear = new EnumMap<Stealer.Kind, Double>(Stealer.Kind.class);
        invGear.put(Stealer.Kind.SWORD, 2.0);
        gear.step(1000, true, 13, true, chestGear, invGear, 0);
        Stealer.Decision best = gear.step(1110, true, 13, true, chestGear, invGear, 0);
        check(best.action == Stealer.Action.TAKE && best.slot == 1, "best gear in chest");
        List<Stealer.Candidate> worse = Collections.singletonList(
                candidate(0, "iron_sword", 1, true, Stealer.Kind.SWORD, 3.0, true));
        invGear.put(Stealer.Kind.SWORD, 4.0);
        Stealer invCheck = new Stealer(config);
        invCheck.step(1000, true, 14, true, worse, invGear, 0);
        check(invCheck.step(1110, true, 14, true, worse, invGear, 0).action == Stealer.Action.NONE,
                "worse than inventory skipped");

        Stealer closed = new Stealer(config);
        closed.step(1000, true, 15, true, useful, emptyInv, 0);
        check(closed.step(1110, false, 15, true, useful, emptyInv, 0).action == Stealer.Action.NONE,
                "inactive stops");
        check(closed.currentMenu() == -1, "inactive resets menu");
        closed.step(2000, true, 15, true, useful, emptyInv, 0);
        check(closed.step(2100, true, 15, true, useful, emptyInv, 0).action == Stealer.Action.NONE,
                "reopen resets delay");
        check(closed.step(2110, true, 15, true, useful, emptyInv, 0).action == Stealer.Action.TAKE,
                "reopen takes after delay");

        System.out.println("StealerTest passed: " + checks + " checks");
    }
}
