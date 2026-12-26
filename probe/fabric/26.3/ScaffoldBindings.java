package nocturne;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Fabric 26.3 host bindings for the shared Scaffold presenter. */
final class ScaffoldBindings implements ScaffoldCapabilities.Context,
        ScaffoldCapabilities.SettingsView, ScaffoldCapabilities.PlayerView,
        ScaffoldCapabilities.InventoryView, ScaffoldCapabilities.WorldView,
        ScaffoldCapabilities.Placement, ScaffoldCapabilities.ScreenView,
        ScaffoldCapabilities.WindowView, ScaffoldCapabilities.RuntimeReporter,
        ScaffoldCapabilities.Log {
    private final Minecraft game;
    private final Settings settings;

    ScaffoldBindings(Minecraft game, Settings settings) {
        this.game = game;
        this.settings = settings;
    }

    @Override
    public ScaffoldCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.PlayerView player() {
        return this;
    }

    @Override
    public ScaffoldCapabilities.InventoryView inventory() {
        return this;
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
    public boolean flag(String id, boolean fallback) {
        return settings.flag(id, fallback);
    }

    @Override
    public int number(String id, int fallback) {
        return settings.number(id, fallback);
    }

    @Override
    public boolean present() {
        return game.player != null;
    }

    @Override
    public float yaw() {
        LocalPlayer player = game.player;
        return player == null ? 0.0f : player.getYRot();
    }

    @Override
    public double x() {
        LocalPlayer player = game.player;
        return player == null ? 0.0 : player.getX();
    }

    @Override
    public double y() {
        LocalPlayer player = game.player;
        return player == null ? 0.0 : player.getY();
    }

    @Override
    public double z() {
        LocalPlayer player = game.player;
        return player == null ? 0.0 : player.getZ();
    }

    @Override
    public ScaffoldCapabilities.Slot slot(int index) {
        LocalPlayer player = game.player;
        if (player == null) {
            return new ScaffoldCapabilities.Slot(true, 0, false, "");
        }
        ItemStack stack = player.getInventory().getItem(index);
        if (stack == null || stack.isEmpty() || stack.getCount() <= 0) {
            return new ScaffoldCapabilities.Slot(true, 0, false, "");
        }
        int count = stack.getCount();
        Item item = stack.getItem();
        if (!(item instanceof BlockItem)) {
            return new ScaffoldCapabilities.Slot(false, count, false, "");
        }
        return new ScaffoldCapabilities.Slot(false, count, true, blockName((BlockItem) item));
    }

    @Override
    public int selectedSlot() {
        LocalPlayer player = game.player;
        return player == null ? -1 : player.getInventory().getSelectedSlot();
    }

    @Override
    public void setSelectedSlot(int slot) {
        LocalPlayer player = game.player;
        if (player != null) {
            player.getInventory().setSelectedSlot(slot);
        }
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

    @Override
    public Object worldObject() {
        return game.level;
    }

    @Override
    public boolean singleplayer() {
        return game.hasSingleplayerServer();
    }

    @Override
    public boolean blockAir(int x, int y, int z) {
        if (game.level == null) {
            return true;
        }
        return game.level.getBlockState(new BlockPos(x, y, z)).isAir();
    }

    @Override
    public boolean available() {
        return game.gameMode != null;
    }

    @Override
    public boolean place(double hitX, double hitY, double hitZ, int face,
            int supportX, int supportY, int supportZ) {
        LocalPlayer player = game.player;
        MultiPlayerGameMode controller = game.gameMode;
        if (player == null || controller == null) {
            return false;
        }
        BlockHitResult hit = new BlockHitResult(new Vec3(hitX, hitY, hitZ), face(face),
                new BlockPos(supportX, supportY, supportZ), false);
        InteractionResult result = controller.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        return result != null && result.consumesAction();
    }

    private static Direction face(int face) {
        if (face == ScaffoldCapabilities.Placement.FACE_SOUTH) {
            return Direction.SOUTH;
        }
        if (face == ScaffoldCapabilities.Placement.FACE_WEST) {
            return Direction.WEST;
        }
        if (face == ScaffoldCapabilities.Placement.FACE_NORTH) {
            return Direction.NORTH;
        }
        return Direction.EAST;
    }

    @Override
    public boolean screenOpen() {
        return game.gui.screen() != null;
    }

    @Override
    public boolean focused() {
        return game.isWindowActive();
    }

    @Override
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
    }
}
