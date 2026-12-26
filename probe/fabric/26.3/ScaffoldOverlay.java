package nocturne;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import nocturne.movement.Scaffold;

// Fabric 26.3 Scaffold 宿主适配；纯逻辑在 nocturne.movement.Scaffold。
// Fabric 26.3 Scaffold host adapter; pure logic lives in nocturne.movement.Scaffold.
final class ScaffoldOverlay {
    private final Settings settings;
    private final Scaffold model;
    private boolean enabled;
    private String state = "";
    private Object lastWorld;
    private int previousSlot = -1;

    ScaffoldOverlay(Settings settings) {
        this.settings = settings;
        this.model = new Scaffold(new Scaffold.Config());
        this.enabled = settings.flag("scaffold", false);
        syncConfig();
    }

    private void syncConfig() {
        model.config().placeDelayTicks =
                settings.number("scaffoldDelay", model.config().placeDelayTicks);
    }

    private static String runtimeToken(String state) {
        if ("active".equals(state)) {
            return "active";
        }
        if ("idle".equals(state)) {
            return "idle";
        }
        if ("no_material".equals(state)) {
            return "no-material";
        }
        if ("paused:screen".equals(state)) {
            return "paused-screen";
        }
        if ("paused:inactive".equals(state)) {
            return "paused-inactive";
        }
        return null;
    }

    private void transition(String next) {
        if (!next.equals(state)) {
            state = next;
            System.out.println("[Nocturne] scaffold state=" + state);
            settings.runtime("scaffold", runtimeToken(state));
        }
    }

    private void restoreSlot(Player player) {
        if (previousSlot < 0 || player == null) {
            previousSlot = -1;
            return;
        }
        player.getInventory().setSelectedSlot(previousSlot);
        previousSlot = -1;
    }

    private static String blockName(BlockItem item) {
        Block block = item.getBlock();
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        if (id != null) {
            return id.getPath();
        }
        String name = item.getDescriptionId();
        if (name.startsWith("block.minecraft.")) {
            return name.substring("block.minecraft.".length());
        }
        return name;
    }

    void tick(Minecraft game) {
        Object level = game.level;
        LocalPlayer player = game.player;
        if (level != null && player != null && !game.hasSingleplayerServer()) {
            model.cancel();
            restoreSlot(player);
            transition("unsupported");
            lastWorld = null;
            return;
        }
        boolean next = settings.flag("scaffold", false);
        if (next != enabled) {
            enabled = next;
            model.reset();
            restoreSlot(player);
            System.out.println("[Nocturne] scaffold enabled=" + enabled);
        }
        syncConfig();
        if (level != lastWorld) {
            lastWorld = level;
            model.reset();
            restoreSlot(player);
            System.out.println("[Nocturne] scaffold world changed");
        }
        if (!enabled) {
            transition("disabled");
            return;
        }
        if (level == null || player == null) {
            model.cancel();
            transition("idle");
            return;
        }
        if (game.gui.screen() != null) {
            model.cancel();
            restoreSlot(player);
            transition("paused:screen");
            return;
        }
        if (!game.isWindowActive()) {
            model.cancel();
            restoreSlot(player);
            transition("paused:inactive");
            return;
        }
        float yaw = player.getYRot();
        int quarter = (int) Math.round(yaw / 90.0) & 3;
        int dx = 0;
        int dz = 0;
        Direction face;
        if (quarter == 0) {
            dz = 1;
            face = Direction.SOUTH;
        } else if (quarter == 1) {
            dx = -1;
            face = Direction.WEST;
        } else if (quarter == 2) {
            dz = -1;
            face = Direction.NORTH;
        } else {
            dx = 1;
            face = Direction.EAST;
        }
        int px = (int) Math.floor(player.getX());
        int py = (int) Math.floor(player.getY()) - 1;
        int pz = (int) Math.floor(player.getZ());
        int tx = px + dx;
        int tz = pz + dz;
        BlockPos targetPos = new BlockPos(tx, py, tz);
        BlockPos supportPos = new BlockPos(px, py, pz);
        boolean targetAir = game.level.getBlockState(targetPos).isAir();
        boolean supportSolid = !game.level.getBlockState(supportPos).isAir();
        int slot = -1;
        ItemStack stack = null;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < 9; i++) {
            ItemStack candidate = inventory.getItem(i);
            if (candidate.isEmpty() || candidate.getCount() <= 0) {
                continue;
            }
            Item item = candidate.getItem();
            if (!(item instanceof BlockItem)) {
                continue;
            }
            BlockItem blockItem = (BlockItem) item;
            if (!model.blacklisted(blockName(blockItem))) {
                slot = i;
                stack = candidate;
                break;
            }
        }
        if (slot < 0) {
            restoreSlot(player);
            model.step(System.currentTimeMillis(), true, false, targetAir, supportSolid, null);
            transition("no_material");
            return;
        }
        transition("active");
        long now = System.currentTimeMillis();
        Scaffold.Candidate candidate = targetAir && supportSolid
                ? new Scaffold.Candidate(tx, py, tz, px, py, pz, quarter) : null;
        Scaffold.Action action = model.step(now, true, true, targetAir, supportSolid, candidate);
        if (action == Scaffold.Action.NO_MATERIAL) {
            restoreSlot(player);
            transition("no_material");
            return;
        }
        if (action != Scaffold.Action.PLACE) {
            return;
        }
        int current = inventory.getSelectedSlot();
        if (previousSlot < 0) {
            previousSlot = current;
        }
        if (current != slot) {
            inventory.setSelectedSlot(slot);
        }
        int before = stack.getCount();
        double hitX = px + 0.5
                + (face == Direction.EAST ? 0.5
                : face == Direction.WEST ? -0.5 : 0.0);
        double hitY = py + 0.5;
        double hitZ = pz + 0.5
                + (face == Direction.SOUTH ? 0.5
                : face == Direction.NORTH ? -0.5 : 0.0);
        BlockHitResult hit = new BlockHitResult(new Vec3(hitX, hitY, hitZ), face,
                supportPos, false);
        boolean ok = false;
        if (game.gameMode != null) {
            InteractionResult result = game.gameMode.useItemOn(player,
                    InteractionHand.MAIN_HAND, hit);
            ok = result != null && result.consumesAction();
        }
        ItemStack afterStack = inventory.getItem(slot);
        int after = afterStack.isEmpty() ? 0 : afterStack.getCount();
        System.out.println("[Nocturne] scaffold place x=" + tx + " y=" + py + " z=" + tz
                + " slot=" + slot + " before=" + before + " after=" + after
                + " ok=" + ok + " placed=" + model.placedCount());
    }
}
