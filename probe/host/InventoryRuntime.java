package nocturne;

import nocturne.player.InvManager;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Shared inventory/window runtime for Forge 1.8.9 and Fabric 1.21.1.
 * Pure Java 8; no Minecraft/Forge/Fabric types and no Settings import.
 *
 * Owns:
 * - window observations and monotonically increasing window generations;
 * - single-writer ownership per window/tick (Stealer priority over InvManager);
 * - confirmed player/container snapshot for HUD and module views;
 * - unified module states/tokens and isolated RuntimeException faults.
 */
public final class InventoryRuntime {
    public static final int CONFIRM_TIMEOUT_TICKS = 4;
    private static final int DELTA_WAIT = 0;
    private static final int DELTA_MATCH = 1;
    private static final int DELTA_MISMATCH = 2;

    public enum Owner {
        STEALER("stealer", 0, Module.STEALER),
        INV_MANAGER("invManager", 1, Module.INV_MANAGER);

        public final String id;
        public final int priority;
        public final Module module;

        Owner(String id, int priority, Module module) {
            this.id = id;
            this.priority = priority;
            this.module = module;
        }
    }

    public enum Module {
        STEALER("stealer"),
        INV_MANAGER("invManager"),
        HUD_INVENTORY("hudInventory");

        public final String id;

        Module(String id) {
            this.id = id;
        }
    }

    public enum ModuleState {
        OFF(null),
        IDLE("idle"),
        ACTIVE("active"),
        NO_MATERIAL("no-material"),
        /** Explicit fault token so GUI/Settings never collapse a fault into idle/empty. */
        FAULT("module-failed");

        public final String token;

        ModuleState(String token) {
            this.token = token;
        }
    }

    public enum WriteAction {
        TAKE(InventoryCapabilities.Write.TAKE),
        CLICK(InventoryCapabilities.Write.CLICK),
        CLOSE(InventoryCapabilities.Write.CLOSE);

        public final String id;

        WriteAction(String id) {
            this.id = id;
        }
    }

    public enum WriteResult {
        ACCEPTED,
        REJECTED_GENERATION,
        REJECTED_WINDOW,
        REJECTED_OWNER,
        REJECTED_SNAPSHOT,
        REJECTED_STATE
    }

    private static final class ExpectedSlot {
        final boolean empty;
        final int count;
        final int maxStack;
        final String name;
        final String key;
        final int damage;

        ExpectedSlot(boolean empty, int count, int maxStack, String name, String key,
                int damage) {
            this.empty = empty;
            this.count = empty ? 0 : count;
            this.maxStack = Math.max(1, maxStack);
            this.name = name == null ? "" : name;
            this.key = key == null ? "" : key;
            this.damage = damage;
        }

        static ExpectedSlot of(InventoryCapabilities.Item item) {
            if (item == null || item.empty) {
                return new ExpectedSlot(true, 0, 1, "", "", 0);
            }
            return new ExpectedSlot(false, item.count, item.maxStack, item.name, item.key,
                    item.damage);
        }

        static ExpectedSlot[] fromItems(InventoryCapabilities.Item[] source) {
            if (source == null) {
                return null;
            }
            ExpectedSlot[] result = new ExpectedSlot[source.length];
            for (int i = 0; i < result.length; i++) {
                result[i] = of(source[i]);
            }
            return result;
        }

        static ExpectedSlot[] fromInvManager(InvManager.Stack[] expected) {
            if (expected == null) {
                return null;
            }
            ExpectedSlot[] result = new ExpectedSlot[InventoryCapabilities.Observation.PLAYER_SLOTS];
            for (int i = 0; i < result.length; i++) {
                InvManager.Stack stack = i < expected.length ? expected[i] : null;
                if (stack == null || stack.isEmpty()) {
                    result[i] = new ExpectedSlot(true, 0, 1, "", "", 0);
                    continue;
                }
                int colon = stack.key.lastIndexOf(':');
                String name = colon >= 0 ? stack.key.substring(0, colon) : stack.key;
                int damage = 0;
                if (colon >= 0 && colon + 1 < stack.key.length()) {
                    try {
                        damage = Integer.parseInt(stack.key.substring(colon + 1));
                    } catch (NumberFormatException ignored) {
                        damage = 0;
                    }
                }
                result[i] = new ExpectedSlot(false, stack.count, stack.maxStack,
                        name, name, damage);
            }
            return result;
        }

        boolean matches(InventoryCapabilities.Item item) {
            InventoryCapabilities.Item actual = item == null
                    ? InventoryCapabilities.Item.EMPTY : item;
            if (empty || actual.empty) {
                return empty == actual.empty;
            }
            return count == actual.count
                    && maxStack == actual.maxStack
                    && name.equals(actual.name)
                    && key.equals(actual.key)
                    && damage == actual.damage;
        }
    }

    private static final class PendingWrite {
        final Owner owner;
        final WriteAction action;
        final int slot;
        final int button;
        final int mode;
        final long generation;
        final int windowId;
        final String identity;
        final long snapshotVersion;
        final long observationTick;

        PendingWrite(Owner owner, WriteAction action, int slot, int button, int mode,
                long generation, int windowId, String identity, long snapshotVersion,
                long observationTick) {
            this.owner = owner;
            this.action = action;
            this.slot = slot;
            this.button = button;
            this.mode = mode;
            this.generation = generation;
            this.windowId = windowId;
            this.identity = identity;
            this.snapshotVersion = snapshotVersion;
            this.observationTick = observationTick;
        }
    }

    private final InventoryCapabilities.Source source;
    private final InventoryCapabilities.Sink sink;

    private long generation;
    private long observationTick;
    private long confirmedVersion;
    private boolean inWorld;
    private boolean playerPresent;
    private boolean singleplayer;
    private boolean focused;
    private long worldToken;
    private String worldId = "";
    private boolean worldSeen;

