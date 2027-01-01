package nocturne;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import nocturne.world.NameTagStyle;
import nocturne.world.Trajectory;

/** Fabric 26.3 host bindings for the shared world presenter. */
final class WorldBindings implements WorldCapabilities.Context,
        WorldCapabilities.ScanOrigin, WorldCapabilities.Camera, WorldCapabilities.Entities,
        WorldCapabilities.BlockRay, WorldCapabilities.Render, WorldCapabilities.Player,
        WorldCapabilities.Projectiles, WorldCapabilities.World, WorldCapabilities.SettingsView,
        WorldCapabilities.RuntimeReporter {
    private final Host host;
    private final Minecraft game;
    private final ProjectileLifecycle projectileLifecycle = new ProjectileLifecycle();
    private static final ProjectileLifecycle.GroundProbe ARROW_IN_GROUND =
            new ProjectileLifecycle.GroundProbe(AbstractArrow.class, null, "isInGround");
    private final NameTagEntity nameTagEntity = new NameTagEntity();

    WorldBindings(Host host, Minecraft game) {
        this.host = host;
        this.game = game;
    }

    @Override
    public boolean flag(String id, boolean fallback) {
        return host.settings.flag(id, fallback);
    }

    @Override
    public void runtime(String id, String token) {
        host.settings.runtime(id, token);
    }

    @Override
    public WorldCapabilities.Camera camera() {
        return this;
    }

    @Override
    public WorldCapabilities.Entities entities() {
        return this;
    }

    @Override
    public WorldCapabilities.BlockRay blocks() {
        return this;
    }

    @Override
    public WorldCapabilities.Render render() {
        return this;
    }

    @Override
    public WorldCapabilities.Player player() {
        return this;
    }

    @Override
    public WorldCapabilities.World world() {
        return this;
    }

    @Override
    public WorldCapabilities.ScanOrigin scanOrigin() {
        return this;
    }

    @Override
    public double scanX() {
        return eyeX();
    }

    @Override
    public double scanY() {
        return eyeY();
    }

    @Override
    public double scanZ() {
        return eyeZ();
    }

    @Override
    public double eyeX() {
        return host.originX();
    }

    @Override
    public double eyeY() {
        return host.originY();
    }

    @Override
    public double eyeZ() {
        return host.originZ();
    }

    @Override
    public float yaw() {
        return host.currentYaw();
    }

    @Override
    public float pitch() {
        return host.currentPitch();
    }

    @Override
    public float fov() {
        return host.currentFov();
    }

    @Override
    public int thirdPersonView() {
        CameraType type = game.options.getCameraType();
        if (type == CameraType.FIRST_PERSON) {
            return 0;
        }
        if (type == CameraType.THIRD_PERSON_BACK) {
            return 1;
        }
        if (type == CameraType.THIRD_PERSON_FRONT) {
            return 2;
        }
        return -1;
    }

    @Override
    public List<WorldCapabilities.EntityView> entities(float partial) {
        List<WorldCapabilities.EntityView> result = new ArrayList<>();
        ClientLevel world = game.level;
        Player player = game.player;
        if (world == null) {
            return result;
        }
        for (Entity entity : world.entitiesForRendering()) {
            if (entity == player) {
                continue;
            }
            String rawName = entity.getName() == null ? "" : entity.getName().getString();
            boolean living = entity instanceof LivingEntity;
            boolean fixture = entity instanceof ArmorStand
                    && (Markers.fixture(rawName) || NameTagStyle.isFixture(rawName));
            if (!living && !fixture) {
                continue;
            }
            boolean visible = player != null && player.hasLineOfSight(entity);
            Vec3 p = entity.getPosition(partial);
            result.add(new WorldCapabilities.EntityView(entity.getId(), rawName,
                    living, fixture, false, p.x, p.y, p.z,
                    entity.getBbWidth(), entity.getBbHeight(), visible));
        }
        return result;
    }

    void forEachNameTagEntity(float partial, NameTagCapabilities.EntityVisitor visitor) {
        if (visitor == null) {
            return;
        }
        ClientLevel world = game.level;
        Player player = game.player;
        if (world == null) {
            return;
        }
        for (Entity entity : world.entitiesForRendering()) {
            String rawName = entity.getName() == null ? "" : entity.getName().getString();
            boolean living = entity instanceof LivingEntity;
            boolean fixture = entity instanceof ArmorStand
                    && (Markers.fixture(rawName) || NameTagStyle.isFixture(rawName));
            if (!living && !fixture) {
                continue;
            }
            boolean visible = player != null && player.hasLineOfSight(entity);
            Vec3 p = entity.getPosition(partial);
            nameTagEntity.set(rawName, living, fixture, entity == player,
                    p.x, p.y, p.z, entity.getBbWidth(), entity.getBbHeight(), visible);
            visitor.visit(nameTagEntity);
        }
    }

    @Override
    public WorldCapabilities.RayHit raycast(Object worldObj, double x0, double y0, double z0,
            double x1, double y1, double z1) {
        Level world = level(worldObj);
        Player player = game.player;
        if (world == null || player == null) {
            return null;
        }
        BlockHitResult hit = world.clip(new ClipContext(
                new Vec3(x0, y0, z0), new Vec3(x1, y1, z1),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit == null || hit.getType() == BlockHitResult.Type.MISS) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        Vec3 p = hit.getLocation();
        if (pos == null || p == null) {
            return null;
        }
        Direction side = hit.getDirection();
        String axis = side == null ? "NONE"
                : side.getAxis().name().toLowerCase(Locale.ROOT);
        return new WorldCapabilities.RayHit(pos.getX(), pos.getY(), pos.getZ(),
                p.x, p.y, p.z, axis);
    }

    @Override
    public int blockId(Object worldObj, int x, int y, int z) {
        Level world = level(worldObj);
        if (world == null) {
            return 0;
        }
        return Block.getId(world.getBlockState(new BlockPos(x, y, z)));
    }

    @Override
    public boolean isAir(Object worldObj, int x, int y, int z) {
        Level world = level(worldObj);
        return world == null || world.getBlockState(new BlockPos(x, y, z)).isAir();
    }

    @Override
    public boolean solid(Object worldObj, int x, int y, int z) {
        Level world = level(worldObj);
        if (world == null) {
            return true;
        }
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        return !state.getCollisionShape(world, pos).isEmpty();
    }

    @Override
    public String blockName(Object worldObj, int x, int y, int z) {
        Level world = level(worldObj);
        if (world == null) {
            return "";
        }
        Block block = world.getBlockState(new BlockPos(x, y, z)).getBlock();
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id == null ? "" : id.getPath();
    }

    private static Level level(Object worldObj) {
        return worldObj instanceof Level ? (Level) worldObj : null;
    }

    @Override
    public void project(double x, double y, double z) {
        host.project(x, y, z);
    }

    @Override
    public void outline(int x, int y, int w, int h, int color) {
        host.outline(x, y, w, h, color);
    }

    @Override
    public void centered(String text, int x, int y, int color) {
        host.centered(text, x, y, color);
    }

    @Override
    public void fill(int x, int y, int w, int h, int color) {
        host.fill(x, y, w, h, color);
    }

    @Override
    public int textWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return game.font == null ? text.length() * 6 : game.font.width(text);
    }

    @Override
    public int fontHeight() {
        return host.fontHeight();
    }

    @Override
    public double eyeX(float partial) {
        Player p = game.player;
        return p == null ? 0.0 : p.getEyePosition(partial).x;
    }

    @Override
    public double eyeY(float partial) {
        Player p = game.player;
        return p == null ? 0.0 : p.getEyePosition(partial).y;
    }

    @Override
    public double eyeZ(float partial) {
        Player p = game.player;
        return p == null ? 0.0 : p.getEyePosition(partial).z;
    }

    @Override
    public double x() {
        Player p = game.player;
        return p == null ? 0.0 : p.getX();
    }

    @Override
    public double y() {
        Player p = game.player;
        return p == null ? 0.0 : p.getY();
    }

    @Override
    public double z() {
        Player p = game.player;
        return p == null ? 0.0 : p.getZ();
    }

    @Override
    public float yaw(float partial) {
        Player p = game.player;
        return p == null ? 0.0f : p.getYRot(partial);
    }

    @Override
    public float pitch(float partial) {
        Player p = game.player;
        return p == null ? 0.0f : p.getXRot(partial);
    }

    @Override
    public Trajectory.Kind mainHandKind() {
        Player player = game.player;
        if (player == null) {
            return null;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        if (item == Items.BOW) {
            return Trajectory.Kind.ARROW;
        }
        if (item == Items.SNOWBALL) {
            return Trajectory.Kind.SNOWBALL;
        }
        if (item == Items.EGG) {
            return Trajectory.Kind.EGG;
        }
        if (item == Items.ENDER_PEARL) {
            return Trajectory.Kind.ENDER_PEARL;
        }
        return null;
    }

    @Override
    public WorldCapabilities.Projectiles projectiles() {
        return this;
    }

    @Override
    public boolean ended(Trajectory.Kind kind) {
        return observeProjectiles(kind);
    }

    @Override
    public void inactive() {
        projectileLifecycle.inactive(game.level);
    }

    private boolean observeProjectiles(Trajectory.Kind heldKind) {
        ClientLevel world = game.level;
        List<ProjectileLifecycle.Sample> samples = new ArrayList<>();
        if (world != null) {
            for (Entity entity : world.entitiesForRendering()) {
                Trajectory.Kind kind = projectileKind(entity);
                if (kind == null) {
                    continue;
                }
                Vec3 motion = entity.getDeltaMovement();
                boolean landed = kind == Trajectory.Kind.ARROW && ARROW_IN_GROUND.read(entity);
                samples.add(new ProjectileLifecycle.Sample(entity, kind,
                        motion.x, motion.y, motion.z, landed));
            }
        }
        projectileLifecycle.observe(world, heldKind, samples);
        return projectileLifecycle.ended(heldKind);
    }

    private static Trajectory.Kind projectileKind(Entity entity) {
        if (entity instanceof Arrow || entity instanceof SpectralArrow) {
            return Trajectory.Kind.ARROW;
        }
        if (entity instanceof Snowball) {
            return Trajectory.Kind.SNOWBALL;
        }
        if (entity instanceof ThrownEgg) {
            return Trajectory.Kind.EGG;
        }
        if (entity instanceof ThrownEnderpearl) {
            return Trajectory.Kind.ENDER_PEARL;
        }
        return null;
    }

    @Override
    public Object worldObject() {
        return game.level;
    }

    @Override
    public long generation() {
        return host.generation();
    }

    private static final class NameTagEntity implements NameTagCapabilities.EntityView {
        private String name = "";
        private boolean living;
        private boolean fixture;
        private boolean self;
        private double x;
        private double y;
        private double z;
        private double width;
        private double height;
        private boolean visible;

        void set(String name, boolean living, boolean fixture, boolean self,
                double x, double y, double z, double width, double height, boolean visible) {
            this.name = name == null ? "" : name;
            this.living = living;
            this.fixture = fixture;
            this.self = self;
            this.x = x;
            this.y = y;
            this.z = z;
            this.width = width;
            this.height = height;
            this.visible = visible;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public boolean living() {
            return living;
        }

        @Override
        public boolean fixture() {
            return fixture;
        }

        @Override
        public boolean self() {
            return self;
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

        @Override
        public double width() {
            return width;
        }

        @Override
        public double height() {
            return height;
        }

        @Override
        public boolean visible() {
            return visible;
        }
    }
}
