package nocturne;

import java.util.ArrayList;
import java.util.List;

/** Pure Java 8 fake-host checks for the shared ScaffoldPresenter. */
public final class ScaffoldPresenterTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class FakeSettings implements ScaffoldCapabilities.SettingsView {
        boolean scaffold;
        int delay = 1;
        int lastDelayFallback = Integer.MIN_VALUE;
        final List<String> flags = new ArrayList<String>();
        final List<String> numbers = new ArrayList<String>();

        @Override
        public boolean flag(String id, boolean fallback) {
            flags.add(id);
            if ("scaffold".equals(id)) {
                return scaffold;
            }
            return fallback;
        }

        @Override
        public int number(String id, int fallback) {
            numbers.add(id);
            if ("scaffoldDelay".equals(id)) {
                lastDelayFallback = fallback;
                return delay;
            }
            return fallback;
        }
    }

    private static final class FakePlayer implements ScaffoldCapabilities.PlayerView {
        boolean present = true;
        float yaw;
        double x = 0.5;
        double y = 10.0;
        double z = 0.5;

        @Override
        public boolean present() {
            return present;
        }

        @Override
        public float yaw() {
            return yaw;
        }

        @Override
        public double x() {
            return x;
        }

        @Override
        public double y() {
            return y;
        }

        @Override
        public double z() {
            return z;
        }
    }

    private static final class FakeInventory implements ScaffoldCapabilities.InventoryView {
        final ScaffoldCapabilities.Slot[] slots =
                new ScaffoldCapabilities.Slot[HOTBAR_SLOTS];
        int selected = 0;
        final List<Integer> selections = new ArrayList<Integer>();

        FakeInventory() {
            for (int i = 0; i < slots.length; i++) {
                slots[i] = new ScaffoldCapabilities.Slot(true, 0, false, "");
            }
        }

        void put(int index, int count, boolean block, String name) {
            slots[index] = new ScaffoldCapabilities.Slot(count <= 0, count, block, name);
        }

        @Override
        public ScaffoldCapabilities.Slot slot(int index) {
            if (index < 0 || index >= slots.length) {
                return new ScaffoldCapabilities.Slot(true, 0, false, "");
            }
            return slots[index];
        }

        @Override
        public int selectedSlot() {
            return selected;
        }

        @Override
        public void setSelectedSlot(int slot) {
            selected = slot;
            selections.add(slot);
        }
    }

    private static final class FakeHost implements ScaffoldCapabilities.Context,
            ScaffoldCapabilities.WorldView, ScaffoldCapabilities.Placement,
            ScaffoldCapabilities.ScreenView, ScaffoldCapabilities.WindowView,
            ScaffoldCapabilities.RuntimeReporter, ScaffoldCapabilities.Log {
        final FakeSettings settings = new FakeSettings();
        final FakePlayer player = new FakePlayer();
        final FakeInventory inventory = new FakeInventory();
        final List<String> runtimeEvents = new ArrayList<String>();
        final List<String> logs = new ArrayList<String>();
        final List<String> blockQueries = new ArrayList<String>();
        Object level = new Object();
        boolean singleplayer = true;
        boolean screenOpen;
        boolean focused = true;
        boolean targetAir = true;
        boolean supportAir;
        boolean placeOk = true;
        int placeCalls;
        int lastFace = -1;
        int lastSupportX;
        int lastSupportY;
        int lastSupportZ;
        double lastHitX;
        double lastHitY;
        double lastHitZ;

        @Override
        public ScaffoldCapabilities.SettingsView settings() {
            return settings;
        }

        @Override
        public ScaffoldCapabilities.PlayerView player() {
            return player;
        }

        @Override
        public ScaffoldCapabilities.InventoryView inventory() {
            return inventory;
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
        public Object worldObject() {
            return level;
        }

        @Override
        public boolean singleplayer() {
            return singleplayer;
        }

        @Override
        public boolean blockAir(int x, int y, int z) {
            blockQueries.add(x + "," + y + "," + z);
            if (x == 0 && y == 9 && z == 0) {
                return supportAir;
            }
            return targetAir;
        }

        @Override
        public boolean available() {
            return true;
        }

        @Override
        public boolean place(double hitX, double hitY, double hitZ, int face,
                int supportX, int supportY, int supportZ) {
            placeCalls++;
            lastHitX = hitX;
            lastHitY = hitY;
            lastHitZ = hitZ;
            lastFace = face;
            lastSupportX = supportX;
            lastSupportY = supportY;
            lastSupportZ = supportZ;
            if (!placeOk) {
                return false;
            }
            int selected = inventory.selectedSlot();
            ScaffoldCapabilities.Slot slot = inventory.slot(selected);
            if (!slot.empty && slot.count > 0) {
                inventory.put(selected, slot.count - 1, slot.blockItem, slot.blockName);
            }
            return true;
        }

        @Override
        public boolean screenOpen() {
            return screenOpen;
        }

        @Override
        public boolean focused() {
            return focused;
        }

        @Override
        public void runtime(String id, String token) {
            runtimeEvents.add(id + ":" + token);
        }

        @Override
        public void info(String message) {
            logs.add(message);
        }

        boolean hasLog(String message) {
            return logs.contains(message);
        }

        int countLogs(String fragment) {
            int count = 0;
            for (String line : logs) {
                if (line.contains(fragment)) {
                    count++;
                }
            }
            return count;
        }

        String lastRuntime(String id) {
            String prefix = id + ":";
            for (int i = runtimeEvents.size() - 1; i >= 0; i--) {
                String event = runtimeEvents.get(i);
                if (event.startsWith(prefix)) {
                    return event.substring(prefix.length());
                }
            }
            return null;
        }

        int runtimeCount(String id) {
            String prefix = id + ":";
            int count = 0;
            for (String event : runtimeEvents) {
                if (event.startsWith(prefix)) {
                    count++;
                }
            }
            return count;
        }
    }

    public static void main(String[] args) {
        disabledThenEnabledConfig();
        blacklistPlaceAndDisableRestore();
        pauseStatesAndNoMaterialRestore();
        worldSwitchLeaveAndSingleplayer();
        directionsAndTargetValidation();
        delayConfig();
        runtimeTokenAndLogDeduplication();
        System.out.println("ScaffoldPresenterTest passed: " + checks + " checks");
    }

    private static void disabledThenEnabledConfig() {
        FakeHost host = new FakeHost();
        host.settings.scaffold = false;
        host.settings.delay = 100;
        host.inventory.put(0, 2, true, "tile.stone");
        ScaffoldPresenter presenter = new ScaffoldPresenter(host);

        check(host.settings.flags.contains("scaffold"), "constructor reads scaffold flag");
        check(host.settings.numbers.contains("scaffoldDelay"), "constructor reads delay");
        check(host.settings.lastDelayFallback == 1, "delay fallback default");
        presenter.tick();
        check(host.hasLog("[Nocturne] scaffold state=disabled"), "disabled state log");
        check("null".equals(host.lastRuntime("scaffold")), "disabled runtime token");
        check(host.placeCalls == 0, "disabled never places");

        host.settings.scaffold = true;
        presenter.tick();
        check(host.hasLog("[Nocturne] scaffold enabled=true"), "enabled log");
        check(host.hasLog("[Nocturne] scaffold state=active"), "active state log");
        check("active".equals(host.lastRuntime("scaffold")), "active runtime token");
        check(host.placeCalls == 1, "enabled places");
        check(host.hasLog("[Nocturne] scaffold place x=0 y=9 z=1 slot=0 before=2 after=1 ok=true placed=1"),
                "placement log");
    }

    private static void blacklistPlaceAndDisableRestore() {
        FakeHost host = new FakeHost();
        host.settings.scaffold = true;
        host.settings.delay = 100;
        host.player.yaw = 0f;
        host.inventory.selected = 4;
        host.inventory.put(0, 64, true, "tile.chest");
        host.inventory.put(1, 64, false, "item.apple");
        host.inventory.put(2, 5, true, "tile.glass_pane");
        host.inventory.put(3, 5, true, "tile.stone");
        ScaffoldPresenter presenter = new ScaffoldPresenter(host);

        presenter.tick();
        check(host.inventory.selected == 3, "selected non-blacklisted block slot");
        check(host.placeCalls == 1, "placed once");
        check(host.lastFace == ScaffoldCapabilities.Placement.FACE_SOUTH, "south face");
        check(host.lastSupportX == 0 && host.lastSupportY == 9 && host.lastSupportZ == 0,
                "support coordinates");
        check(host.lastHitX == 0.5 && host.lastHitY == 9.5 && host.lastHitZ == 1.0,
                "south hit point");
        check(host.blockQueries.contains("0,9,1") && host.blockQueries.contains("0,9,0"),
                "target and support air queries");
        check(host.hasLog("[Nocturne] scaffold place x=0 y=9 z=1 slot=3 before=5 after=4 ok=true placed=1"),
                "blacklist skip placement log");
        check(host.inventory.selections.contains(3), "selected slot write recorded");

        presenter.tick();
        check(host.placeCalls == 1, "delay blocks immediate second place");
        check(host.inventory.selected == 3, "selected material slot retained while active");

        host.settings.scaffold = false;
        presenter.tick();
        check(host.hasLog("[Nocturne] scaffold enabled=false"), "disabled log");
        check(host.hasLog("[Nocturne] scaffold state=disabled"), "disabled state");
        check("null".equals(host.lastRuntime("scaffold")), "disabled reports null");
        check(host.inventory.selected == 4, "disable restores previous slot");

        host.settings.scaffold = true;
        presenter.tick();
        check(host.placeCalls == 2, "re-enable places again");
        check(host.inventory.selected == 3, "re-enabled selected material slot");
        check(host.hasLog("[Nocturne] scaffold place x=0 y=9 z=1 slot=3 before=4 after=3 ok=true placed=1"),
                "placed count resets on disable");
        host.settings.scaffold = false;
        presenter.tick();
        check(host.inventory.selected == 4, "disable restores re-enabled previous slot");
    }

    private static void pauseStatesAndNoMaterialRestore() {
        FakeHost host = new FakeHost();
        host.settings.scaffold = true;
        host.settings.delay = 100;
        host.inventory.selected = 5;
        host.inventory.put(2, 1, true, "tile.stone");
        ScaffoldPresenter presenter = new ScaffoldPresenter(host);

        presenter.tick();
        check(host.placeCalls == 1, "material placed");
        check(host.inventory.selected == 2, "material selected for placement");
        check(host.hasLog("[Nocturne] scaffold place x=0 y=9 z=1 slot=2 before=1 after=0 ok=true placed=1"),
                "before/after count log");
        presenter.tick();
        check(host.placeCalls == 1, "no second place without material");
        check(host.inventory.selected == 5, "no material restores previous slot");
        check(host.hasLog("[Nocturne] scaffold state=no_material"), "no material state log");
        check("no-material".equals(host.lastRuntime("scaffold")), "no material runtime token");

        host.inventory.put(2, 2, true, "tile.stone");
        presenter.tick();
        check(host.placeCalls == 2, "material available places again");
        check(host.inventory.selected == 2, "material selected again");
        host.focused = false;
        presenter.tick();
        check(host.inventory.selected == 5, "inactive window restores slot");
        check(host.hasLog("[Nocturne] scaffold state=paused:inactive"), "inactive state log");
        check("paused-inactive".equals(host.lastRuntime("scaffold")),
                "inactive runtime token");

        host.focused = true;
        host.inventory.put(2, 2, true, "tile.stone");
        presenter.tick();
        check(host.placeCalls == 3, "refocus places again");
        check(host.inventory.selected == 2, "selected material after refocus");
        int beforeScreen = host.placeCalls;
        host.screenOpen = true;
        presenter.tick();
        check(host.inventory.selected == 5, "screen pause restores slot");
        check(host.hasLog("[Nocturne] scaffold state=paused:screen"), "screen state log");
        check("paused-screen".equals(host.lastRuntime("scaffold")), "screen runtime token");
        check(host.placeCalls == beforeScreen, "screen pause does not place");
        presenter.tick();
        check(host.placeCalls == beforeScreen, "repeat screen pause stays paused");
        check("paused-screen".equals(host.lastRuntime("scaffold")),
                "repeat screen pause token unchanged");
    }

    private static void worldSwitchLeaveAndSingleplayer() {
        FakeHost host = new FakeHost();
        host.settings.scaffold = true;
        host.settings.delay = 0;
        host.inventory.selected = 4;
        host.inventory.put(0, 5, true, "tile.stone");
        ScaffoldPresenter presenter = new ScaffoldPresenter(host);

        presenter.tick();
        check(host.placeCalls == 1, "first world placed");
        check(host.hasLog("[Nocturne] scaffold place x=0 y=9 z=1 slot=0 before=5 after=4 ok=true placed=1"),
                "first world placed count");
        check(host.countLogs("scaffold world changed") == 1, "initial world change log");

        host.level = new Object();
        presenter.tick();
        check(host.countLogs("scaffold world changed") == 2, "new world change log");
        check(host.placeCalls == 2, "new world places");
        check(host.countLogs("placed=1") == 2, "new world resets placed count");
        check(host.inventory.selected == 0, "new world selects material again");

        host.singleplayer = false;
        presenter.tick();
        check(host.inventory.selected == 4, "unsupported restores previous slot");
        check(host.hasLog("[Nocturne] scaffold state=unsupported"), "unsupported state log");
        check("null".equals(host.lastRuntime("scaffold")), "unsupported runtime token null");
        check(host.placeCalls == 2, "unsupported does not place");

        host.singleplayer = true;
        presenter.tick();
        check(host.countLogs("scaffold world changed") == 3,
                "unsupported clears last world");
        check(host.placeCalls == 3, "singleplayer resumes");

        host.level = null;
        presenter.tick();
        check(host.inventory.selected == 4, "leave world restores previous slot");
        check(host.hasLog("[Nocturne] scaffold state=idle"), "leave world idle log");
        check("idle".equals(host.lastRuntime("scaffold")), "leave world idle token");
        check(host.placeCalls == 3, "leave world does not place");
    }

    private static void directionsAndTargetValidation() {
        int[] yaws = {0, 90, 180, 270};
        int[] faces = {
                ScaffoldCapabilities.Placement.FACE_SOUTH,
                ScaffoldCapabilities.Placement.FACE_WEST,
                ScaffoldCapabilities.Placement.FACE_NORTH,
                ScaffoldCapabilities.Placement.FACE_EAST
        };
        int[][] offsets = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
        for (int i = 0; i < yaws.length; i++) {
            FakeHost host = new FakeHost();
            host.settings.scaffold = true;
            host.settings.delay = 0;
            host.player.yaw = yaws[i];
            host.inventory.selected = 4;
            host.inventory.put(0, 5, true, "tile.stone");
            ScaffoldPresenter presenter = new ScaffoldPresenter(host);
            presenter.tick();
            check(host.placeCalls == 1, "direction " + yaws[i] + " places");
            check(host.lastFace == faces[i], "direction " + yaws[i] + " face");
            check(host.lastSupportX == 0 && host.lastSupportY == 9
                    && host.lastSupportZ == 0, "direction " + yaws[i] + " support");
            double expectedHitX = 0.5 + offsets[i][0] * 0.5;
            double expectedHitZ = 0.5 + offsets[i][1] * 0.5;
            check(host.lastHitX == expectedHitX && host.lastHitY == 9.5
                    && host.lastHitZ == expectedHitZ, "direction " + yaws[i] + " hit");
            check(host.hasLog("[Nocturne] scaffold place x=" + offsets[i][0]
                    + " y=9 z=" + offsets[i][1]
                    + " slot=0 before=5 after=4 ok=true placed=1"),
                    "direction " + yaws[i] + " placement log");
        }

        FakeHost occupied = new FakeHost();
        occupied.settings.scaffold = true;
        occupied.settings.delay = 0;
        occupied.targetAir = false;
        occupied.inventory.put(0, 5, true, "tile.stone");
        ScaffoldPresenter occupiedPresenter = new ScaffoldPresenter(occupied);
        occupiedPresenter.tick();
        check(occupied.placeCalls == 0, "occupied target does not place");
        check(occupied.hasLog("[Nocturne] scaffold state=active"), "occupied still active");
        check("active".equals(occupied.lastRuntime("scaffold")), "occupied active token");

        FakeHost missingSupport = new FakeHost();
        missingSupport.settings.scaffold = true;
        missingSupport.settings.delay = 0;
        missingSupport.supportAir = true;
        missingSupport.inventory.put(0, 5, true, "tile.stone");
        ScaffoldPresenter missingPresenter = new ScaffoldPresenter(missingSupport);
        missingPresenter.tick();
        check(missingSupport.placeCalls == 0, "missing support does not place");
        check("active".equals(missingSupport.lastRuntime("scaffold")),
                "missing support active token");

        FakeHost nullWorld = new FakeHost();
        nullWorld.settings.scaffold = true;
        nullWorld.level = null;
        nullWorld.inventory.put(0, 5, true, "tile.stone");
        ScaffoldPresenter nullPresenter = new ScaffoldPresenter(nullWorld);
        nullPresenter.tick();
        check(nullWorld.placeCalls == 0, "null world does not place");
        check(nullWorld.hasLog("[Nocturne] scaffold state=idle"), "null world idle");
        check("idle".equals(nullWorld.lastRuntime("scaffold")), "null world idle token");
    }

    private static void delayConfig() {
        FakeHost host = new FakeHost();
        host.settings.scaffold = true;
        host.settings.delay = 0;
        host.inventory.put(0, 5, true, "tile.stone");
        ScaffoldPresenter presenter = new ScaffoldPresenter(host);
        presenter.tick();
        check(host.placeCalls == 1, "zero delay first place");
        presenter.tick();
        check(host.placeCalls == 2, "zero delay immediate second place");
        check(host.countLogs("placed=2") == 1, "zero delay placed count increments");
        check(host.settings.numbers.contains("scaffoldDelay"), "settings delay read");

        FakeHost slow = new FakeHost();
        slow.settings.scaffold = true;
        slow.settings.delay = 100;
        slow.inventory.put(0, 5, true, "tile.stone");
        ScaffoldPresenter slowPresenter = new ScaffoldPresenter(slow);
        slowPresenter.tick();
        check(slow.placeCalls == 1, "configured delay first place");
        slowPresenter.tick();
        check(slow.placeCalls == 1, "configured delay blocks immediate second place");
        check(slow.hasLog("[Nocturne] scaffold state=active"), "active state while delayed");
    }

    private static void runtimeTokenAndLogDeduplication() {
        FakeHost host = new FakeHost();
        host.settings.scaffold = true;
        host.settings.delay = 100;
        host.inventory.put(0, 3, true, "tile.stone");
        ScaffoldPresenter presenter = new ScaffoldPresenter(host);
        presenter.tick();
        presenter.tick();
        check("active".equals(host.lastRuntime("scaffold")), "active token");
        check(host.runtimeCount("scaffold") == 1, "dedup active runtime token");
        check(host.countLogs("scaffold state=active") == 1, "dedup active state log");

        host.screenOpen = true;
        presenter.tick();
        presenter.tick();
        check("paused-screen".equals(host.lastRuntime("scaffold")),
                "paused-screen token");
        check(host.runtimeCount("scaffold") == 2, "dedup paused runtime token");

        host.settings.scaffold = false;
        presenter.tick();
        presenter.tick();
        check("null".equals(host.lastRuntime("scaffold")), "disabled null token");
        check(host.runtimeCount("scaffold") == 3, "dedup disabled runtime token");
        check(host.countLogs("scaffold enabled=false") == 1, "single enabled log");
    }
}