    private InventoryCapabilities.Item[] observedPlayer = InventoryCapabilities.emptyPlayerSlots();
    private InventoryCapabilities.Item[] confirmedPlayer = InventoryCapabilities.emptyPlayerSlots();
    private InventoryCapabilities.Window currentWindow;
    private String currentWindowKey = "";
    private InventoryCapabilities.Window confirmedWindow;
    private boolean confirmedAvailable;
    private boolean pendingConfirmation;
    private int pendingTicks;
    private Owner pendingOwner;
    private boolean pendingClose;
    private String pendingCloseWindowKey = "";
    private ExpectedSlot[] pendingExpectedPlayer;
    private ExpectedSlot[] pendingExpectedWindow;
    private boolean pendingTakeRelational;
    private InventoryCapabilities.Item pendingTakeItem;
    private int pendingTakeMoved;
    private boolean pendingExpectedInvalid;
    private ExpectedSlot[] submittedExpectedPlayer;
    private long confirmedWriteCount;
    private long writeSequence;
    private String lastWriteFailure;
    private String lastInvalidReason = "";

    private final List<PendingWrite> pendingWrites = new ArrayList<PendingWrite>();
    private Owner leaseOwner;
    private Owner tickWinner;
    private final Set<Owner> tickDeniedOwners = EnumSet.noneOf(Owner.class);
    private final Map<Module, Integer> deniedCounts = new EnumMap<Module, Integer>(Module.class);

    private final Map<Module, ModuleState> moduleStates =
            new EnumMap<Module, ModuleState>(Module.class);
    private final Map<Module, String> reportedTokens =
            new EnumMap<Module, String>(Module.class);
    private final Map<Module, String> faultReasons =
            new EnumMap<Module, String>(Module.class);
    private final Map<Module, Integer> faultCounts =
            new EnumMap<Module, Integer>(Module.class);
    private final Map<Module, Runnable> resets = new EnumMap<Module, Runnable>(Module.class);

    private final ConfirmedView confirmedView = new ConfirmedView();
    private final WindowView windowView = new WindowView();
    private String lastObservationFailure;

    public InventoryRuntime(InventoryCapabilities.Source source,
            InventoryCapabilities.Sink sink) {
        if (source == null) {
            throw new IllegalArgumentException("source");
        }
        this.source = source;
        this.sink = sink;
        for (Module module : Module.values()) {
            moduleStates.put(module, ModuleState.OFF);
            reportedTokens.put(module, null);
            faultCounts.put(module, 0);
            deniedCounts.put(module, 0);
        }
    }

    // ------------------------------------------------------------------
    // Observation / window generations
    // ------------------------------------------------------------------

    public void observe(InventoryCapabilities.Observation observation) {
        observationTick++;
        // Uncommitted writes expire with the tick; leases are released every tick.
        pendingWrites.clear();
        leaseOwner = null;
        tickWinner = null;
        tickDeniedOwners.clear();
        submittedExpectedPlayer = null;

        if (observation == null) {
            invalidateWindowInternal("null-observation");
            return;
        }
        lastObservationFailure = null;
        boolean wasInWorld = inWorld;
        long previousWorldToken = worldToken;
        String previousWorldId = worldId;
        boolean worldChanged = worldSeen
                && (observation.worldToken != previousWorldToken
                || !observation.worldId.equals(previousWorldId));

        this.playerPresent = observation.playerPresent;
        this.inWorld = observation.inWorld;
        this.singleplayer = observation.singleplayer;
        this.focused = observation.focused;
        this.worldToken = observation.worldToken;
        this.worldId = observation.worldId;
        InventoryCapabilities.Item[] playerSlots = observation.playerSlots;
        observedPlayer = playerSlots;

        if (!inWorld) {
            if (currentWindow != null) {
                invalidateWindowInternal("left-world");
            }
            confirmedPlayer = InventoryCapabilities.emptyPlayerSlots();
            confirmedWindow = null;
            confirmedAvailable = false;
            confirmedVersion++;
            clearPendingExpectation();
            worldSeen = false;
            clearWriteState();
            return;
        }
        if (!wasInWorld) {
            recoverFaults();
        }
        boolean worldInvalidatedWindow = false;
        if (worldChanged) {
            if (pendingConfirmation) {
                lastWriteFailure = "confirm-window-invalidated";
            }
            if (currentWindow != null) {
                generation++;
                currentWindow = null;
                currentWindowKey = "";
                confirmedWindow = null;
                lastInvalidReason = "world-changed";
                worldInvalidatedWindow = true;
            }
            clearWriteState();
            clearPendingExpectation();
            confirmedPlayer = InventoryCapabilities.emptyPlayerSlots();
            confirmedWindow = null;
            confirmedAvailable = false;
            confirmedVersion++;
            recoverFaults();
        }
        worldSeen = true;

        boolean environmentOk = singleplayer && focused;
        InventoryCapabilities.Window win = environmentOk && observation.window != null
                && observation.window.open() ? observation.window : null;

        // Pending write confirmation is validated before regular window transitions.
        if (pendingConfirmation) {
            if (!environmentOk) {
                handlePendingFailure("confirm-mismatch", null, playerSlots, true);
                return;
            }
            if (pendingClose) {
                handlePendingCloseObservation(win, playerSlots);
                return;
            }
            if (win == null || !windowKey(win).equals(currentWindowKey)) {
                handlePendingFailure("confirm-mismatch", win, playerSlots, true);
                return;
            }
            currentWindow = win;
            pendingTicks++;
            int delta = pendingDelta(win, playerSlots);
            if (delta == DELTA_MATCH) {
                confirmWrite(win, playerSlots);
                return;
            }
            if (delta == DELTA_MISMATCH) {
                handlePendingFailure("confirm-mismatch", win, playerSlots, true);
                return;
            }
            if (pendingTicks >= CONFIRM_TIMEOUT_TICKS) {
                handlePendingFailure("confirm-timeout", win, playerSlots, false);
                return;
            }
            // Unconfirmed write: HUD must not read the stale pre-write snapshot.
            confirmedAvailable = false;
            return;
        }

        if (win == null) {
            String reason = !environmentOk
                    ? (focused ? "not-singleplayer" : "focus-lost")
                    : "window-closed";
            if (currentWindow != null) {
                invalidateWindowInternal(reason);
            }
            // Host observation refreshes the player snapshot even without an open window.
            if (!confirmedAvailable || playerChanged(playerSlots)) {
                confirmedPlayer = playerSlots;
                confirmedWindow = null;
                confirmedAvailable = true;
                confirmedVersion++;
            }
            return;
        }

        String key = windowKey(win);
        if (currentWindow == null || !key.equals(currentWindowKey)) {
            // Opening a window or direct A -> B replacement always advances the generation.
            if (!worldInvalidatedWindow) {
                generation++;
            }
            currentWindow = win;
            currentWindowKey = key;
            clearWriteState();
            clearPendingExpectation();
            confirmedPlayer = playerSlots;
            confirmedWindow = win.writable() ? win : null;
            confirmedAvailable = true;
            confirmedVersion++;
            recoverFaults();
            return;
        }

        currentWindow = win;
        if (win.kind == InventoryCapabilities.WindowKind.OTHER) {
            clearPendingExpectation();
            if (!confirmedAvailable || playerChanged(playerSlots)) {
                confirmedPlayer = playerSlots;
                confirmedWindow = null;
                confirmedAvailable = true;
                confirmedVersion++;
            }
            return;
        }

        boolean playerChanged = playerChanged(playerSlots);
        boolean containerChanged = win.kind == InventoryCapabilities.WindowKind.CHEST
                && (confirmedWindow == null
                ? windowHasSlots(win) : containerChanged(confirmedWindow, win));
        if (playerChanged || containerChanged) {
            // External/manual slot mutation invalidates plans and queued writes immediately.
            generation++;
            currentWindowKey = key;
            clearWriteState();
            confirmedPlayer = playerSlots;
            confirmedWindow = win;
            confirmedAvailable = true;
            confirmedVersion++;
            lastInvalidReason = "manual-change";
            invalidatePlans(null);
            return;
        }

        if (!confirmedAvailable) {
            confirmedPlayer = playerSlots;
            confirmedWindow = win;
            confirmedAvailable = true;
            confirmedVersion++;
        }
    }

