package nocturne;

import java.util.ArrayList;
import java.util.List;
import nocturne.player.InvManager;
import nocturne.player.Stealer;

/** Pure Java 8 fake-host checks for shared StealerPresenter parity with Forge flags. */
public final class StealerInvManagerPresenterTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class FakeSettings implements StealerCapabilities.SettingsView {
        boolean stealer = true;

        @Override
        public boolean flag(String id, boolean fallback) {
            if ("stealer".equals(id)) {
                return stealer;
            }
            return fallback;
        }
    }

    private static final class FakeContainer implements StealerCapabilities.ContainerView {
        int size = 9;
        int rows = 3;
        String title = "Chest";
        String titleKey = "container.chest";
        int identity = 12345;
        int windowId = 7;
        final StealerCapabilities.ItemView[] slots =
                new StealerCapabilities.ItemView[36];

        FakeContainer() {
            for (int i = 0; i < slots.length; i++) {
                slots[i] = new StealerCapabilities.ItemView(true, 0, 0, "", false, null,
                        false, false, "other");
            }
        }

        void put(int index, StealerCapabilities.ItemView view) {
            slots[index] = view;
        }

        @Override
        public int size() {
            return size;
        }

        @Override
        public int rows() {
            return rows;
        }

        @Override
        public String title() {
            return title;
        }

        @Override
        public String titleKey() {
            return titleKey;
        }

        @Override
        public int identity() {
            return identity;
        }

        @Override
        public int windowId() {
            return windowId;
        }

        @Override
        public StealerCapabilities.ItemView slot(int index) {
            return index < 0 || index >= size || index >= slots.length
                    ? new StealerCapabilities.ItemView(true, 0, 0, "", false, null,
                            false, false, "other")
                    : slots[index];
        }

        @Override
        public void take(int slot) {
        }
    }

    private static final class FakeBridge implements StealerCapabilities.RuntimeBridge {
        long generation = 1;
        boolean pending;
        boolean takeResult = true;
        boolean closeResult = true;
        final List<Integer> takes = new ArrayList<Integer>();
        int closes;
        final List<String> states = new ArrayList<String>();

        @Override
        public long generation() {
            return generation;
        }

        @Override
        public boolean pendingConfirmation() {
            return pending;
        }

        @Override
        public boolean take(int slot, long expectedGeneration) {
            takes.add(slot);
            return takeResult;
        }

        @Override
        public boolean close(long expectedGeneration) {
            closes++;
            return closeResult;
        }

        @Override
        public void state(String token) {
            states.add(String.valueOf(token));
        }

        String lastState() {
            return states.isEmpty() ? null : states.get(states.size() - 1);
        }
    }

    private static final class FakeHost implements StealerCapabilities.Context,
            StealerCapabilities.PlayerView, StealerCapabilities.InventoryView,
            StealerCapabilities.ScreenView, StealerCapabilities.WorldView,
            StealerCapabilities.RuntimeReporter, StealerCapabilities.Log {
        final FakeSettings settings = new FakeSettings();
        final FakeContainer container = new FakeContainer();
        final FakeBridge bridge = new FakeBridge();
        final StealerCapabilities.ItemView[] inventory =
                new StealerCapabilities.ItemView[SLOTS];
        final List<String> logs = new ArrayList<String>();
        boolean chest = true;
        boolean controller = true;
        boolean playerPresent = true;
        boolean singleplayer = true;
        int closeCalls;

        FakeHost() {
            for (int i = 0; i < inventory.length; i++) {
                inventory[i] = new StealerCapabilities.ItemView(true, 0, 0, "", false, null,
                        false, false, "other");
            }
        }

        @Override
        public StealerCapabilities.SettingsView settings() {
            return settings;
        }

        @Override
        public StealerCapabilities.PlayerView player() {
            return this;
        }

        @Override
        public StealerCapabilities.InventoryView inventory() {
            return this;
        }

        @Override
        public StealerCapabilities.ScreenView screen() {
            return this;
        }

        @Override
        public StealerCapabilities.WorldView world() {
            return this;
        }

        @Override
        public StealerCapabilities.RuntimeReporter runtime() {
            return this;
        }

        @Override
        public StealerCapabilities.Log log() {
            return this;
        }

        @Override
        public boolean present() {
            return playerPresent;
        }

        @Override
        public StealerCapabilities.ItemView slot(int index) {
            return index < 0 || index >= inventory.length ? inventory[0] : inventory[index];
        }

        @Override
        public boolean singleplayer() {
            return singleplayer;
        }

        @Override
        public boolean chestScreen() {
            return chest;
        }

        @Override
        public boolean controllerAvailable() {
            return controller;
        }

        @Override
        public StealerCapabilities.ContainerView container() {
            return container;
        }

        @Override
        public void close() {
            closeCalls++;
        }

        @Override
        public void runtime(String id, String token) {
        }

        @Override
        public void info(String message) {
            logs.add(message);
        }

        boolean hasLog(String fragment) {
            for (String line : logs) {
                if (line.contains(fragment)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static void main(String[] args) throws Exception {
        explicitFoodFlagTakesPotato();
        explicitPotionFlagTakesWeirdDrink();
        explicitGearKindTakesModdedSword();
        customTitleRejected();
        writeRejectionStopsTake();
        closeAfterNoEligible();
        explicitOtherDoesNotFallbackNames();
        canonicalFoodNameFallback();
        legacyConstructorFallbackStillWorks();
        invManagerPresenterPlanMoveAndRuntime();
        invManagerCleanAndFaultReset();
        System.out.println("StealerInvManagerPresenterTest passed: " + checks + " checks");
    }

    private static StealerPresenter presenter(FakeHost host) {
        return new StealerPresenter(host, host.bridge);
    }

    private static void openAndWait(StealerPresenter presenter) throws Exception {
        presenter.tick();
        Thread.sleep(160L);
        presenter.tick();
    }

    private static void explicitFoodFlagTakesPotato() throws Exception {
        FakeHost host = new FakeHost();
        host.container.put(0, new StealerCapabilities.ItemView(false, 1, 64,
                "potato", false, "potato:0", true, false, "other", true));
        StealerPresenter presenter = presenter(host);
        openAndWait(presenter);
        check(host.bridge.takes.size() == 1 && host.bridge.takes.get(0) == 0,
                "explicit food flag takes potato");
        check(host.hasLog("stealer menu open rows=3 title=Chest"),
                "title key logged");
        check(host.hasLog("stealer take slot=0 item=potato name=potato count=1 window=7"),
                "take log");
        check("active".equals(host.bridge.lastState()), "active runtime state");
    }

    private static void explicitPotionFlagTakesWeirdDrink() throws Exception {
        FakeHost host = new FakeHost();
        host.container.put(0, new StealerCapabilities.ItemView(false, 1, 1,
                "weird_drink", false, "weird_drink:0", false, true, "other", true));
        StealerPresenter presenter = presenter(host);
        openAndWait(presenter);
        check(host.bridge.takes.size() == 1 && host.bridge.takes.get(0) == 0,
                "explicit potion flag takes weird drink");
    }

    private static void explicitGearKindTakesModdedSword() throws Exception {
        FakeHost host = new FakeHost();
        host.container.put(0, new StealerCapabilities.ItemView(false, 1, 1,
                "custom_tool", false, "custom_tool:0", false, false, "sword", true));
        StealerPresenter presenter = presenter(host);
        openAndWait(presenter);
        check(host.bridge.takes.size() == 1 && host.bridge.takes.get(0) == 0,
                "explicit gear kind takes modded sword");
    }

    private static void customTitleRejected() throws Exception {
        FakeHost host = new FakeHost();
        host.container.title = "Custom Chest";
        host.container.titleKey = "custom.chest";
        host.container.put(0, new StealerCapabilities.ItemView(false, 1, 1,
                "diamond_sword", false, "diamond_sword:0", false, false, "sword", true));
        StealerPresenter presenter = presenter(host);
        openAndWait(presenter);
        check(host.bridge.takes.isEmpty(), "custom title rejected");
        check(!host.hasLog("stealer menu open"), "custom title does not open menu");
        check("idle".equals(host.bridge.lastState()), "custom title stays idle");
    }

    private static void writeRejectionStopsTake() throws Exception {
        FakeHost host = new FakeHost();
        host.bridge.takeResult = false;
        host.container.put(0, new StealerCapabilities.ItemView(false, 1, 64,
                "apple", false, "apple:0", true, false, "other", true));
        StealerPresenter presenter = presenter(host);
        openAndWait(presenter);
        check(host.bridge.takes.size() == 1, "take submitted");
        check(host.hasLog("stealer stop reason=write_rejected slot=0"),
                "write rejection log");
    }

    private static void closeAfterNoEligible() throws Exception {
        FakeHost host = new FakeHost();
        StealerPresenter presenter = presenter(host);
        presenter.tick();
        Thread.sleep(160L);
        presenter.tick();
        Thread.sleep(120L);
        presenter.tick();
        check(host.bridge.closes == 1, "close submitted after no eligible");
        check(host.hasLog("stealer close reason=no_eligible chestCount=0 invCount=0"),
                "close log");
        check(Stealer.Action.CLOSE != null, "model action sanity");
    }

    private static void explicitOtherDoesNotFallbackNames() throws Exception {
        FakeHost host = new FakeHost();
        host.container.put(0, new StealerCapabilities.ItemView(false, 1, 1,
                "diamond_sword", false, "diamond_sword:0", false, false, "other", true));
        StealerPresenter presenter = presenter(host);
        openAndWait(presenter);
        check(host.bridge.takes.isEmpty(), "explicit other gear does not fallback name");
        FakeHost foodHost = new FakeHost();
        foodHost.container.put(0, new StealerCapabilities.ItemView(false, 1, 64,
                "apple", false, "apple:0", false, false, "other", true));
        StealerPresenter foodPresenter = presenter(foodHost);
        openAndWait(foodPresenter);
        check(foodHost.bridge.takes.isEmpty(), "explicit false food does not fallback name");
    }

    private static void canonicalFoodNameFallback() throws Exception {
        check(StealerPresenter.foodOrPotion("potato"), "canonical potato is food");
        check(StealerPresenter.foodOrPotion("baked_potato"),
                "canonical baked potato is food");
        check(StealerPresenter.foodOrPotion("pumpkin_pie"),
                "canonical pumpkin pie is food");
        check(StealerPresenter.foodOrPotion("beetroot_soup"),
                "canonical beetroot soup is food");
        FakeHost host = new FakeHost();
        host.container.put(0, new StealerCapabilities.ItemView(false, 1, 64,
                "baked_potato", false, "baked_potato:0"));
        StealerPresenter presenter = presenter(host);
        openAndWait(presenter);
        check(host.bridge.takes.size() == 1 && host.bridge.takes.get(0) == 0,
                "canonical baked potato fallback take");
        InvManagerCapabilities.SlotView pie = new InvManagerCapabilities.SlotView(
                false, 1, 64, "pumpkin_pie", 0, false);
        check(InvManagerPresenter.category(pie, "pumpkin_pie") == 1,
                "canonical pumpkin pie classified as food");
    }

    private static void legacyConstructorFallbackStillWorks() throws Exception {
        FakeHost host = new FakeHost();
        host.container.put(0, new StealerCapabilities.ItemView(false, 1, 64,
                "apple", false, "apple:0"));
        StealerPresenter presenter = presenter(host);
        openAndWait(presenter);
        check(host.bridge.takes.size() == 1 && host.bridge.takes.get(0) == 0,
                "legacy constructor name fallback takes apple");
    }

    private static final class FakeInvSettings implements InvManagerCapabilities.SettingsView {
        boolean invManager = true;
        int delay = 0;
        final List<String> numbers = new ArrayList<String>();

        @Override
        public boolean flag(String id, boolean fallback) {
            if ("invManager".equals(id)) {
                return invManager;
            }
            return fallback;
        }

        @Override
        public int number(String id, int fallback) {
            numbers.add(id);
            if ("invManagerDelay".equals(id)) {
                return delay;
            }
            return fallback;
        }
    }

    private static final class InvClick {
        final int slot;
        final int button;
        final int mode;
        final InvManager.Stack[] expected;

        InvClick(int slot, int button, int mode, InvManager.Stack[] expected) {
            this.slot = slot;
            this.button = button;
            this.mode = mode;
            this.expected = expected;
        }
    }

    private static final class FakeInvBridge implements InvManagerCapabilities.RuntimeBridge {
        long generation = 1;
        boolean pending;
        boolean clickResult = true;
        final List<InvClick> clicks = new ArrayList<InvClick>();
        final List<String> states = new ArrayList<String>();

        @Override
        public long generation() {
            return generation;
        }

        @Override
        public boolean pendingConfirmation() {
            return pending;
        }

        @Override
        public boolean click(int slot, int button, int mode, long expectedGeneration) {
            clicks.add(new InvClick(slot, button, mode, null));
            return clickResult;
        }

        @Override
        public boolean click(int slot, int button, int mode, long expectedGeneration,
                InvManager.Stack[] expectedPlayer) {
            clicks.add(new InvClick(slot, button, mode, expectedPlayer));
            return clickResult;
        }

        @Override
        public void state(String token) {
            states.add(String.valueOf(token));
        }

        String lastState() {
            return states.isEmpty() ? null : states.get(states.size() - 1);
        }
    }

    private static final class FakeInvMenu implements InvManagerCapabilities.MenuView {
        final InvManagerCapabilities.SlotView[] slots =
                new InvManagerCapabilities.SlotView[36];
        final List<Integer> requested = new ArrayList<Integer>();

        FakeInvMenu() {
            for (int i = 0; i < slots.length; i++) {
                slots[i] = new InvManagerCapabilities.SlotView(true, 0, 1, "", 0, false,
                        false, false, "other", true);
            }
        }

        void put(int logical, String name, int count, int maxStack, boolean block,
                boolean food, boolean potion, String gearKind) {
            slots[logical] = new InvManagerCapabilities.SlotView(false, count, maxStack,
                    name, 0, block, food, potion, gearKind, true);
        }

        @Override
        public int windowId() {
            return 12;
        }

        @Override
        public InvManagerCapabilities.SlotView slot(int menuSlot) {
            requested.add(menuSlot);
            int logical = menuSlot >= 36 && menuSlot <= 44 ? menuSlot - 36 : menuSlot;
            return logical < 0 || logical >= slots.length ? slots[0] : slots[logical];
        }

        @Override
        public void click(int slot, int button, int mode) {
        }

        int total() {
            int total = 0;
            for (InvManagerCapabilities.SlotView slot : slots) {
                if (slot != null && !slot.empty) {
                    total += slot.count;
                }
            }
            return total;
        }
    }

    private static final class FakeInvHost implements InvManagerCapabilities.Context,
            InvManagerCapabilities.PlayerView, InvManagerCapabilities.InventoryView,
            InvManagerCapabilities.ScreenView, InvManagerCapabilities.WorldView,
            InvManagerCapabilities.RuntimeReporter, InvManagerCapabilities.Log {
        final FakeInvSettings settings = new FakeInvSettings();
        final FakeInvMenu menu = new FakeInvMenu();
        final FakeInvBridge bridge = new FakeInvBridge();
        final List<String> logs = new ArrayList<String>();
        boolean inventoryScreen = true;
        boolean controller = true;
        boolean playerPresent = true;
        boolean singleplayer = true;
        final Object screenObject = new Object();

        @Override
        public InvManagerCapabilities.SettingsView settings() {
            return settings;
        }

        @Override
        public InvManagerCapabilities.PlayerView player() {
            return this;
        }

        @Override
        public InvManagerCapabilities.InventoryView inventory() {
            return this;
        }

        @Override
        public InvManagerCapabilities.ScreenView screen() {
            return this;
        }

        @Override
        public InvManagerCapabilities.WorldView world() {
            return this;
        }

        @Override
        public InvManagerCapabilities.RuntimeReporter runtime() {
            return this;
        }

        @Override
        public InvManagerCapabilities.Log log() {
            return this;
        }

        @Override
        public boolean present() {
            return playerPresent;
        }

        @Override
        public int count() {
            return menu.total();
        }

        @Override
        public boolean inventoryScreen() {
            return inventoryScreen;
        }

        @Override
        public boolean controllerAvailable() {
            return controller;
        }

        @Override
        public Object screenObject() {
            return screenObject;
        }

        @Override
        public InvManagerCapabilities.MenuView menu() {
            return inventoryScreen ? menu : null;
        }

        @Override
        public boolean singleplayer() {
            return singleplayer;
        }

        @Override
        public void runtime(String id, String token) {
        }

        @Override
        public void info(String message) {
            logs.add(message);
        }

        boolean hasLog(String fragment) {
            for (String line : logs) {
                if (line.contains(fragment)) {
                    return true;
                }
            }
            return false;
        }

        int countLog(String fragment) {
            int count = 0;
            for (String line : logs) {
                if (line.contains(fragment)) {
                    count++;
                }
            }
            return count;
        }
    }

    private static FakeInvHost sampleInvHost() {
        FakeInvHost host = new FakeInvHost();
        host.menu.put(0, "dirt", 5, 64, true, false, false, "other");
        host.menu.put(9, "dirt", 10, 64, true, false, false, "other");
        host.menu.put(10, "diamond", 5, 64, false, false, false, "other");
        host.menu.put(11, "dirt", 10, 64, true, false, false, "other");
        host.menu.put(12, "stone", 3, 64, true, false, false, "other");
        return host;
    }

    private static void invManagerPresenterPlanMoveAndRuntime() {
        FakeInvHost host = sampleInvHost();
        InvManagerPresenter presenter = new InvManagerPresenter(host, host.bridge);
        presenter.tick();
        check(host.settings.numbers.contains("invManagerDelay"), "delay config queried");
        check(host.menu.requested.contains(36), "menu requests hotbar slot 36 for logical 0");
        check(host.menu.requested.contains(44), "menu requests hotbar slot 44 for logical 8");
        check(host.menu.requested.contains(9), "menu requests main slot 9");
        check(host.menu.requested.contains(35), "menu requests main slot 35");
        check(!host.menu.requested.contains(0), "menu does not request menu slot 0 for hotbar");
        check(host.hasLog("invmanager menu open invCount=33"), "invmanager menu open log");
        check(host.hasLog("invmanager before slot=9 item=dirt:0 count=10"), "before snapshot log");
        check(host.hasLog("invmanager plan moves=3 clicks=7 invCount=33"), "plan log");
        check("active".equals(host.bridge.lastState()), "invmanager active state");
        presenter.tick();
        check(!host.bridge.clicks.isEmpty(), "move clicks submitted");
        InvClick first = host.bridge.clicks.get(0);
        check(first.expected != null && first.expected.length == 36,
                "expectedPlayer passed to bridge click");
        check(host.hasLog("invmanager move index=1/3"), "move log");
        presenter.tick();
        presenter.tick();
        check(host.hasLog("invmanager sorted moves=3 clicks=7 invCount=33"), "sorted log");
        check(host.bridge.clicks.size() == 7, "all plan clicks submitted");
        host.settings.invManager = false;
        presenter.tick();
        check(host.hasLog("invmanager enabled=false"), "disable log");
        check(host.hasLog("invmanager stop reason=disabled"), "disable stop log");
        check("null".equals(host.bridge.lastState()), "disabled runtime null");
    }

    private static void invManagerCleanAndFaultReset() {
        FakeInvHost empty = new FakeInvHost();
        InvManagerPresenter emptyPresenter = new InvManagerPresenter(empty, empty.bridge);
        emptyPresenter.tick();
        check(empty.hasLog("invmanager clean invCount=0"), "clean log");
        check(empty.bridge.clicks.isEmpty(), "clean submits no clicks");

        FakeInvHost reject = sampleInvHost();
        InvManagerPresenter presenter = new InvManagerPresenter(reject, reject.bridge);
        presenter.tick();
        reject.bridge.clickResult = false;
        presenter.tick();
        check(reject.hasLog("invmanager stop reason=write_rejected"), "write rejected log");
        int menus = reject.countLog("invmanager menu open");
        presenter.resetAfterFault();
        reject.bridge.clickResult = true;
        presenter.tick();
        check(reject.countLog("invmanager menu open") == menus + 1,
                "fault reset reopens menu on next tick");
    }
}
