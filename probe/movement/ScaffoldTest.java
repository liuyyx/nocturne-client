package nocturne.movement;

public final class ScaffoldTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        Scaffold.Config config = new Scaffold.Config();
        check(config.mode == Scaffold.Mode.TELLY_BRIDGE && config.swapBack,
                "default mode and swap back");
        check(config.placeDelayTicks == 1 && config.placeDelayRandom == 2,
                "default placement delay");
        check(config.rotationSpeed == 127 && config.swingHand && config.emergencyPlacement,
                "default rotation and placement flags");
        check(!config.safeWalk, "default safe walk");

        Scaffold scaffold = new Scaffold(config);
        check(scaffold.blacklisted("minecraft:chest"), "blacklist chest");
        check(scaffold.blacklisted("tile.air"), "blacklist tile air");
        check(scaffold.blacklisted("TNT"), "blacklist case insensitive");
        check(!scaffold.blacklisted("stone"), "stone allowed");
        check(scaffold.blacklisted("chest") && scaffold.blacklisted("glass_pane")
                        && scaffold.blacklisted("tnt"),
                "default blacklist matches P11.3 baseline blocks");
        check(!scaffold.blacklisted("obsidian") && !scaffold.blacklisted("bedrock"),
                "obsidian/bedrock allowed per P11.3 baseline blacklist");

        check(scaffold.nextDelayTicks(0) == 1, "delay base");
        check(scaffold.nextDelayTicks(1) == 2, "delay range");
        check(scaffold.nextDelayTicks(2) == 3, "delay max");
        check(scaffold.nextDelayTicks(3) == 1, "delay wrap");

        Scaffold.Candidate candidate = new Scaffold.Candidate(2, 4, 3, 2, 4, 2, 3);
        check(scaffold.step(0, true, true, true, true, candidate) == Scaffold.Action.PLACE,
                "valid placement");
        check(scaffold.placedCount() == 1 && scaffold.target() == candidate, "placed state");
        check(scaffold.step(20, true, true, true, true, candidate) == Scaffold.Action.NONE,
                "cooldown blocks placement");
        check(scaffold.step(50, true, true, true, true, candidate) == Scaffold.Action.PLACE,
                "cooldown allows placement");
        check(scaffold.placedCount() == 2, "placed count");

        check(scaffold.step(100, true, true, false, true, candidate) == Scaffold.Action.NONE,
                "occupied target rejected");
        check(scaffold.target() == null, "occupied clears target");
        check(scaffold.step(100, true, true, true, false, candidate) == Scaffold.Action.NONE,
                "missing support rejected");
        check(scaffold.step(100, true, false, true, true, candidate) == Scaffold.Action.NO_MATERIAL,
                "no material");
        check(scaffold.exhausted() && scaffold.target() == null, "no material clears target");
        check(scaffold.step(150, true, true, true, true, candidate) == Scaffold.Action.PLACE,
                "material returns");
        check(!scaffold.exhausted(), "material return clears exhausted");

        check(scaffold.step(200, false, true, true, true, candidate) == Scaffold.Action.CANCELLED,
                "inactive cancels");
        check(scaffold.target() == null, "cancel clears target");
        scaffold.reset();
        check(scaffold.placedCount() == 0 && scaffold.target() == null && !scaffold.exhausted(),
                "reset clears state");

        config.placeDelayTicks = 0;
        config.placeDelayRandom = 0;
        check(scaffold.nextDelayTicks(99) == 0, "zero delay");
        config.placeDelayTicks = 2;
        config.placeDelayRandom = 0;
        check(scaffold.step(1000, true, true, true, true, candidate) == Scaffold.Action.PLACE,
                "place at zero delay");
        check(scaffold.step(1050, true, true, true, true, candidate) == Scaffold.Action.NONE,
                "fixed two tick delay blocks");
        check(scaffold.step(1100, true, true, true, true, candidate) == Scaffold.Action.PLACE,
                "fixed two tick delay allows");
        config.placeDelayTicks = 6;
        config.placeDelayRandom = 0;
        scaffold.reset();
        check(scaffold.nextDelayTicks(123) == 6, "fixed six tick delay ignores random");
        check(scaffold.step(1000, true, true, true, true, candidate) == Scaffold.Action.PLACE,
                "six tick delay first placement");
        check(scaffold.step(1299, true, true, true, true, candidate) == Scaffold.Action.NONE,
                "six tick delay blocks before 300ms");
        check(scaffold.step(1300, true, true, true, true, candidate) == Scaffold.Action.PLACE,
                "six tick delay allows at exact 300ms boundary");
        System.out.println("ScaffoldTest passed: " + checks + " checks");
    }
}