    private void confirmWrite(InventoryCapabilities.Window win,
            InventoryCapabilities.Item[] playerSlots) {
        Owner owner = pendingOwner;
        currentWindow = win;
        currentWindowKey = windowKey(win);
        confirmedPlayer = playerSlots;
        confirmedWindow = win;
        confirmedAvailable = true;
        confirmedVersion++;
        confirmedWriteCount++;
        writeSequence++;
        clearPendingExpectation();
        lastWriteFailure = null;
        invalidatePlans(owner == null ? null : owner.module);
    }

    private void handlePendingCloseObservation(InventoryCapabilities.Window win,
            InventoryCapabilities.Item[] playerSlots) {
        pendingTicks++;
        if (win == null) {
            if (pendingExpectedPlayer != null
                    && expectedPlayerMatches(playerSlots, pendingExpectedPlayer)) {
                generation++;
                currentWindow = null;
                currentWindowKey = "";
                clearWriteState();
                clearPendingExpectation();
                confirmedPlayer = playerSlots;
                confirmedWindow = null;
                confirmedAvailable = true;
                confirmedVersion++;
                confirmedWriteCount++;
                writeSequence++;
                lastWriteFailure = null;
                invalidatePlans(null);
            } else {
                handlePendingFailure("confirm-mismatch", null, playerSlots, true);
            }
            return;
        }
        String observedKey = windowKey(win);
        if (!observedKey.equals(pendingCloseWindowKey)) {
            handlePendingFailure("confirm-mismatch", win, playerSlots, true);
            return;
        }
        if (slotsChanged(confirmedPlayer, playerSlots)
                || confirmedWindow == null || slotsChanged(confirmedWindow.slots, win.slots)) {
            handlePendingFailure("confirm-mismatch", win, playerSlots, true);
            return;
        }
        if (pendingTicks >= CONFIRM_TIMEOUT_TICKS) {
            handlePendingFailure("confirm-timeout", win, playerSlots, false);
            return;
        }
        confirmedAvailable = false;
    }

    private void handlePendingFailure(String reason, InventoryCapabilities.Window win,
            InventoryCapabilities.Item[] playerSlots, boolean rebaselineVisible) {
        generation++;
        currentWindow = win;
        currentWindowKey = win == null ? "" : windowKey(win);
        clearWriteState();
        clearPendingExpectation();
        lastInvalidReason = reason;
        lastWriteFailure = reason;
        log("[Nocturne] inventory write " + reason);
        invalidatePlans(null);
        confirmedPlayer = playerSlots;
        confirmedWindow = win;
        confirmedAvailable = rebaselineVisible;
        confirmedVersion++;
    }

    private int pendingDelta(InventoryCapabilities.Window win,
            InventoryCapabilities.Item[] playerSlots) {
        if (pendingExpectedInvalid) {
            return DELTA_MISMATCH;
        }
        if (pendingTakeRelational) {
            if (pendingTakeItem == null || pendingTakeItem.empty || pendingTakeMoved <= 0
                    || pendingExpectedWindow == null || confirmedWindow == null) {
                return DELTA_MISMATCH;
            }
            int windowState = takeWindowState(win);
            int delta = takePlayerDelta(playerSlots);
            if (windowState == DELTA_MISMATCH || delta < 0) {
                return DELTA_MISMATCH;
            }
            if (windowState == DELTA_MATCH && delta == pendingTakeMoved) {
                return DELTA_MATCH;
            }
            return DELTA_WAIT;
        }
        if (pendingExpectedPlayer != null || pendingExpectedWindow != null) {
            int playerState = pendingExpectedPlayer == null ? DELTA_MATCH
                    : expectedArrayProgress(confirmedPlayer, pendingExpectedPlayer,
                            playerSlots);
            int windowState = pendingExpectedWindow == null ? DELTA_MATCH
                    : (confirmedWindow == null
                    ? DELTA_MISMATCH
                    : expectedArrayProgress(confirmedWindow.slots, pendingExpectedWindow,
                            win.slots));
            if (playerState == DELTA_MISMATCH || windowState == DELTA_MISMATCH) {
                return DELTA_MISMATCH;
            }
            if (playerState == DELTA_MATCH && windowState == DELTA_MATCH) {
                return DELTA_MATCH;
            }
            return DELTA_WAIT;
        }
        return DELTA_MISMATCH;
    }

    private static boolean expectedWindowMatches(InventoryCapabilities.Window win,
            ExpectedSlot[] expected) {
        if (win == null || expected == null || win.slots.length != expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (!expected[i].matches(win.slots[i])) {
                return false;
            }
        }
        return true;
    }

