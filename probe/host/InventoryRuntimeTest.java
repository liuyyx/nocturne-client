package nocturne;

import nocturne.player.InvManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Pure fake-host checks for the shared inventory/window runtime. */
public final class InventoryRuntimeTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        windowGenerations();
        singleWriteOwnership();
        confirmedSnapshotAndHud();
        explicitExpectedFinalStates();
        faultIsolationAndRecovery();
        hudInventoryIsolation();
        productionHookOrderAndFocusRelease();
        statesTokensAndDisabledWrites();
        itemNameClassification();
        System.out.println("InventoryRuntimeTest passed: " + checks + " checks");
    }

    private static InventoryCapabilities.Item item(String key, int count) {
        return new InventoryCapabilities.Item(false, count, 64, 0, key, key, key, false);
    }

    private static InventoryCapabilities.Item sword(int count) {
        return new InventoryCapabilities.Item(false, count, 1, 0, "item.diamond_sword",
                "item.diamond_sword", "Diamond Sword", false, false, false, "sword");
    }

    private static InventoryCapabilities.Item apple(int count) {
        return new InventoryCapabilities.Item(false, count, 64, 0, "item.minecraft.apple",
                "item.minecraft.apple", "Apple", false, true, false, "other");
    }

    private static InventoryCapabilities.Item[] itemsFromStacks(InvManager.Stack[] stacks) {
        InventoryCapabilities.Item[] items =
                new InventoryCapabilities.Item[InventoryCapabilities.Observation.PLAYER_SLOTS];
        for (int i = 0; i < items.length; i++) {
            InvManager.Stack stack = i < stacks.length ? stacks[i] : null;
            if (stack == null || stack.isEmpty()) {
                items[i] = InventoryCapabilities.Item.EMPTY;
                continue;
            }
            int colon = stack.key.lastIndexOf(':');
            String name = colon >= 0 ? stack.key.substring(0, colon) : stack.key;
            int damage = 0;
            if (colon >= 0 && colon + 1 < stack.key.length()) {
                damage = Integer.parseInt(stack.key.substring(colon + 1));
            }
            items[i] = new InventoryCapabilities.Item(false, stack.count, stack.maxStack,
                    damage, name, name, name, false);
        }
        return items;
    }

    private static final class FakeSource implements InventoryCapabilities.Source {
        boolean playerPresent = true;
        boolean inWorld = true;
        boolean singleplayer = true;
        boolean focused = true;
        long worldToken = 11L;
        String worldId = "w11";
        InventoryCapabilities.WindowKind kind = InventoryCapabilities.WindowKind.NONE;
        String identity = "";
        int windowId = -1;
        String title = "";
        String titleKey;
        InventoryCapabilities.Item[] player = InventoryCapabilities.emptyPlayerSlots();
        InventoryCapabilities.Item[] window = new InventoryCapabilities.Item[0];
        final List<InventoryCapabilities.Write> writes =
                new ArrayList<InventoryCapabilities.Write>();
        List<String> order;
        boolean failWrites;

        void emptyWindow() {
            kind = InventoryCapabilities.WindowKind.NONE;
            identity = "";
            windowId = -1;
            title = "";
            titleKey = null;
            window = new InventoryCapabilities.Item[0];
        }

        void open(String identity, int windowId,
                InventoryCapabilities.WindowKind kind, int size) {
            this.kind = kind;
            this.identity = identity;
            this.windowId = windowId;
            this.title = kind == InventoryCapabilities.WindowKind.CHEST ? "Chest" : "";
            this.titleKey = kind == InventoryCapabilities.WindowKind.CHEST
                    ? "container.chest" : null;
            this.window = new InventoryCapabilities.Item[size];
            for (int i = 0; i < size; i++) {
                this.window[i] = InventoryCapabilities.Item.EMPTY;
            }
        }

        void setPlayer(int slot, InventoryCapabilities.Item value) {
            InventoryCapabilities.Item[] copy = new InventoryCapabilities.Item[36];
            System.arraycopy(player, 0, copy, 0, 36);
            copy[slot] = value == null ? InventoryCapabilities.Item.EMPTY : value;
            player = copy;
        }

        void setPlayerAll(InventoryCapabilities.Item[] values) {
            InventoryCapabilities.Item[] copy = new InventoryCapabilities.Item[36];
            for (int i = 0; i < copy.length; i++) {
                copy[i] = i < values.length && values[i] != null
                        ? values[i] : InventoryCapabilities.Item.EMPTY;
            }
            player = copy;
        }

        void setWindow(int slot, InventoryCapabilities.Item value) {
            InventoryCapabilities.Item[] copy = new InventoryCapabilities.Item[window.length];
            System.arraycopy(window, 0, copy, 0, window.length);
            copy[slot] = value == null ? InventoryCapabilities.Item.EMPTY : value;
            window = copy;
        }

        @Override
        public InventoryCapabilities.Observation observe() {
            if (order != null) {
                order.add("observe");
            }
            InventoryCapabilities.Window snapshot = null;
            if (kind != InventoryCapabilities.WindowKind.NONE) {
                InventoryCapabilities.Item[] slots;
                if (kind == InventoryCapabilities.WindowKind.INVENTORY) {
                    slots = new InventoryCapabilities.Item[36];
                    System.arraycopy(player, 0, slots, 0, 36);
                } else {
                    slots = new InventoryCapabilities.Item[window.length];
                    System.arraycopy(window, 0, slots, 0, window.length);
                }
                snapshot = new InventoryCapabilities.Window(kind, identity, windowId,
                        kind == InventoryCapabilities.WindowKind.CHEST
                                ? slots.length / 9 : 4,
                        slots.length, title, titleKey, slots);
            }
            InventoryCapabilities.Item[] playerCopy = new InventoryCapabilities.Item[36];
            System.arraycopy(player, 0, playerCopy, 0, 36);
            return new InventoryCapabilities.Observation(playerPresent, inWorld,
                    singleplayer, focused, worldToken, worldId, snapshot, playerCopy);
        }

        @Override
        public void execute(InventoryCapabilities.Write write) {
            if (order != null) {
                order.add("commit");
            }
            writes.add(write);
            if (failWrites) {
                throw new RuntimeException("write boom");
            }
        }
    }

    private static final class FakeSink implements InventoryCapabilities.Sink {
        final List<String> events = new ArrayList<String>();
        final List<String> logs = new ArrayList<String>();

        @Override
        public void runtime(String id, String token) {
            events.add(id + ":" + token);
        }

        @Override
        public void log(String message) {
            logs.add(message);
        }

        String last(String id) {
            String prefix = id + ":";
            for (int i = events.size() - 1; i >= 0; i--) {
                if (events.get(i).startsWith(prefix)) {
                    return events.get(i);
                }
            }
            return null;
        }
    }

    private static int confirmTake(FakeSource source, InventoryRuntime runtime, int chestSlot,
            int playerSlot, InventoryCapabilities.Item item) {
        source.setWindow(chestSlot, InventoryCapabilities.Item.EMPTY);
        source.setPlayer(playerSlot, item);
        runtime.observe(source.observe());
        return 0;
    }

    private static void windowGenerations() {
        FakeSource source = new FakeSource();
        FakeSink sink = new FakeSink();
        InventoryRuntime runtime = new InventoryRuntime(source, sink);
        source.open("chest-A", 7, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, item("item.diamond", 3));
        runtime.observe(source.observe());
        long genA = runtime.generation();
        check(genA > 0, "window A has generation");
        check(runtime.window() != null
                && runtime.window().kind() == InventoryCapabilities.WindowKind.CHEST,
                "window A view open");

        InventoryRuntime.WriteResult plan = runtime.submit(
                InventoryRuntime.Owner.STEALER, genA,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0);
        check(plan == InventoryRuntime.WriteResult.ACCEPTED, "A plan accepted");

        // Direct A -> B without intermediate null/closed observation advances generation.
        source.open("chest-B", 8, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, item("item.iron_ingot", 5));
        runtime.observe(source.observe());
        long genB = runtime.generation();
        check(genB == genA + 1, "direct A->B increments generation");
        int executed = runtime.commitTick();
        check(executed == 0 && source.writes.isEmpty(), "A pending write rejected after A->B");
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genA,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_GENERATION,
                "old generation plan rejected");
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genB,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED,
                "current generation plan accepted");
        check(runtime.commitTick() == 1, "B write executes");
        check(source.writes.size() == 1 && source.writes.get(0).identity.equals("chest-B"),
                "only B write executed");
        check(runtime.leaseOwner() == null, "lease released after write");
        check(!runtime.confirmed().available(), "HUD snapshot hidden before confirmation");

        confirmTake(source, runtime, 0, 10, item("item.iron_ingot", 5));
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(10).count == 5,
                "B take confirmed by exact final state");
        check(runtime.generation() == genB, "confirm keeps generation stable");

        long beforeClose = runtime.generation();
        source.emptyWindow();
        runtime.observe(source.observe());
        check(runtime.generation() == beforeClose + 1, "window close invalidates generation");
        check(runtime.submit(InventoryRuntime.Owner.STEALER, beforeClose,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                != InventoryRuntime.WriteResult.ACCEPTED,
                "closed window old generation rejected");

        // focus loss invalidates an open window and pending write
        source.open("chest-C", 9, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, item("item.apple", 2));
        runtime.observe(source.observe());
        long genC = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genC,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "C take accepted");
        source.focused = false;
        runtime.observe(source.observe());
        check(runtime.generation() == genC + 1, "focus loss invalidates generation");
        check(runtime.commitTick() == 0 && source.writes.size() == 1,
                "focus loss rejects pending write");
        source.focused = true;
        runtime.observe(source.observe());
        check(runtime.generation() == genC + 2, "focus recovery opens new generation");
        check(runtime.window() != null, "window reopen visible after focus recovery");

        long genWorld = runtime.generation();
        source.worldToken = 99L;
        source.worldId = "w99";
        runtime.observe(source.observe());
        check(runtime.generation() == genWorld + 1, "world change invalidates generation");
        check(runtime.submit(InventoryRuntime.Owner.STEALER,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "new world window accepts plan");
        source.worldToken = 100L;
        source.worldId = "w100";
        source.inWorld = false;
        runtime.observe(source.observe());
        check(!runtime.confirmed().available(), "leave world clears confirmed HUD snapshot");
        check(runtime.submit(InventoryRuntime.Owner.STEALER,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_WINDOW,
                "leave world rejects writes");
    }

    private static void singleWriteOwnership() {
        FakeSource source = new FakeSource();
        FakeSink sink = new FakeSink();
        InventoryRuntime runtime = new InventoryRuntime(source, sink);
        final int[] stealerResets = {0};
        final int[] invResets = {0};
        runtime.registerReset(InventoryRuntime.Module.STEALER,
                () -> stealerResets[0]++);
        runtime.registerReset(InventoryRuntime.Module.INV_MANAGER,
                () -> invResets[0]++);

        source.open("chest-1", 1, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, item("item.apple", 4));
        runtime.observe(source.observe());
        long gen = runtime.generation();

        // Lower-priority InvManager requests first, Stealer preempts in same tick.
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen,
                InventoryRuntime.WriteAction.CLICK, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "invmanager queued first");
        check(runtime.submit(InventoryRuntime.Owner.STEALER, gen,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "stealer takes ownership");
        check(runtime.commitTick() == 1, "only winner write executes");
        check(source.writes.size() == 1
                && source.writes.get(0).owner.equals(InventoryRuntime.Owner.STEALER.id),
                "stealer prioritized over invmanager");
        check(runtime.deniedCount(InventoryRuntime.Module.INV_MANAGER) >= 1,
                "loser recorded denied");
        check(runtime.leaseOwner() == null, "lease released after commit");

        int invBefore = invResets[0];
        int stealerBefore = stealerResets[0];
        confirmTake(source, runtime, 0, 9, item("item.apple", 4));
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(9).count == 4,
                "stealer take confirmed with exact final content");
        check(invResets[0] == invBefore + 1,
                "confirmed stealer write resets non-owner invmanager plan");
        check(stealerResets[0] == stealerBefore,
                "confirmed stealer write keeps owner plan");
        check(runtime.generation() == gen, "confirm does not bump generation");

        // Loser old plan does not replay in next window.
        source.open("chest-2", 2, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, item("item.bread", 2));
        runtime.observe(source.observe());
        long gen2 = runtime.generation();
        check(gen2 > gen, "new window generation");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen,
                InventoryRuntime.WriteAction.CLICK, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_GENERATION,
                "old loser plan rejected in new window");
        check(runtime.commitTick() == 0 && source.writes.size() == 1,
                "old loser plan not replayed");

        check(runtime.submit(InventoryRuntime.Owner.STEALER, gen2,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "stealer accepted");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen2,
                InventoryRuntime.WriteAction.CLICK, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_OWNER,
                "invmanager rejected as loser");
        check(runtime.commitTick() == 1 && source.writes.size() == 2
                && source.writes.get(1).owner.equals(InventoryRuntime.Owner.STEALER.id),
                "only stealer wrote");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen2,
                InventoryRuntime.WriteAction.CLICK, 1, 0, 0)
                != InventoryRuntime.WriteResult.ACCEPTED,
                "loser still blocked rest of tick");

        invBefore = invResets[0];
        stealerBefore = stealerResets[0];
        confirmTake(source, runtime, 0, 10, item("item.bread", 2));
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(10).count == 2,
                "second stealer take confirmed");
        check(invResets[0] == invBefore + 1,
                "second confirmation resets non-owner plan");
        check(stealerResets[0] == stealerBefore, "second confirmation keeps owner plan");

        // Legal InvManager move in inventory window: two-click pickup/place, exact final state.
        source.open("inv-1", 4, InventoryCapabilities.WindowKind.INVENTORY, 36);
        runtime.observe(source.observe());
        long gen3 = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen3,
                InventoryRuntime.WriteAction.CLICK, 10, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "click 1 accepted");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen3,
                InventoryRuntime.WriteAction.CLICK, 11, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "click 2 accepted");
        check(runtime.commitTick() == 2 && source.writes.size() == 4,
                "both clicks queued/executed in one batch");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen3,
                InventoryRuntime.WriteAction.CLICK, 12, 0, 0)
                != InventoryRuntime.WriteResult.ACCEPTED,
                "second write rejected before confirmation");
        invBefore = invResets[0];
        stealerBefore = stealerResets[0];
        source.setPlayer(10, InventoryCapabilities.Item.EMPTY);
        source.setPlayer(11, item("item.bread", 2));
        runtime.observe(source.observe());
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(11).count == 2,
                "invmanager move confirmed with expected final inventory");
        check(stealerResets[0] == stealerBefore + 1,
                "invmanager owner confirmation resets non-owner stealer plan");
        check(invResets[0] == invBefore,
                "invmanager owner confirmation keeps owner plan");

        // Expiry: uncommitted next move expires at next observation.
        long gen4 = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen4,
                InventoryRuntime.WriteAction.CLICK, 11, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "expiry setup accepted");
        runtime.observe(source.observe());
        check(runtime.commitTick() == 0 && source.writes.size() == 4,
                "uncommitted write expired next tick");

        // Window switch permits fresh legal request.
        source.open("chest-3", 5, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, item("item.egg", 1));
        runtime.observe(source.observe());
        long gen5 = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, gen5,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "fresh window request accepted");
        check(runtime.commitTick() == 1 && source.writes.size() == 5,
                "fresh window request executes");
    }

    private static void confirmedSnapshotAndHud() {
        FakeSource source = new FakeSource();
        FakeSink sink = new FakeSink();
        InventoryRuntime runtime = new InventoryRuntime(source, sink);
        source.setPlayer(9, item("item.dirt", 10));
        source.open("chest-items", 3, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, sword(1));
        runtime.observe(source.observe());
        InventoryRuntime.ConfirmedView hud = runtime.confirmed();
        check(hud.available(), "HUD snapshot available at window open");
        check(hud.slot(9).count == 10 && hud.slot(9).key.equals("dirt"),
                "HUD shows initial confirmed player inventory");

        long gen = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, gen,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "take queued");
        check(runtime.commitTick() == 1, "take executed");
        check(!runtime.confirmed().available(), "unconfirmed write hides HUD snapshot");
        check(runtime.confirmed().slot(9).empty,
                "HUD does not show stale pre-write data");
        check(runtime.generation() == gen, "commit does not bump generation");

        confirmTake(source, runtime, 0, 10, sword(1));
        check(runtime.confirmed().available(), "refresh confirms snapshot");
        check(runtime.confirmed().slot(9).key.equals("dirt"),
                "unchanged slot retained in confirmed snapshot");
        check(runtime.confirmed().slot(10).key.equals("diamond_sword")
                && runtime.confirmed().slot(10).count == 1,
                "HUD sees refreshed confirmed item");
        check(runtime.generation() == gen, "own refresh keeps generation stable");
        check(runtime.lastWriteFailure() == null
                && runtime.confirmedWriteCount() == 1 && runtime.writeSequence() == 1,
                "exact delta records success observability");

        final int[] resets = {0};
        runtime.registerReset(InventoryRuntime.Module.STEALER, () -> resets[0]++);
        runtime.registerReset(InventoryRuntime.Module.INV_MANAGER, () -> resets[0]++);
        source.setPlayer(11, item("item.stone", 3));
        runtime.observe(source.observe());
        check(runtime.generation() == gen + 1, "manual slot change advances generation");
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(11).count == 3,
                "manual change visible in confirmed snapshot");
        check(resets[0] == 2, "manual change resets both module plans");

        source.open("chest-next", 6, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, item("item.apple", 1));
        runtime.observe(source.observe());
        check(runtime.generation() == gen + 2, "new window after manual change");
        long genNext = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, gen,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_GENERATION,
                "old plan rejected after manual change");
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genNext,
                InventoryRuntime.WriteAction.TAKE, 99, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_WINDOW,
                "invalid window slot rejected");
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genNext,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "new plan accepted");
        check(runtime.commitTick() == 1, "new plan executes");
        check(!runtime.confirmed().available(), "pending confirmation unavailable to HUD");
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genNext,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_SNAPSHOT,
                "second write rejected before confirmation");
        confirmTake(source, runtime, 0, 12, apple(1));
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(12).count == 1,
                "pending take confirmed after host refresh");
    }

    private static void explicitExpectedFinalStates() {
        FakeSource source = new FakeSource();
        FakeSink sink = new FakeSink();
        InventoryRuntime runtime = new InventoryRuntime(source, sink);
        final int[] resets = {0};
        runtime.registerReset(InventoryRuntime.Module.STEALER, () -> resets[0]++);
        runtime.registerReset(InventoryRuntime.Module.INV_MANAGER, () -> resets[0]++);

        // Delayed confirmation within timeout, then timeout failure.
        source.open("chest-delay", 1, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(3));
        runtime.observe(source.observe());
        long gen = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, gen,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "delayed take queued");
        check(runtime.commitTick() == 1, "delayed take submitted");
        runtime.observe(source.observe());
        check(!runtime.confirmed().available() && runtime.lastWriteFailure() == null,
                "delayed exact write stays pending");
        // Legal TAKE prefix: chest slot updated first, player transfer arrives later.
        source.setWindow(0, InventoryCapabilities.Item.EMPTY);
        runtime.observe(source.observe());
        check(runtime.pendingConfirmation() && runtime.generation() == gen
                && runtime.lastWriteFailure() == null
                && !runtime.confirmed().available(),
                "TAKE window prefix waits for player slot");
        confirmTake(source, runtime, 0, 9, apple(3));
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(9).count == 3,
                "delayed exact final state confirms write");
        check(runtime.generation() == gen && runtime.confirmedWriteCount() == 1,
                "delayed confirmation keeps generation and increments write count");
        check(resets[0] == 1, "delayed confirmation resets non-owner plan");

        source.open("chest-timeout", 2, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(1));
        runtime.observe(source.observe());
        long genTimeout = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genTimeout,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "timeout take queued");
        check(runtime.commitTick() == 1, "timeout take submitted");
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        check(!runtime.confirmed().available() && runtime.pendingConfirmation(),
                "pending remains unconfirmed before timeout");
        int resetsBefore = resets[0];
        runtime.observe(source.observe());
        check(!runtime.pendingConfirmation(), "timeout clears pending confirmation");
        check(runtime.generation() == genTimeout + 1, "timeout invalidates generation");
        check("confirm-timeout".equals(runtime.lastWriteFailure()),
                "timeout exposes failure reason");
        check(!runtime.confirmed().available(),
                "timeout does not publish unconfirmed write as confirmed");
        check(runtime.confirmedWriteCount() == 1, "timeout does not increment confirmed writes");
        check(resets[0] == resetsBefore + 2, "timeout resets both module plans");
        check(sink.logs.size() >= 1 && sink.logs.get(sink.logs.size() - 1)
                .contains("confirm-timeout"), "timeout failure logged once");
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genTimeout,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_GENERATION,
                "timeout rejects old generation plan");
        long afterTimeout = runtime.generation();
        runtime.observe(source.observe());
        check(runtime.confirmed().available()
                && runtime.generation() == afterTimeout,
                "next authoritative observation rebaselines HUD");

        // TAKE failure modes: partial wrong amount, wrong content, back not receiving, chest unchanged.
        source.open("take-partial", 3, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(3));
        runtime.observe(source.observe());
        long genPartial = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genPartial,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "partial take queued");
        check(runtime.commitTick() == 1, "partial take submitted");
        source.setWindow(0, apple(2));
        source.setPlayer(9, apple(1));
        runtime.observe(source.observe());
        check(runtime.generation() == genPartial + 1
                && "confirm-mismatch".equals(runtime.lastWriteFailure()),
                "TAKE wrong partial amount fails immediately");
        check(runtime.confirmedWriteCount() == 1, "partial mismatch not confirmed");

        source.open("take-wrong", 4, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(1));
        runtime.observe(source.observe());
        long genWrong = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genWrong,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "wrong content take queued");
        check(runtime.commitTick() == 1, "wrong content take submitted");
        source.setWindow(0, InventoryCapabilities.Item.EMPTY);
        source.setPlayer(9, item("item.stone", 1));
        runtime.observe(source.observe());
        check(runtime.generation() == genWrong + 1
                && "confirm-mismatch".equals(runtime.lastWriteFailure()),
                "TAKE wrong item content fails");

        source.setPlayerAll(InventoryCapabilities.emptyPlayerSlots());
        source.open("take-not-received", 5, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(1));
        runtime.observe(source.observe());
        long genNotReceived = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genNotReceived,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "not-received take queued");
        check(runtime.commitTick() == 1, "not-received take submitted");
        source.setWindow(0, InventoryCapabilities.Item.EMPTY);
        runtime.observe(source.observe());
        check(runtime.generation() == genNotReceived
                && runtime.pendingConfirmation()
                && runtime.confirmedWriteCount() == 1,
                "TAKE chest-only prefix stays pending");
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        check(runtime.generation() == genNotReceived + 1
                && "confirm-timeout".equals(runtime.lastWriteFailure()),
                "TAKE chest decreased but player never receiving times out");
        check(runtime.confirmedWriteCount() == 1, "incomplete TAKE never confirms");

        source.setPlayerAll(InventoryCapabilities.emptyPlayerSlots());
        source.open("take-not-decreased", 6, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(1));
        runtime.observe(source.observe());
        long genNotDecreased = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genNotDecreased,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "not-decreased take queued");
        check(runtime.commitTick() == 1, "not-decreased take submitted");
        source.setPlayer(9, apple(1));
        runtime.observe(source.observe());
        check(runtime.generation() == genNotDecreased
                && runtime.pendingConfirmation()
                && runtime.confirmedWriteCount() == 1,
                "TAKE player-only prefix stays pending");
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        check(runtime.generation() == genNotDecreased + 1
                && "confirm-timeout".equals(runtime.lastWriteFailure()),
                "TAKE player received without chest decrease times out");
        check(runtime.confirmedWriteCount() == 1, "chest-unchanged TAKE never confirms");

        source.setPlayerAll(InventoryCapabilities.emptyPlayerSlots());
        source.open("take-too-many", 60, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(1));
        runtime.observe(source.observe());
        long genTooMany = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genTooMany,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "too-many take queued");
        check(runtime.commitTick() == 1, "too-many take submitted");
        source.setWindow(0, InventoryCapabilities.Item.EMPTY);
        source.setPlayer(9, apple(2));
        runtime.observe(source.observe());
        check(runtime.generation() == genTooMany + 1
                && "confirm-mismatch".equals(runtime.lastWriteFailure()),
                "TAKE wrong quantity fails immediately");

        // Correct partial stack move: full inventory leaves only partial stack room.
        InventoryCapabilities.Item[] fullInventory =
                new InventoryCapabilities.Item[36];
        for (int i = 0; i < fullInventory.length; i++) {
            fullInventory[i] = item("item.stone", 1);
        }
        fullInventory[0] = apple(32);
        source.open("take-partial-correct", 7, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(64));
        source.setPlayerAll(fullInventory);
        runtime.observe(source.observe());
        long genMove = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genMove,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "partial correct take queued");
        check(runtime.commitTick() == 1, "partial correct take submitted");
        source.setWindow(0, apple(32));
        fullInventory[0] = apple(64);
        source.setPlayerAll(fullInventory);
        runtime.observe(source.observe());
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(0).count == 64,
                "partial stack transfer confirms exact moved amount");
        check(runtime.generation() == genMove
                && runtime.confirmedWriteCount() == 2,
                "partial stack confirmation stable generation");

        // CLICK partial failure: click1 succeeds, click2 fails; owner plan cleared.
        source.setPlayer(10, item("item.dirt", 10));
        source.setPlayer(11, InventoryCapabilities.Item.EMPTY);
        source.open("inv-partial", 8, InventoryCapabilities.WindowKind.INVENTORY, 36);
        runtime.observe(source.observe());
        long genClick = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genClick,
                InventoryRuntime.WriteAction.CLICK, 10, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "multi click 1 queued");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genClick,
                InventoryRuntime.WriteAction.CLICK, 11, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "multi click 2 queued");
        check(runtime.commitTick() == 2, "multi click batch submitted");
        resetsBefore = resets[0];
        source.setPlayer(10, InventoryCapabilities.Item.EMPTY);
        // click2 failed eventually: legal prefix waits, then timeout clears owner plan.
        runtime.observe(source.observe());
        check(runtime.generation() == genClick && runtime.pendingConfirmation()
                && runtime.confirmedWriteCount() == 2,
                "multi-click legal prefix waits for remaining click");
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        check(runtime.generation() == genClick + 1
                && "confirm-timeout".equals(runtime.lastWriteFailure()),
                "multi-click partial timeout not confirmed");
        check(runtime.confirmedWriteCount() == 2, "partial multi-click not counted confirmed");
        check(resets[0] == resetsBefore + 2, "multi-click failure clears owner/non-owner plans");

        // Multi-click prefix across ticks: first click state waits, final state confirms.
        source.setPlayer(10, item("item.dirt", 10));
        source.setPlayer(11, InventoryCapabilities.Item.EMPTY);
        source.open("inv-prefix", 80, InventoryCapabilities.WindowKind.INVENTORY, 36);
        runtime.observe(source.observe());
        long genPrefix = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genPrefix,
                InventoryRuntime.WriteAction.CLICK, 10, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "prefix click 1 queued");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genPrefix,
                InventoryRuntime.WriteAction.CLICK, 11, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "prefix click 2 queued");
        check(runtime.commitTick() == 2, "prefix clicks submitted");
        source.setPlayer(10, InventoryCapabilities.Item.EMPTY);
        runtime.observe(source.observe());
        check(runtime.generation() == genPrefix && runtime.pendingConfirmation()
                && runtime.confirmedWriteCount() == 2
                && !runtime.confirmed().available(),
                "multi-click intermediate state stays pending");
        source.setPlayer(11, item("item.dirt", 10));
        runtime.observe(source.observe());
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(10).empty
                && runtime.confirmed().slot(11).count == 10
                && runtime.generation() == genPrefix
                && runtime.confirmedWriteCount() == 3,
                "multi-click prefix completion confirms exact final state");

        // CLICK wrong final content fails.
        source.setPlayer(10, item("item.dirt", 10));
        source.setPlayer(11, InventoryCapabilities.Item.EMPTY);
        source.open("inv-wrong", 9, InventoryCapabilities.WindowKind.INVENTORY, 36);
        runtime.observe(source.observe());
        long genClickWrong = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genClickWrong,
                InventoryRuntime.WriteAction.CLICK, 10, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "wrong final click queued");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genClickWrong,
                InventoryRuntime.WriteAction.CLICK, 11, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "wrong final click2 queued");
        check(runtime.commitTick() == 2, "wrong final clicks submitted");
        source.setPlayer(10, item("item.dirt", 5));
        source.setPlayer(11, item("item.dirt", 5));
        runtime.observe(source.observe());
        check(runtime.generation() == genClickWrong + 1
                && "confirm-mismatch".equals(runtime.lastWriteFailure()),
                "multi-click wrong final content fails");

        // CLICK using actual InvManager.Plan/Move expected state confirms exact result.
        InventoryCapabilities.Item[] invBaseline = InventoryCapabilities.emptyPlayerSlots();
        invBaseline[10] = item("item.dirt", 10);
        invBaseline[11] = item("item.dirt", 10);
        source.setPlayerAll(invBaseline);
        source.open("inv-plan", 10, InventoryCapabilities.WindowKind.INVENTORY, 36);
        runtime.observe(source.observe());
        long genPlan = runtime.generation();
        InvManager.Stack[] stackBaseline = new InvManager.Stack[36];
        for (int i = 0; i < 36; i++) {
            InventoryCapabilities.Item stack = invBaseline[i];
            stackBaseline[i] = stack.empty ? InvManager.Stack.empty()
                    : new InvManager.Stack(stack.name + ":" + stack.damage,
                            stack.count, stack.maxStack, 4);
        }
        InvManager.Plan invPlan = new InvManager(new InvManager.Config()).plan(stackBaseline);
        check(!invPlan.moves.isEmpty(), "InvManager plan has move");
        InvManager.Move move = invPlan.moves.get(0);
        for (InvManager.Click click : move.clicks) {
            check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genPlan,
                    InventoryRuntime.WriteAction.CLICK, click.slot, click.button,
                    click.mode, move.expected)
                    == InventoryRuntime.WriteResult.ACCEPTED,
                    "plan click accepted with expected state");
        }
        check(runtime.commitTick() == move.clicks.size(),
                "plan move clicks submitted");
        resetsBefore = resets[0];
        source.setPlayerAll(itemsFromStacks(move.expected));
        runtime.observe(source.observe());
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(10).count == 20
                && runtime.confirmed().slot(11).empty,
                "InvManager.Move expected final state confirms");
        check(runtime.confirmedWriteCount() == 4,
                "plan move confirmation increments write count");
        check(runtime.generation() == genPlan, "plan move confirmation stable generation");

        // Explicit Move expected partial mismatch clears owner plan and does not confirm.
        InvManager.Stack[] stackBaseline2 = new InvManager.Stack[36];
        for (int i = 0; i < 36; i++) {
            stackBaseline2[i] = InvManager.Stack.empty();
        }
        stackBaseline2[10] = new InvManager.Stack("dirt:0", 10, 64, 4);
        stackBaseline2[11] = new InvManager.Stack("dirt:0", 10, 64, 4);
        InventoryCapabilities.Item[] invBaseline2 = itemsFromStacks(stackBaseline2);
        source.setPlayerAll(invBaseline2);
        source.open("inv-plan-fail", 11, InventoryCapabilities.WindowKind.INVENTORY, 36);
        runtime.observe(source.observe());
        long genPlanFail = runtime.generation();
        InvManager.Move move2 = new InvManager(new InvManager.Config())
                .plan(stackBaseline2).moves.get(0);
        for (InvManager.Click click : move2.clicks) {
            check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genPlanFail,
                    InventoryRuntime.WriteAction.CLICK, click.slot, click.button,
                    click.mode, move2.expected)
                    == InventoryRuntime.WriteResult.ACCEPTED,
                    "failing plan click accepted");
        }
        check(runtime.commitTick() == move2.clicks.size(),
                "failing plan move submitted");
        resetsBefore = resets[0];
        source.setPlayer(11, InventoryCapabilities.Item.EMPTY); // click1 applied, click2 failed
        runtime.observe(source.observe());
        check(runtime.generation() == genPlanFail && runtime.pendingConfirmation()
                && runtime.confirmedWriteCount() == 4,
                "explicit plan partial prefix waits");
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        runtime.observe(source.observe());
        check(runtime.generation() == genPlanFail + 1
                && "confirm-timeout".equals(runtime.lastWriteFailure()),
                "explicit plan partial failure times out unconfirmed");
        check(resets[0] == resetsBefore + 2,
                "explicit plan failure clears owner and non-owner plans");
        check(runtime.confirmedWriteCount() == 4,
                "explicit plan failure does not increment write count");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genPlanFail,
                InventoryRuntime.WriteAction.CLICK, 10, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_GENERATION,
                "old damaged plan cannot continue after failure");

        // Explicit plan wrong final content still fails immediately.
        source.setPlayerAll(invBaseline2);
        source.open("inv-plan-wrong", 81, InventoryCapabilities.WindowKind.INVENTORY, 36);
        runtime.observe(source.observe());
        long genPlanWrong = runtime.generation();
        for (InvManager.Click click : move2.clicks) {
            check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, genPlanWrong,
                    InventoryRuntime.WriteAction.CLICK, click.slot, click.button,
                    click.mode, move2.expected)
                    == InventoryRuntime.WriteResult.ACCEPTED,
                    "wrong plan click accepted");
        }
        check(runtime.commitTick() == move2.clicks.size(),
                "wrong plan clicks submitted");
        source.setPlayer(10, item("item.dirt", 5));
        source.setPlayer(11, InventoryCapabilities.Item.EMPTY);
        runtime.observe(source.observe());
        check(runtime.generation() == genPlanWrong + 1
                && "confirm-mismatch".equals(runtime.lastWriteFailure())
                && runtime.confirmedWriteCount() == 4,
                "explicit plan wrong quantity fails immediately");

        // CLOSE expectation: window must close, ordered items unchanged, generation bumps.
        source.setPlayerAll(InventoryCapabilities.emptyPlayerSlots());
        source.open("close-ok", 12, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(1));
        runtime.observe(source.observe());
        long genClose = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genClose,
                InventoryRuntime.WriteAction.CLOSE, -1, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "close queued");
        check(runtime.commitTick() == 1, "close submitted");
        check(runtime.pendingConfirmation(), "close awaits expectation observation");
        resetsBefore = resets[0];
        source.emptyWindow();
        runtime.observe(source.observe());
        check(!runtime.pendingConfirmation()
                && runtime.generation() == genClose + 1
                && runtime.confirmed().available()
                && runtime.confirmedWriteCount() == 5,
                "close confirms window closed with unchanged items");
        check(resets[0] == resetsBefore + 2, "close confirmation resets module plans");

        source.open("close-bad", 13, InventoryCapabilities.WindowKind.CHEST, 27);
        source.setWindow(0, apple(1));
        runtime.observe(source.observe());
        long genCloseBad = runtime.generation();
        check(runtime.submit(InventoryRuntime.Owner.STEALER, genCloseBad,
                InventoryRuntime.WriteAction.CLOSE, -1, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "bad close queued");
        check(runtime.commitTick() == 1, "bad close submitted");
        source.emptyWindow();
        source.setPlayer(0, apple(1)); // unexpected item change on close
        runtime.observe(source.observe());
        check(runtime.generation() == genCloseBad + 1
                && "confirm-mismatch".equals(runtime.lastWriteFailure())
                && runtime.confirmedWriteCount() == 5,
                "close with unexpected item change fails");
    }

    private static void faultIsolationAndRecovery() {
        FakeSource source = new FakeSource();
        FakeSink sink = new FakeSink();
        InventoryRuntime runtime = new InventoryRuntime(source, sink);
        source.open("chest-f", 1, InventoryCapabilities.WindowKind.CHEST, 27);
        runtime.observe(source.observe());
        final int[] cleanupCalls = {0};
        runtime.registerReset(InventoryRuntime.Module.STEALER,
                () -> cleanupCalls[0]++);

        final boolean[] restarted = {false};
        boolean ok = runtime.runIsolated(InventoryRuntime.Module.STEALER, () -> {
            restarted[0] = true;
            throw new RuntimeException("stealer tick boom");
        });
        check(!ok, "faulting module tick isolated");
        check(restarted[0], "faulting action ran once");
        check(runtime.moduleState(InventoryRuntime.Module.STEALER)
                == InventoryRuntime.ModuleState.FAULT, "module marked FAULT");
        check("module-failed".equals(runtime.runtimeToken(InventoryRuntime.Module.STEALER)),
                "fault reports explicit module-failed token");
        check("stealer:module-failed".equals(sink.last("stealer")),
                "fault sink token is not null/idle");
        check(runtime.faultCount(InventoryRuntime.Module.STEALER) == 1,
                "fault recorded once");
        check(runtime.faultReason(InventoryRuntime.Module.STEALER).contains("stealer tick boom"),
                "fault reason retained");
        check(cleanupCalls[0] == 1, "fault cleanup clears module plan");
        check(sink.logs.size() == 1 && sink.logs.get(0).contains("stealer fault"),
                "fault logged once");

        restarted[0] = false;
        check(!runtime.runIsolated(InventoryRuntime.Module.STEALER, () -> restarted[0] = true),
                "faulted module skipped");
        check(!restarted[0], "faulted module not restarted every frame");
        check(runtime.faultCount(InventoryRuntime.Module.STEALER) == 1,
                "no repeated fault log");
        check(cleanupCalls[0] == 1, "no repeated cleanup");

        check(runtime.runIsolated(InventoryRuntime.Module.INV_MANAGER,
                () -> runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, "active")),
                "other module runs after fault");
        check(runtime.moduleState(InventoryRuntime.Module.INV_MANAGER)
                == InventoryRuntime.ModuleState.ACTIVE, "other module active");
        check("invManager:active".equals(sink.last("invManager")),
                "other module token reported");

        source.open("chest-f-recover", 3, InventoryCapabilities.WindowKind.CHEST, 27);
        runtime.observe(source.observe());
        check(runtime.moduleState(InventoryRuntime.Module.STEALER)
                == InventoryRuntime.ModuleState.OFF, "next window recovers faulted module");
        check("stealer:null".equals(sink.last("stealer")),
                "recovery clears module-failed token");
        runtime.reportModuleToken(InventoryRuntime.Module.STEALER, "idle");
        check(runtime.moduleState(InventoryRuntime.Module.STEALER)
                == InventoryRuntime.ModuleState.IDLE, "recovered module reports idle");
        source.setWindow(0, apple(1));
        runtime.observe(source.observe());
        long gen = runtime.generation();
        int cleanupBefore = cleanupCalls[0];
        check(runtime.submit(InventoryRuntime.Owner.STEALER, gen,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.ACCEPTED, "write queued for fault test");
        source.failWrites = true;
        check(runtime.commitTick() == 0, "write execution runtime exception contained");
        check(runtime.moduleState(InventoryRuntime.Module.STEALER)
                == InventoryRuntime.ModuleState.FAULT, "write fault marks owner module");
        check(runtime.leaseOwner() == null, "write fault releases lease");
        check(cleanupCalls[0] == cleanupBefore + 1, "write fault cleans plan");
        source.failWrites = false;

        source.open("chest-f2", 2, InventoryCapabilities.WindowKind.CHEST, 27);
        runtime.observe(source.observe());
        check(runtime.moduleState(InventoryRuntime.Module.STEALER)
                == InventoryRuntime.ModuleState.OFF, "next window recovers fault");
        runtime.reportModuleToken(InventoryRuntime.Module.STEALER, "idle");
        check(runtime.moduleState(InventoryRuntime.Module.STEALER)
                == InventoryRuntime.ModuleState.IDLE, "recovered module reports normally");
    }

    private static final class FakeHud implements HudCapabilities.Context,
            HudCapabilities.SettingsView, HudCapabilities.WorldView,
            HudCapabilities.ScreenView, HudCapabilities.PlayerView,
            HudCapabilities.InventoryView, HudCapabilities.KeyState,
            HudCapabilities.FontView, HudCapabilities.Render,
            HudCapabilities.RuntimeReporter {
        final Path stateDir;
        boolean targetEnabled;
        boolean failSlots;
        int slotCalls;
        int fills;
        final List<String> texts = new ArrayList<String>();

        FakeHud(Path stateDir) {
            this.stateDir = stateDir;
        }

        @Override
        public HudCapabilities.SettingsView settings() {
            return this;
        }

        @Override
        public Path stateDir() {
            return stateDir;
        }

        @Override
        public HudCapabilities.WorldView world() {
            return this;
        }

        @Override
        public HudCapabilities.ScreenView screen() {
            return this;
        }

        @Override
        public HudCapabilities.PlayerView player() {
            return this;
        }

        @Override
        public HudCapabilities.InventoryView inventory() {
            return this;
        }

        @Override
        public List<HudCapabilities.PotionEffect> potions() {
            return new ArrayList<HudCapabilities.PotionEffect>();
        }

        @Override
        public HudCapabilities.KeyState keys() {
            return this;
        }

        @Override
        public HudCapabilities.FontView font() {
            return this;
        }

        @Override
        public HudCapabilities.Render render() {
            return this;
        }

        @Override
        public HudCapabilities.RuntimeReporter runtime() {
            return this;
        }

        @Override
        public boolean flag(String id, boolean fallback) {
            if ("hudInventory".equals(id)) {
                return true;
            }
            if ("hudTarget".equals(id)) {
                return targetEnabled;
            }
            return false;
        }

        @Override
        public String overlayKey() {
            return "RSHIFT";
        }

        @Override
        public int nameScale() {
            return 100;
        }

        @Override
        public boolean chinese() {
            return false;
        }

        @Override
        public boolean inWorld() {
            return true;
        }

        @Override
        public long id() {
            return 1L;
        }

        @Override
        public boolean ready() {
            return true;
        }

        @Override
        public boolean open() {
            return false;
        }

        @Override
        public HudCapabilities.Target target() {
            return targetEnabled
                    ? new HudCapabilities.Target("t", "Target", 20f, 20f, false) : null;
        }

        @Override
        public int armor() {
            return 0;
        }

        @Override
        public int food() {
            return 20;
        }

        @Override
        public List<HudCapabilities.Slot> slots() {
            slotCalls++;
            if (failSlots) {
                throw new RuntimeException("hud inventory slots boom");
            }
            List<HudCapabilities.Slot> slots = new ArrayList<HudCapabilities.Slot>();
            for (int i = 0; i < 36; i++) {
                slots.add(i == 0 ? new HudCapabilities.Slot("iitem", 2)
                        : new HudCapabilities.Slot("", 0));
            }
            return slots;
        }

        @Override
        public int selectedSlot() {
            return 0;
        }

        @Override
        public boolean focused() {
            return false;
        }

        @Override
        public boolean keyDown(int glfwKey) {
            return false;
        }

        @Override
        public boolean mouseDown(int glfwButton) {
            return false;
        }

        @Override
        public int textWidth(String text) {
            return text == null ? 0 : text.length() * 6;
        }

        @Override
        public int fontHeight() {
            return 9;
        }

        @Override
        public void fill(int x, int y, int w, int h, int color) {
            fills++;
        }

        @Override
        public void outline(int x, int y, int w, int h, int color) {
        }

        @Override
        public void text(String text, int x, int y, int color) {
            texts.add(text);
        }

        @Override
        public void centered(String text, int x, int y, int color) {
            texts.add(text);
        }

        @Override
        public void runtime(String id, String token) {
        }
    }

    private static void hudInventoryIsolation() {
        Path dir;
        try {
            dir = Files.createTempDirectory("nocturne-hud-guard-");
        } catch (java.io.IOException error) {
            throw new AssertionError(error);
        }
        FakeSource source = new FakeSource();
        FakeSink sink = new FakeSink();
        InventoryRuntime runtime = new InventoryRuntime(source, sink);
        source.open("hud-chest", 1, InventoryCapabilities.WindowKind.CHEST, 27);
        runtime.observe(source.observe());
        FakeHud context = new FakeHud(dir);
        context.targetEnabled = true;
        context.failSlots = true;
        HudCapabilities.InventoryGuard guard = new HudCapabilities.InventoryGuard() {
            @Override
            public boolean inventoryFaulted() {
                return runtime.isFaulted(InventoryRuntime.Module.HUD_INVENTORY);
            }

            @Override
            public void inventoryFault(RuntimeException error) {
                runtime.fault(InventoryRuntime.Module.HUD_INVENTORY, error, null);
            }
        };
        HudPresenter presenter = new HudPresenter(context, guard);
        presenter.render(640, 360);
        check(runtime.moduleState(InventoryRuntime.Module.HUD_INVENTORY)
                == InventoryRuntime.ModuleState.FAULT, "HUD inventory read fault isolated");
        check(runtime.faultCount(InventoryRuntime.Module.HUD_INVENTORY) == 1,
                "HUD inventory fault recorded once");
        check(context.texts.contains("Target"),
                "other HUD components render when inventory fails");
        check(context.slotCalls == 1, "inventory read attempted once before fault");
        presenter.render(640, 360);
        check(runtime.faultCount(InventoryRuntime.Module.HUD_INVENTORY) == 1,
                "faulted HUD inventory skipped on later frames");
        check(context.slotCalls == 1, "faulted inventory read not retried each frame");
        check(context.texts.contains("Target"),
                "target HUD still renders on later faulted frames");

        source.open("hud-chest-2", 2, InventoryCapabilities.WindowKind.CHEST, 27);
        runtime.observe(source.observe());
        check(runtime.moduleState(InventoryRuntime.Module.HUD_INVENTORY)
                == InventoryRuntime.ModuleState.OFF, "new window recovers HUD inventory");
        context.failSlots = false;
        context.targetEnabled = false;
        int fillsBefore = context.fills;
        presenter.render(640, 360);
        check(context.slotCalls == 2, "HUD inventory resumes reading after recovery");
        check(context.fills > fillsBefore + 30,
                "inventory component renders normally after recovery");
    }

    private static void productionHookOrderAndFocusRelease() {
        FakeSource source = new FakeSource();
        source.order = new ArrayList<String>();
        FakeSink sink = new FakeSink();
        InventoryRuntime runtime = new InventoryRuntime(source, sink);
        source.setPlayer(10, item("item.dirt", 10));
        source.open("inv-hook", 1, InventoryCapabilities.WindowKind.INVENTORY, 36);
        runtime.observe(source.observe()); // establish baseline before runner tick
        source.order.clear();

        final boolean[] pause = {true};
        final boolean[] released = {false};
        final boolean[] grabbed = {false};
        final boolean[] overlay = {false};
        OverlayFocusGuard guard = new OverlayFocusGuard(
                () -> pause[0],
                value -> pause[0] = value,
                () -> released[0] = true,
                () -> grabbed[0] = true);
        OverlayController controller = new OverlayController(new OverlayController.Link() {
            @Override
            public String overlayKey() {
                return "RSHIFT";
            }

            @Override
            public void overlay(boolean open) {
                overlay[0] = open;
            }

            @Override
            public void beforeOpen() {
                guard.beforeOpen();
            }

            @Override
            public void afterClose(boolean grabMouse) {
                guard.afterClose(grabMouse);
            }
        });
        controller.tick(true, false, true, true, false, false, false);
        check(overlay[0] && !pause[0] && released[0],
                "production overlay focus guard open path");

        final int[] cleanup = {0};
        runtime.registerReset(InventoryRuntime.Module.STEALER, () -> cleanup[0]++);
        runtime.registerReset(InventoryRuntime.Module.INV_MANAGER, () -> cleanup[0]++);
        InventoryTickRunner runner = new InventoryTickRunner(runtime);
        final long gen = runtime.generation();
        List<InventoryTickRunner.Task> tasks = new ArrayList<InventoryTickRunner.Task>();
        tasks.add(InventoryTickRunner.Task.isolated(InventoryRuntime.Module.STEALER,
                () -> {
                    source.order.add("stealer");
                    throw new RuntimeException("host module boom");
                }, () -> cleanup[0]++));
        tasks.add(InventoryTickRunner.Task.isolated(InventoryRuntime.Module.INV_MANAGER,
                () -> {
                    source.order.add("invmanager");
                    runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, "active");
                    check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen,
                            InventoryRuntime.WriteAction.CLICK, 10, 0, 0)
                            == InventoryRuntime.WriteResult.ACCEPTED,
                            "runner module can submit write");
                    check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER, gen,
                            InventoryRuntime.WriteAction.CLICK, 11, 0, 0)
                            == InventoryRuntime.WriteResult.ACCEPTED,
                            "runner module second write accepted");
                }, () -> cleanup[0]++));
        tasks.add(InventoryTickRunner.Task.guarded("killaura",
                () -> source.order.add("killaura")));
        runner.tick(source, tasks, () -> {
            controller.tick(true, false, true, false, false, false, false);
            source.order.add("focus");
        });
        check(source.order.equals(Arrays.asList("observe", "stealer", "invmanager",
                "killaura", "commit", "commit", "focus")),
                "production runner order survives isolated module fault");
        check(cleanup[0] == 1, "runner fault cleans only faulted module plan");
        check(runtime.moduleState(InventoryRuntime.Module.STEALER)
                == InventoryRuntime.ModuleState.FAULT, "runner fault module state FAULT");
        check(runtime.moduleState(InventoryRuntime.Module.INV_MANAGER)
                == InventoryRuntime.ModuleState.ACTIVE, "runner other module keeps running");
        check(!overlay[0] && pause[0] && grabbed[0],
                "production focus release/restore ran in runner finally on fault path");
        check(!runtime.confirmed().available(), "runner write awaits confirmation");
        source.setPlayer(10, InventoryCapabilities.Item.EMPTY);
        source.setPlayer(11, item("item.dirt", 10));
        runtime.observe(source.observe());
        check(runtime.confirmed().available()
                && runtime.confirmed().slot(11).count == 10,
                "runner submitted write confirms with exact final state");

        // Next window generation recovers the faulted module and permits fresh writes.
        source.open("inv-hook-2", 2, InventoryCapabilities.WindowKind.INVENTORY, 36);
        source.setPlayerAll(InventoryCapabilities.emptyPlayerSlots());
        source.setPlayer(20, apple(1));
        runtime.observe(source.observe());
        check(runtime.moduleState(InventoryRuntime.Module.STEALER)
                == InventoryRuntime.ModuleState.OFF, "next window recovers host fault");
        final boolean[] rerun = {false};
        check(runtime.runIsolated(InventoryRuntime.Module.STEALER, () -> rerun[0] = true)
                && rerun[0], "recovered module runs in next window");
    }

    private static void statesTokensAndDisabledWrites() {
        FakeSource source = new FakeSource();
        FakeSink sink = new FakeSink();
        InventoryRuntime runtime = new InventoryRuntime(source, sink);

        check(runtime.submit(InventoryRuntime.Owner.STEALER,
                InventoryRuntime.WriteAction.TAKE, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_WINDOW,
                "disabled/no-window write rejected");
        check(runtime.submit(InventoryRuntime.Owner.INV_MANAGER,
                InventoryRuntime.WriteAction.CLICK, 0, 0, 0)
                == InventoryRuntime.WriteResult.REJECTED_WINDOW,
                "disabled invmanager write rejected");
        check(runtime.commitTick() == 0 && source.writes.isEmpty(),
                "no disabled writes executed");

        runtime.reportModuleToken(InventoryRuntime.Module.STEALER, "idle");
        runtime.reportModuleToken(InventoryRuntime.Module.STEALER, "idle");
        runtime.reportModuleToken(InventoryRuntime.Module.STEALER, "active");
        runtime.reportModuleToken(InventoryRuntime.Module.STEALER, null);
        runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, "idle");
        runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, "active");
        runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, null);
        runtime.reportModuleToken(InventoryRuntime.Module.HUD_INVENTORY, "active");
        runtime.reportModuleToken(InventoryRuntime.Module.HUD_INVENTORY, null);
        check(sink.events.size() == 8, "runtime token events deduped");
        check(sink.events.get(0).equals("stealer:idle"), "stealer idle token");
        check(sink.events.get(1).equals("stealer:active"), "stealer active token");
        check(sink.events.get(2).equals("stealer:null"), "stealer null token");
        check(sink.events.get(3).equals("invManager:idle"), "invManager idle token");
        check(sink.events.get(4).equals("invManager:active"), "invManager active token");
        check(sink.events.get(5).equals("invManager:null"), "invManager null token");
        check(sink.events.get(6).equals("hudInventory:active"),
                "hudInventory active token");
        check(sink.events.get(7).equals("hudInventory:null"),
                "hudInventory cleared token");
        check(runtime.moduleState(InventoryRuntime.Module.HUD_INVENTORY)
                == InventoryRuntime.ModuleState.OFF, "hudInventory off state");

        runtime.reportModuleToken(InventoryRuntime.Module.INV_MANAGER, "no-material");
        check(runtime.moduleState(InventoryRuntime.Module.INV_MANAGER)
                == InventoryRuntime.ModuleState.NO_MATERIAL, "no-material state mapped");
        check(runtime.runtimeToken(InventoryRuntime.Module.INV_MANAGER).equals("no-material"),
                "no-material token preserved");

        runtime.fault(InventoryRuntime.Module.HUD_INVENTORY,
                new IllegalStateException("hud boom"), null);
        check(sink.last("hudInventory").equals("hudInventory:module-failed"),
                "fault emits explicit module-failed token");
        check(runtime.moduleState(InventoryRuntime.Module.HUD_INVENTORY)
                == InventoryRuntime.ModuleState.FAULT, "hud fault state");
        check("module-failed".equals(runtime.runtimeToken(
                InventoryRuntime.Module.HUD_INVENTORY)),
                "hud fault retains explicit token");
        source.open("hud-recover", 1, InventoryCapabilities.WindowKind.CHEST, 27);
        runtime.observe(source.observe());
        check(sink.last("hudInventory").equals("hudInventory:null"),
                "hud recovery clears fault token");
        check(runtime.moduleState(InventoryRuntime.Module.HUD_INVENTORY)
                == InventoryRuntime.ModuleState.OFF, "hud recovery resets state");
    }

    private static void itemNameClassification() {
        check("apple".equals(InventoryCapabilities.normalizeItemName("item.minecraft.apple")),
                "Fabric translation key normalizes to apple");
        check("apple".equals(InventoryCapabilities.normalizeItemName("item.apple")),
                "Forge unlocalized name normalizes to apple");
        check("apple".equals(InventoryCapabilities.normalizeItemName("Apple")),
                "display name normalizes to apple");
        check("diamond_sword".equals(
                InventoryCapabilities.normalizeItemName("item.minecraft.diamond_sword")),
                "diamond sword canonical path");
        check("diamond_sword".equals(
                InventoryCapabilities.normalizeItemName("minecraft:diamond_sword")),
                "registry id canonical path");
        check("stone".equals(InventoryCapabilities.normalizeItemName("block.minecraft.stone")),
                "block translation key canonical path");
        check("apple".equals(StealerPresenter.normalize("item.minecraft.apple")),
                "Stealer presenter normalizes Fabric apple");
        check("diamond_sword".equals(
                StealerPresenter.normalize("item.minecraft.diamond_sword")),
                "Stealer presenter normalizes Fabric diamond sword");
        check("apple".equals(InvManagerPresenter.normalize("item.apple")),
                "InvManager presenter normalizes Forge apple");
        check("potion".equals(StealerPresenter.normalize("item.minecraft.potion")),
                "Stealer presenter normalizes Fabric potion");
        InventoryCapabilities.Item forge = new InventoryCapabilities.Item(false, 1, 64, 0,
                "item.apple", "item.apple", "Apple", false);
        InventoryCapabilities.Item fabric = new InventoryCapabilities.Item(false, 1, 64, 0,
                "item.minecraft.apple", "item.minecraft.apple", "Apple", false);
        check("apple".equals(forge.name) && "apple".equals(fabric.name),
                "both hosts expose canonical item name");
        check(forge.key.equals(fabric.key) && "apple".equals(forge.key),
                "both hosts expose identical canonical item key");
        check("Apple".equals(forge.display), "display kept for HUD/log output");
        check(StealerPresenter.foodOrPotion("apple"),
                "canonical apple qualifies as food for Stealer");
        check(StealerPresenter.foodOrPotion(
                InventoryCapabilities.normalizeItemName("item.minecraft.apple")),
                "Fabric raw apple qualifies as food after normalization");
        check(!StealerPresenter.foodOrPotion("diamond_sword"),
                "diamond sword is not food");
        check(StealerPresenter.kindOf("diamond_sword")
                == nocturne.player.Stealer.Kind.SWORD,
                "canonical diamond sword classifies as sword");
        check(StealerPresenter.kindOf(InventoryCapabilities.normalizeItemName(
                "item.minecraft.diamond_sword"))
                == nocturne.player.Stealer.Kind.SWORD,
                "Fabric raw diamond sword classifies as sword");
    }
}
