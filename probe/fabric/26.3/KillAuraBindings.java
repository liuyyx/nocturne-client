package nocturne;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import nocturne.combat.KillAura;

/** Fabric 26.3 host bindings for the shared Kill Aura presenter. */
final class KillAuraBindings implements KillAuraCapabilities.Context,
        KillAuraCapabilities.SettingsView, KillAuraCapabilities.PlayerView,
        KillAuraCapabilities.Entities, KillAuraCapabilities.Attack,
        KillAuraCapabilities.Render, KillAuraCapabilities.Camera,
        KillAuraCapabilities.RuntimeReporter, KillAuraCapabilities.Log,
        KillAuraCapabilities.WorldView, KillAuraCapabilities.ScreenView,
        KillAuraCapabilities.WindowView {
    private final Host host;
    private final Minecraft game;
    private final Settings settings;
    private final Map<Long, Entity> handles = new HashMap<>();

    KillAuraBindings(Host host, Minecraft game, Settings settings) {
        this.host = host;
        this.game = game;
        this.settings = settings;
    }

    @Override
    public KillAuraCapabilities.SettingsView settings() {
        return this;
    }

    @Override
    public KillAuraCapabilities.PlayerView player() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Entities entities() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Attack attack() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Render render() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Camera camera() {
        return this;
    }

    @Override
    public KillAuraCapabilities.RuntimeReporter runtime() {
        return this;
    }

    @Override
    public KillAuraCapabilities.Log log() {
        return this;
    }

    @Override
    public KillAuraCapabilities.WorldView world() {
        return this;
    }

    @Override
    public KillAuraCapabilities.ScreenView screen() {
        return this;
    }

    @Override
    public KillAuraCapabilities.WindowView window() {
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
    public double[] eye() {
        Player player = game.player;
        if (player == null) {
            return new double[] {0.0, 0.0, 0.0};
        }
        Vec3 eye = player.getEyePosition(1.0f);
        return new double[] {eye.x, eye.y, eye.z};
    }

    @Override
    public float playerYaw() {
        Player player = game.player;
        return player == null ? 0.0f : player.getYRot();
    }

    @Override
    public float playerPitch() {
        Player player = game.player;
        return player == null ? 0.0f : player.getXRot();
    }

    @Override
    public void setRotation(float yaw, float pitch) {
        Player player = game.player;
        if (player != null) {
            player.setYRot(yaw);
            player.setXRot(pitch);
        }
    }

    @Override
    public boolean usingItem() {
        Player player = game.player;
        return player != null && player.isUsingItem();
    }

    @Override
    public boolean spectator() {
        Player player = game.player;
        return player != null && player.isSpectator();
    }

    @Override
    public boolean inVehicle() {
        Player player = game.player;
        return player != null && player.getVehicle() != null;
    }

    @Override
    public boolean dead() {
        Player player = game.player;
        return player == null || player.getHealth() <= 0.0f;
    }

    @Override
    public float health() {
        Player player = game.player;
        return player == null ? 0.0f : player.getHealth();
    }

    @Override
    public int hitSelectTicks() {
        Player player = game.player;
        return player == null ? 0 : player.hurtTime;
    }

    @Override
    public void swingMainHand() {
        Player player = game.player;
        if (player != null) {
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        }
    }

    @Override
    public List<KillAuraCapabilities.EntityView> entities(float partial) {
        handles.clear();
        List<KillAuraCapabilities.EntityView> result = new ArrayList<>();
        Player player = game.player;
        if (game.level == null || player == null) {
            return result;
        }
        for (Entity entity : game.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity) || entity instanceof ArmorStand
                    || entity == player) {
                continue;
            }
            LivingEntity living = (LivingEntity) entity;
            long id = entity.getId();
            Vec3 p = entity.getPosition(partial);
            float hp = living.getHealth();
            result.add(new KillAuraCapabilities.EntityView(id, category(entity),
                    true, false, false, entity instanceof Player,
                    p.x, p.y, p.z, entity.getBbWidth(), entity.getBbHeight(), hp,
                    entity.isInvisible(), hp > 0.0f, living.hurtTime));
            handles.put(id, entity);
        }
        return result;
    }

    @Override
    public void clear() {
        handles.clear();
    }

    @Override
    public boolean visible(long entityId) {
        Entity entity = handles.get(entityId);
        Player player = game.player;
        return entity != null && player != null && player.hasLineOfSight(entity);
    }

    @Override
    public double[] position(long entityId, float partial) {
        Entity entity = handles.get(entityId);
        if (entity == null) {
            return null;
        }
        Vec3 p = entity.getPosition(partial);
        return new double[] {p.x, p.y, p.z};
    }

    @Override
    public boolean available() {
        return game.gameMode != null;
    }

    @Override
    public float health(long entityId) {
        Entity entity = handles.get(entityId);
        return entity instanceof LivingEntity ? ((LivingEntity) entity).getHealth() : 0.0f;
    }

    @Override
    public void attack(long entityId) {
        Entity entity = handles.get(entityId);
        Player player = game.player;
        MultiPlayerGameMode controller = game.gameMode;
        if (entity == null || player == null || controller == null) {
            return;
        }
        controller.attack(player, entity);
    }

    @Override
    public boolean hitSelectReady(long entityId) {
        Entity entity = handles.get(entityId);
        if (!(entity instanceof Player)) {
            return true;
        }
        Player player = game.player;
        return player != null
                && (((LivingEntity) entity).hurtTime <= 1 || player.hurtTime >= 6);
    }

    @Override
    public void outline(int x, int y, int w, int h, int color) {
        host.outline(x, y, w, h, color);
    }

    @Override
    public int fontHeight() {
        return host.fontHeight();
    }

    @Override
    public int width() {
        return host.currentWidth();
    }

    @Override
    public int height() {
        return host.currentHeight();
    }

    @Override
    public float partial() {
        return host.currentPartial();
    }

    @Override
    public float fov() {
        return host.currentFov();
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
    public void runtime(String id, String token) {
        settings.runtime(id, token);
    }

    @Override
    public void info(String message) {
        System.out.println(message);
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
    public boolean screenOpen() {
        return game.gui.screen() != null;
    }

    @Override
    public boolean focused() {
        return game.isWindowActive();
    }

    private static KillAura.Category category(Entity entity) {
        if (entity instanceof Player) {
            return KillAura.Category.PLAYER;
        }
        if (entity instanceof Villager) {
            return KillAura.Category.VILLAGER;
        }
        if (entity instanceof Animal) {
            return KillAura.Category.ANIMAL;
        }
        if (entity instanceof Monster) {
            return KillAura.Category.MONSTER;
        }
        return KillAura.Category.OTHER;
    }
}