    private static boolean expectedPlayerMatches(InventoryCapabilities.Item[] playerSlots,
            ExpectedSlot[] expected) {
        if (playerSlots == null || expected == null
                || playerSlots.length != expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (!expected[i].matches(playerSlots[i])) {
                return false;
            }
        }
        return true;
    }

    private int takeWindowState(InventoryCapabilities.Window win) {
        if (expectedWindowMatches(win, pendingExpectedWindow)) {
            return DELTA_MATCH;
        }
        boolean baseline = confirmedWindow != null
                && confirmedWindow.slots.length == win.slots.length
                && !slotsChanged(confirmedWindow.slots, win.slots);
        return baseline ? DELTA_WAIT : DELTA_MISMATCH;
    }

    /**
     * Returns legal received amount (0..pendingTakeMoved) or -1 on wrong/illegal content.
     * Partial legal receipt returns an intermediate amount so observation waits for the
     * remaining prefix/final state before timeout.
     */
    private int takePlayerDelta(InventoryCapabilities.Item[] playerSlots) {
        int beforeTotal = 0;
        int afterTotal = 0;
        for (int i = 0; i < InventoryCapabilities.Observation.PLAYER_SLOTS; i++) {
            InventoryCapabilities.Item before = confirmedPlayer[i] == null
                    ? InventoryCapabilities.Item.EMPTY : confirmedPlayer[i];
            InventoryCapabilities.Item after = i < playerSlots.length && playerSlots[i] != null
                    ? playerSlots[i] : InventoryCapabilities.Item.EMPTY;
            if (isSameItem(before, pendingTakeItem)) {
                beforeTotal += before.count;
                if (after.empty || !isSameItem(after, pendingTakeItem)
                        || after.count < before.count
                        || after.count > Math.max(before.maxStack, pendingTakeItem.maxStack)) {
                    return -1;
                }
            } else if (before.empty) {
                if (!after.empty && (!isSameItem(after, pendingTakeItem)
                        || after.count > pendingTakeItem.maxStack)) {
                    return -1;
                }
            } else if (!before.sameContent(after)) {
                return -1;
            }
            if (isSameItem(after, pendingTakeItem)) {
                afterTotal += after.count;
            }
        }
        int delta = afterTotal - beforeTotal;
        if (delta < 0 || delta > pendingTakeMoved) {
            return -1;
        }
        return delta;
    }

    private static int expectedArrayProgress(InventoryCapabilities.Item[] baseline,
            ExpectedSlot[] expected, InventoryCapabilities.Item[] actual) {
        if (baseline == null || expected == null || actual == null
                || baseline.length != expected.length || actual.length != expected.length) {
            return DELTA_MISMATCH;
        }
        boolean allExpected = true;
        for (int i = 0; i < expected.length; i++) {
            InventoryCapabilities.Item before = baseline[i] == null
                    ? InventoryCapabilities.Item.EMPTY : baseline[i];
            InventoryCapabilities.Item after = actual[i] == null
                    ? InventoryCapabilities.Item.EMPTY : actual[i];
            ExpectedSlot target = expected[i];
            if (target.matches(after)) {
                continue;
            }
            allExpected = false;
            boolean slotExpectedChanged = !target.matches(before);
            if (!slotExpectedChanged) {
                return DELTA_MISMATCH;
            }
            if (ExpectedSlot.of(before).matches(after)) {
                continue;
            }
            if (after.empty) {
                // Cursor-held intermediate state during a multi-click move.
                continue;
            }
            return DELTA_MISMATCH;
        }
        return allExpected ? DELTA_MATCH : DELTA_WAIT;
    }

    private static boolean isSameItem(InventoryCapabilities.Item left,
            InventoryCapabilities.Item right) {
        return left != null && right != null && !left.empty && !right.empty
                && left.key.equals(right.key)
                && left.name.equals(right.name)
                && left.damage == right.damage
                && left.maxStack == right.maxStack;
    }

    private boolean playerChanged(InventoryCapabilities.Item[] playerSlots) {
        return slotsChanged(confirmedPlayer, playerSlots);
    }

    private static boolean containerChanged(InventoryCapabilities.Window previous,
            InventoryCapabilities.Window next) {
        if (previous.kind != next.kind || previous.size != next.size
                || previous.slots.length != next.slots.length) {
            return true;
        }
        return slotsChanged(previous.slots, next.slots);
    }

    private static boolean windowHasSlots(InventoryCapabilities.Window window) {
        return window.slots.length > 0;
    }

    private static boolean slotsChanged(InventoryCapabilities.Item[] left,
            InventoryCapabilities.Item[] right) {
        int length = Math.max(left == null ? 0 : left.length, right == null ? 0 : right.length);
        for (int i = 0; i < length; i++) {
            InventoryCapabilities.Item a = left != null && i < left.length && left[i] != null
                    ? left[i] : InventoryCapabilities.Item.EMPTY;
            InventoryCapabilities.Item b = right != null && i < right.length && right[i] != null
                    ? right[i] : InventoryCapabilities.Item.EMPTY;
            if (!a.sameContent(b)) {
                return true;
            }
        }
        return false;
    }

    private static String windowKey(InventoryCapabilities.Window window) {
        return window.kind.name() + "|" + window.identity + "|" + window.windowId;
    }

    private void invalidateWindowInternal(String reason) {
        if (currentWindow != null) {
            generation++;
            currentWindow = null;
            currentWindowKey = "";
            confirmedWindow = null;
            lastInvalidReason = reason == null ? "" : reason;
        }
        clearWriteState();
        clearPendingExpectation();
    }

    /** Explicit leave-world/recovery invalidation path used by hosts. */
    public void invalidateAll(String reason) {
        if (currentWindow != null) {
            generation++;
        }
        currentWindow = null;
        currentWindowKey = "";
        confirmedWindow = null;
        lastInvalidReason = reason == null ? "" : reason;
        clearWriteState();
        clearPendingExpectation();
        confirmedPlayer = InventoryCapabilities.emptyPlayerSlots();
        confirmedAvailable = false;
        confirmedVersion++;
        inWorld = false;
        playerPresent = false;
        singleplayer = false;
        focused = false;
        worldSeen = false;
        observedPlayer = InventoryCapabilities.emptyPlayerSlots();
    }

    public void observationFailed(RuntimeException error) {
        String reason = error == null ? "unknown"
                : error.getClass().getName() + ": " + String.valueOf(error.getMessage());
        if (!reason.equals(lastObservationFailure)) {
            lastObservationFailure = reason;
            log("[Nocturne] inventory observe failed: " + reason);
        }
        invalidateWindowInternal("observe-failed");
        confirmedAvailable = false;
        clearPendingExpectation();
    }

    private void clearWriteState() {
        pendingWrites.clear();
        leaseOwner = null;
        tickWinner = null;
    }

    private void clearPendingExpectation() {
        pendingConfirmation = false;
        pendingTicks = 0;
        pendingOwner = null;
        pendingClose = false;
        pendingCloseWindowKey = "";
        pendingExpectedPlayer = null;
        pendingExpectedWindow = null;
        pendingTakeRelational = false;
        pendingTakeItem = null;
        pendingTakeMoved = 0;
        pendingExpectedInvalid = false;
    }

    private void invalidatePlans(Module excludedOwnerModule) {
        for (Module module : new Module[] {Module.STEALER, Module.INV_MANAGER}) {
            if (module == excludedOwnerModule || moduleStates.get(module) == ModuleState.FAULT) {
                continue;
            }
            Runnable reset = resets.get(module);
            if (reset != null) {
                runReset(module, reset);
            }
        }
    }

    // ------------------------------------------------------------------
    // Single write ownership / commit
    // ------------------------------------------------------------------

    public WriteResult submit(Owner owner, WriteAction action, int slot, int button, int mode) {
        return submit(owner, generation, action, slot, button, mode);
    }

    public WriteResult submit(Owner owner, long expectedGeneration, WriteAction action,
            int slot, int button, int mode) {
        return submitInternal(owner, expectedGeneration, action, slot, button, mode, null);
    }

    public WriteResult submit(Owner owner, long expectedGeneration, WriteAction action,
            int slot, int button, int mode, InvManager.Stack[] expectedPlayer) {
        return submitInternal(owner, expectedGeneration, action, slot, button, mode,
                ExpectedSlot.fromInvManager(expectedPlayer));
    }

    public WriteResult submit(Owner owner, long expectedGeneration, WriteAction action,
            int slot, int button, int mode, InventoryCapabilities.Item[] expectedPlayer) {
        return submitInternal(owner, expectedGeneration, action, slot, button, mode,
                ExpectedSlot.fromItems(expectedPlayer));
    }

    private WriteResult submitInternal(Owner owner, long expectedGeneration,
            WriteAction action, int slot, int button, int mode,
            ExpectedSlot[] expectedPlayer) {
        if (owner == null || action == null) {
            return WriteResult.REJECTED_STATE;
        }
        if (moduleStates.get(owner.module) == ModuleState.FAULT) {
            return WriteResult.REJECTED_STATE;
        }
        if (currentWindow == null || !currentWindow.writable()) {
            return WriteResult.REJECTED_WINDOW;
        }
        if (expectedGeneration != generation) {
            return WriteResult.REJECTED_GENERATION;
        }
        if (pendingConfirmation) {
            return WriteResult.REJECTED_SNAPSHOT;
        }
        if (action == WriteAction.TAKE) {
            if (currentWindow.kind != InventoryCapabilities.WindowKind.CHEST
                    || slot < 0 || slot >= currentWindow.size) {
                return WriteResult.REJECTED_WINDOW;
            }
        } else if (action == WriteAction.CLICK) {
            if ((currentWindow.kind != InventoryCapabilities.WindowKind.INVENTORY
                    && currentWindow.kind != InventoryCapabilities.WindowKind.CHEST)
                    || slot < 0 || slot >= currentWindow.size) {
                return WriteResult.REJECTED_WINDOW;
            }
        } else if (action == WriteAction.CLOSE) {
            // Close is valid for any open writable window.
        } else {
            return WriteResult.REJECTED_WINDOW;
        }

        Owner pendingOwner = pendingWrites.isEmpty() ? null : pendingWrites.get(0).owner;
        if (pendingOwner != null && pendingOwner != owner) {
            if (pendingOwner.priority < owner.priority) {
                // Existing higher-priority owner (Stealer) wins.
                deniedTick(owner);
                return WriteResult.REJECTED_OWNER;
            }
            // Incoming higher-priority owner preempts lower-priority queued writes.
            deniedTick(pendingOwner);
            removeWrites(pendingOwner);
            if (tickWinner == pendingOwner) {
                tickWinner = null;
            }
            if (leaseOwner == pendingOwner) {
                leaseOwner = null;
            }
        }
        if (pendingWrites.isEmpty() && tickWinner != null && tickWinner != owner) {
            deniedTick(owner);
            return WriteResult.REJECTED_OWNER;
        }
        if (leaseOwner != null && leaseOwner != owner) {
            deniedTick(owner);
            return WriteResult.REJECTED_OWNER;
        }
        if (pendingWrites.isEmpty()) {
            tickWinner = owner;
        }
        leaseOwner = owner;
        pendingWrites.add(new PendingWrite(owner, action, slot, button, mode, generation,
                currentWindow.windowId, currentWindow.identity, confirmedVersion,
                observationTick));
        if (expectedPlayer != null) {
            submittedExpectedPlayer = expectedPlayer;
        }
        return WriteResult.ACCEPTED;
    }

    private void removeWrites(Owner owner) {
        Iterator<PendingWrite> iterator = pendingWrites.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().owner == owner) {
                iterator.remove();
            }
        }
    }

    private void deniedTick(Owner owner) {
        tickDeniedOwners.add(owner);
        Module module = owner.module;
        Integer count = deniedCounts.get(module);
        deniedCounts.put(module, (count == null ? 0 : count) + 1);
        Runnable reset = resets.get(module);
        if (reset != null) {
            runReset(module, reset);
        }
    }

    /**
     * Explicit execution point for queued writes. Revalidates generation, window
     * identity, lease/owner and snapshot version before invoking the host source.
     * Returns the number of executed writes.
     */
    public int commitTick() {
        if (pendingWrites.isEmpty()) {
            leaseOwner = null;
            return 0;
        }
        Owner owner = pendingWrites.get(0).owner;
        PendingWrite first = pendingWrites.get(0);
        boolean valid = currentWindow != null && currentWindow.writable()
                && first.generation == generation
                && first.windowId == currentWindow.windowId
                && first.identity.equals(currentWindow.identity)
                && first.snapshotVersion == confirmedVersion
                && first.observationTick == observationTick
                && !pendingConfirmation
                && moduleStates.get(owner.module) != ModuleState.FAULT
                && (tickWinner == null || tickWinner == owner);
        if (!valid) {
            deniedTick(owner);
            pendingWrites.clear();
            leaseOwner = null;
            return 0;
        }

        List<PendingWrite> batch = new ArrayList<PendingWrite>(pendingWrites);
        pendingWrites.clear();
        int executed = 0;
        for (PendingWrite item : batch) {
            if (item.owner != owner || !writeStillValid(item)) {
                deniedTick(owner);
                leaseOwner = null;
                return executed;
            }
            InventoryCapabilities.Write write = new InventoryCapabilities.Write(
                    owner.id, item.action.id, item.slot, item.button, item.mode,
                    item.generation, item.windowId, item.identity);
            try {
                source.execute(write);
            } catch (RuntimeException error) {
                leaseOwner = null;
                if (tickWinner == owner) {
                    tickWinner = null;
                }
                fault(owner.module, error, null);
                return executed;
            }
            executed++;
        }
        leaseOwner = null;
        if (tickWinner == null) {
            tickWinner = owner;
        }
        if (executed > 0) {
            clearPendingExpectation();
            pendingConfirmation = true;
            pendingTicks = 0;
            pendingOwner = owner;
            confirmedAvailable = false;
            setupExpectedDelta(batch);
        }
        return executed;
    }

    private void setupExpectedDelta(List<PendingWrite> batch) {
        ExpectedSlot[] explicitExpected = submittedExpectedPlayer;
        submittedExpectedPlayer = null;
        int takes = 0;
        int clicks = 0;
        int closes = 0;
        for (PendingWrite item : batch) {
            if (item.action == WriteAction.TAKE) {
                takes++;
            } else if (item.action == WriteAction.CLICK) {
                clicks++;
            } else if (item.action == WriteAction.CLOSE) {
                closes++;
            }
        }
        if ((takes > 0 ? 1 : 0) + (clicks > 0 ? 1 : 0) + (closes > 0 ? 1 : 0) != 1
                || takes > 1 || closes > 1 || currentWindow == null) {
            pendingExpectedInvalid = true;
            return;
        }
        if (takes == 1) {
            PendingWrite item = batch.get(0);
            if (currentWindow.kind != InventoryCapabilities.WindowKind.CHEST) {
                pendingExpectedInvalid = true;
                return;
            }
            InventoryCapabilities.Item taken = currentWindow.slot(item.slot);
            if (taken.empty) {
                pendingExpectedInvalid = true;
                return;
            }
            int room = 0;
            for (int i = 0; i < confirmedPlayer.length; i++) {
                InventoryCapabilities.Item slot = confirmedPlayer[i] == null
                        ? InventoryCapabilities.Item.EMPTY : confirmedPlayer[i];
                if (slot.empty) {
                    room += taken.maxStack;
                } else if (isSameItem(slot, taken)) {
                    room += Math.max(0, slot.maxStack - slot.count);
                }
            }
            int moved = Math.min(taken.count, room);
            if (moved <= 0) {
                pendingExpectedInvalid = true;
                return;
            }
            pendingTakeRelational = true;
            pendingTakeItem = taken;
            pendingTakeMoved = moved;
            pendingExpectedWindow = ExpectedSlot.fromItems(currentWindow.slots);
            if (pendingExpectedWindow != null && item.slot >= 0
                    && item.slot < pendingExpectedWindow.length) {
                int remaining = taken.count - moved;
                pendingExpectedWindow[item.slot] = remaining <= 0
                        ? ExpectedSlot.of(InventoryCapabilities.Item.EMPTY)
                        : ExpectedSlot.of(taken.withCount(remaining));
            }
            return;
        }
        if (closes == 1) {
            PendingWrite item = batch.get(0);
            if (!InventoryCapabilities.Write.CLOSE.equals(item.action.id)) {
                pendingExpectedInvalid = true;
                return;
            }
            pendingClose = true;
            pendingCloseWindowKey = currentWindowKey;
            pendingExpectedPlayer = ExpectedSlot.fromItems(confirmedPlayer);
            return;
        }
        // CLICK batch: prefer exact InvManager.Move expected state, else simulate.
        if (currentWindow.kind == InventoryCapabilities.WindowKind.INVENTORY
                && explicitExpected != null) {
            pendingExpectedPlayer = explicitExpected;
            pendingExpectedWindow = explicitExpected;
            return;
        }
        InventoryCapabilities.Item[] base = currentWindow.kind
                == InventoryCapabilities.WindowKind.INVENTORY
                ? confirmedPlayer
                : (confirmedWindow == null ? null : confirmedWindow.slots);
        InventoryCapabilities.Item[] simulated = simulateClicks(base, batch);
        if (simulated == null) {
            pendingExpectedInvalid = true;
            return;
        }
        ExpectedSlot[] expected = ExpectedSlot.fromItems(simulated);
        if (currentWindow.kind == InventoryCapabilities.WindowKind.INVENTORY) {
            pendingExpectedPlayer = expected;
            pendingExpectedWindow = expected;
        } else {
            pendingExpectedWindow = expected;
            pendingExpectedPlayer = ExpectedSlot.fromItems(confirmedPlayer);
        }
    }

    private InventoryCapabilities.Item[] simulateClicks(InventoryCapabilities.Item[] base,
            List<PendingWrite> clicks) {
        if (base == null) {
            return null;
        }
        InventoryCapabilities.Item[] slots = new InventoryCapabilities.Item[base.length];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = base[i] == null
                    ? InventoryCapabilities.Item.EMPTY : base[i];
        }
        InventoryCapabilities.Item cursor = InventoryCapabilities.Item.EMPTY;
        for (PendingWrite click : clicks) {
            if (click.action != WriteAction.CLICK || click.mode != 0
                    || click.slot < 0 || click.slot >= slots.length
                    || (click.button != 0 && click.button != 1)) {
                return null;
            }
            InventoryCapabilities.Item slot = slots[click.slot];
            if (cursor.empty) {
                if (slot.empty) {
                    continue;
                }
                if (click.button == 0) {
                    cursor = slot;
                    slots[click.slot] = InventoryCapabilities.Item.EMPTY;
                } else {
                    int take = (slot.count + 1) / 2;
                    cursor = slot.withCount(take);
                    slots[click.slot] = slot.withCount(slot.count - take);
                }
            } else if (slot.empty) {
                if (click.button == 0) {
                    slots[click.slot] = cursor;
                    cursor = InventoryCapabilities.Item.EMPTY;
                } else {
                    slots[click.slot] = cursor.withCount(1);
                    cursor = cursor.withCount(cursor.count - 1);
                }
            } else if (isSameItem(slot, cursor)) {
                if (click.button == 0) {
                    int room = Math.max(0, slot.maxStack - slot.count);
                    int moved = Math.min(room, cursor.count);
                    if (moved > 0) {
                        slots[click.slot] = slot.withCount(slot.count + moved);
                        cursor = moved == cursor.count
                                ? InventoryCapabilities.Item.EMPTY
                                : cursor.withCount(cursor.count - moved);
                    }
                } else {
                    if (slot.count < slot.maxStack) {
                        slots[click.slot] = slot.withCount(slot.count + 1);
                        cursor = cursor.count == 1
                                ? InventoryCapabilities.Item.EMPTY
                                : cursor.withCount(cursor.count - 1);
                    }
                }
            } else if (click.button == 0) {
                slots[click.slot] = cursor;
                cursor = slot;
            } else {
                return null;
            }
        }
        return cursor.empty ? slots : null;
    }

    private boolean writeStillValid(PendingWrite write) {
        if (currentWindow == null || !currentWindow.writable()
                || write.generation != generation
                || write.windowId != currentWindow.windowId
                || !write.identity.equals(currentWindow.identity)
                || write.snapshotVersion != confirmedVersion
                || write.observationTick != observationTick
                || pendingConfirmation
                || moduleStates.get(write.owner.module) == ModuleState.FAULT) {
            return false;
        }
        if (write.action == WriteAction.TAKE) {
            return currentWindow.kind == InventoryCapabilities.WindowKind.CHEST
                    && write.slot >= 0 && write.slot < currentWindow.size;
        }
        if (write.action == WriteAction.CLICK) {
            return write.slot >= 0 && write.slot < currentWindow.size;
        }
        return write.action == WriteAction.CLOSE;
    }

    // ------------------------------------------------------------------
    // Module state, runtime tokens and fault isolation
    // ------------------------------------------------------------------

    public void reportModuleToken(Module module, String token) {
        if (module == null) {
            return;
        }
        if (moduleStates.get(module) == ModuleState.FAULT) {
            return;
        }
        String normalized = token == null || token.isEmpty() ? null : token;
        ModuleState state = stateForToken(normalized);
        String previous = reportedTokens.get(module);
        if (state == moduleStates.get(module)
                && (normalized == null ? previous == null : normalized.equals(previous))) {
            return;
        }
        moduleStates.put(module, state);
        reportedTokens.put(module, normalized);
        if (sink != null) {
            sink.runtime(module.id, normalized);
        }
    }

    private static ModuleState stateForToken(String token) {
        if (token == null) {
            return ModuleState.OFF;
        }
        if ("active".equals(token)) {
            return ModuleState.ACTIVE;
        }
        if ("idle".equals(token)) {
            return ModuleState.IDLE;
        }
        if ("no-material".equals(token)) {
            return ModuleState.NO_MATERIAL;
        }
        if ("fault".equals(token) || "module-failed".equals(token)) {
            return ModuleState.FAULT;
        }
        return ModuleState.OFF;
    }

    public void registerReset(Module module, Runnable reset) {
        if (module != null && reset != null) {
            resets.put(module, reset);
        }
    }

    /** Runs one module tick/render isolated; RuntimeException faults only that module. */
    public boolean runIsolated(Module module, Runnable action) {
        return runIsolated(module, action, null);
    }

    public boolean runIsolated(Module module, Runnable action, Runnable cleanup) {
        if (module == null || action == null) {
            return false;
        }
        if (moduleStates.get(module) == ModuleState.FAULT) {
            return false;
        }
        try {
            action.run();
            return true;
        } catch (RuntimeException error) {
            fault(module, error, cleanup);
            return false;
        }
    }

    public void fault(Module module, Throwable error, Runnable cleanup) {
        if (module == null) {
            return;
        }
        boolean first = moduleStates.get(module) != ModuleState.FAULT;
        if (first) {
            String reason = describe(error);
            moduleStates.put(module, ModuleState.FAULT);
            faultReasons.put(module, reason);
            Integer count = faultCounts.get(module);
            faultCounts.put(module, (count == null ? 0 : count) + 1);
            reportedTokens.put(module, ModuleState.FAULT.token);
            if (sink != null) {
                sink.runtime(module.id, ModuleState.FAULT.token);
                sink.log("[Nocturne] " + module.id + " fault: " + reason);
            }
            if (module == Module.STEALER || module == Module.INV_MANAGER) {
                Owner owner = module == Module.STEALER ? Owner.STEALER : Owner.INV_MANAGER;
                removeWrites(owner);
                if (leaseOwner == owner) {
                    leaseOwner = null;
                }
                if (tickWinner == owner) {
                    tickWinner = null;
                }
            }
            Runnable reset = cleanup != null ? cleanup : resets.get(module);
            if (reset != null) {
                runReset(module, reset);
            }
        }
    }

    private void runReset(Module module, Runnable reset) {
        try {
            reset.run();
        } catch (RuntimeException secondary) {
            if (sink != null) {
                sink.log("[Nocturne] " + module.id + " reset fault: " + describe(secondary));
            }
        }
    }

    public void recover(Module module) {
        if (module == null) {
            return;
        }
        if (moduleStates.get(module) == ModuleState.FAULT) {
            moduleStates.put(module, ModuleState.OFF);
            reportedTokens.put(module, null);
            if (sink != null) {
                sink.runtime(module.id, null);
            }
        }
    }

    /** Recovery entry used when a new world/window generation is observed. */
    public void recoverFaults() {
        for (Module module : Module.values()) {
            if (moduleStates.get(module) == ModuleState.FAULT) {
                moduleStates.put(module, ModuleState.OFF);
                reportedTokens.put(module, null);
                if (sink != null) {
                    sink.runtime(module.id, null);
                }
            }
        }
    }

    private static String describe(Throwable error) {
        if (error == null) {
            return "unknown";
        }
        String message = error.getMessage();
        return error.getClass().getSimpleName()
                + (message == null || message.isEmpty() ? "" : ": " + message);
    }

    private void log(String message) {
        if (sink != null) {
            sink.log(message);
        }
    }

    void logLine(String message) {
        log(message);
    }

    // ------------------------------------------------------------------
    // Read-only views
    // ------------------------------------------------------------------

    public long generation() {
        return generation;
    }

    public long observationTick() {
        return observationTick;
    }

    public long confirmedVersion() {
        return confirmedVersion;
    }

    public boolean inWorld() {
        return inWorld;
    }

    public boolean playerPresent() {
        return playerPresent;
    }

    public boolean singleplayer() {
        return singleplayer;
    }

    public boolean focused() {
        return focused;
    }

    public boolean pendingConfirmation() {
        return pendingConfirmation;
    }

    public boolean hasWindow() {
        return currentWindow != null;
    }

    public String lastInvalidReason() {
        return lastInvalidReason;
    }

    /** Observable result of the last failed write confirmation (null after success). */
    public String lastWriteFailure() {
        return lastWriteFailure;
    }

    /** Count of writes confirmed by matching an expected observation delta. */
    public long confirmedWriteCount() {
        return confirmedWriteCount;
    }

    /** Monotonic sequence incremented on each confirmed write delta. */
    public long writeSequence() {
        return writeSequence;
    }

    public InventoryCapabilities.Window observedWindow() {
        return currentWindow;
    }

    public InventoryCapabilities.Item observedPlayerSlot(int index) {
        if (index < 0 || index >= observedPlayer.length) {
            return InventoryCapabilities.Item.EMPTY;
        }
        InventoryCapabilities.Item item = observedPlayer[index];
        return item == null ? InventoryCapabilities.Item.EMPTY : item;
    }

    public int observedPlayerCount() {
        int total = 0;
        for (InventoryCapabilities.Item item : observedPlayer) {
            if (item != null && !item.empty) {
                total += item.count;
            }
        }
        return total;
    }

    public WindowView window() {
        return currentWindow == null ? null : windowView;
    }

    public ConfirmedView confirmed() {
        return confirmedView;
    }

    public ModuleState moduleState(Module module) {
        ModuleState state = moduleStates.get(module);
        return state == null ? ModuleState.OFF : state;
    }

    public String runtimeToken(Module module) {
        return reportedTokens.get(module);
    }

    public String faultReason(Module module) {
        return faultReasons.get(module);
    }

    public int faultCount(Module module) {
        Integer count = faultCounts.get(module);
        return count == null ? 0 : count;
    }

    public boolean isFaulted(Module module) {
        return moduleStates.get(module) == ModuleState.FAULT;
    }

    public boolean wasDenied(Module module) {
        if (module == Module.STEALER) {
            return tickDeniedOwners.contains(Owner.STEALER);
        }
        if (module == Module.INV_MANAGER) {
            return tickDeniedOwners.contains(Owner.INV_MANAGER);
        }
        return false;
    }

    public int deniedCount(Module module) {
        Integer count = deniedCounts.get(module);
        return count == null ? 0 : count;
    }

    public Owner leaseOwner() {
        return leaseOwner;
    }

    /** Read-only logical window handle with owner-scoped write entry points. */
    public final class WindowView {
        private WindowView() {
        }

        public boolean valid() {
            return currentWindow != null;
        }

        public boolean writable() {
            return currentWindow != null && currentWindow.writable();
        }

        public InventoryCapabilities.WindowKind kind() {
            return currentWindow == null
                    ? InventoryCapabilities.WindowKind.NONE : currentWindow.kind;
        }

        public String identity() {
            return currentWindow == null ? "" : currentWindow.identity;
        }

        public int windowId() {
            return currentWindow == null ? -1 : currentWindow.windowId;
        }

        public int rows() {
            return currentWindow == null ? 0 : currentWindow.rows;
        }

        public int size() {
            return currentWindow == null ? 0 : currentWindow.size;
        }

        public String title() {
            return currentWindow == null ? "" : currentWindow.title;
        }

        public String titleKey() {
            return currentWindow == null ? null : currentWindow.titleKey;
        }

        public long generation() {
            return generation;
        }

        public InventoryCapabilities.Item slot(int index) {
            return currentWindow == null
                    ? InventoryCapabilities.Item.EMPTY : currentWindow.slot(index);
        }

        public InventoryCapabilities.Item playerSlot(int index) {
            return observedPlayerSlot(index);
        }

        public WriteResult take(Owner owner, int slot) {
            return submit(owner, WriteAction.TAKE, slot, 0, 0);
        }

        public WriteResult click(Owner owner, int slot, int button, int mode) {
            return submit(owner, WriteAction.CLICK, slot, button, mode);
        }

        public WriteResult close(Owner owner) {
            return submit(owner, WriteAction.CLOSE, -1, 0, 0);
        }
    }

    /** Confirmed snapshot read by the HUD inventory component. */
    public final class ConfirmedView {
        private ConfirmedView() {
        }

        public boolean available() {
            return confirmedAvailable && !pendingConfirmation;
        }

        public int slots() {
            return confirmedPlayer.length;
        }

        public InventoryCapabilities.Item slot(int index) {
            if (!available() || index < 0 || index >= confirmedPlayer.length) {
                return InventoryCapabilities.Item.EMPTY;
            }
            InventoryCapabilities.Item item = confirmedPlayer[index];
            return item == null ? InventoryCapabilities.Item.EMPTY : item;
        }

        public long generation() {
            return generation;
        }

        public long version() {
            return confirmedVersion;
        }
    }
}
