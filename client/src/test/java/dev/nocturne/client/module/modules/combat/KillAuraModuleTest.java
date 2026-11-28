package dev.nocturne.client.module.modules.combat;

import dev.nocturne.client.NocturneClient;
import dev.nocturne.client.TestSupport;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.game.TestMapping;
import dev.nocturne.client.mapping.ClassType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class KillAuraModuleTest {
    private Game game;
    private Actor target;
    private KillAuraModule module;

    @BeforeEach
    void setUp() {
        TestSupport.resetClient();
        game = new Game();
        Game.instance = game;
        target = new Actor(2.0);
        game.level.target = target;
        game.player.hit = new Hit(target);
        TestMapping mapping = new TestMapping(Game.class)
                .classOverride(ClassType.ENTITY, Actor.class)
                .classOverride(ClassType.LIVING_ENTITY, Actor.class)
                .classOverride(ClassType.MOB, Actor.class)
                .classOverride(ClassType.PLAYER, Player.class)
                .classOverride(ClassType.VEC3, Point.class)
                .classOverride(ClassType.ENTITY_HIT_RESULT, Hit.class)
                .classOverride(ClassType.MULTI_PLAYER_GAME_MODE, GameMode.class)
                .methodDescriptorOverride(ClassType.MULTI_PLAYER_GAME_MODE, "attack",
                        MethodType.methodType(void.class, Player.class, Actor.class).toMethodDescriptorString());
        NocturneClient client = NocturneClient.boot(null);
        client.setGameBridge(new GameBridge(null, mapping));
        module = (KillAuraModule) client.modules().get("Kill Aura");
        module.setEnabled(true);
    }

    @AfterEach
    void tearDown() {
        Game.instance = null;
        TestSupport.resetClient();
    }

    @Test
    void hitSelectRequiresRayHitOnTheSelectedEntity() {
        game.player.hit = new Hit(new Actor(2.5));
        module.onTick();
        assertNoAttackOrSwing();

        game.player.hit = new Hit(target);
        module.onTick();
        assertSelectedTargetAttacked();
    }

    @Test
    void usingAnItemPausesAttackUntilThePlayerStops() {
        game.player.usingItem = true;
        module.onTick();
        assertNoAttackOrSwing();

        game.player.usingItem = false;
        module.onTick();
        assertSelectedTargetAttacked();
    }

    @Test
    void playerTargetIsAttackedWhenHitSelectDisabled() {
        usePlayerTarget(false);
        setHitSelect(false);
        module.onTick();
        assertSelectedTargetAttacked();
    }

    @Test
    void alliedPlayerIsNotAttackedWhenHitSelectDisabled() {
        usePlayerTarget(true);
        setHitSelect(false);
        module.onTick();
        assertNoAttackOrSwing();
    }

    private void usePlayerTarget(boolean allied) {
        target = new Player();
        game.level.target = target;
        game.player.hit = new Hit(target);
        game.player.team = new Object();
        target.team = new Object();
        game.player.allied = allied;
    }

    private void setHitSelect(boolean value) {
        for (dev.nocturne.client.value.Value<?> setting : module.values()) {
            if ("Hit Select".equals(setting.name())) {
                ((dev.nocturne.client.value.BooleanValue) setting).set(value);
                return;
            }
        }
        throw new AssertionError("Hit Select setting missing");
    }

    private void assertNoAttackOrSwing() {
        assertNull(game.gameMode.attacked);
        assertEquals(0, game.player.swings);
    }

    private void assertSelectedTargetAttacked() {
        assertSame(target, game.gameMode.attacked);
        assertEquals(1, game.player.swings);
    }

    static final class Game {
        static Game instance;
        public final Player player = new Player();
        public final Level level = new Level();
        public final GameMode gameMode = new GameMode();

        public static Game getInstance() {
            return instance;
        }
    }

    static final class Level {
        Actor target;

        public Object[] entitiesForRendering() {
            return new Object[]{target};
        }
    }

    static final class GameMode {
        Actor attacked;

        public void attack(Player player, Actor entity) {
            attacked = entity;
        }
    }

    static final class Player extends Actor {
        Player() {
            super(0.0);
        }
    }

    static class Actor {
        public float yRot;
        public float xRot;
        public boolean onGround = true;
        private final Point position;
        boolean usingItem;
        boolean allied;
        Object team;
        Hit hit;
        int swings;

        Actor(double z) {
            this.position = new Point(z);
        }

        public Point position() { return position; }
        public float getHealth() { return 20.0f; }
        public boolean isUsingItem() { return usingItem; }
        public Object getTeam() { return team; }
        public boolean isAlliedTo(Actor other) { return allied; }
        public Hit pick(double distance, float partialTicks, boolean fluid) { return hit; }
        public void swing() { swings++; }
    }

    static final class Point {
        public double x;
        public double y;
        public final double z;

        Point(double z) { this.z = z; }
    }

    static final class Hit {
        private final Actor actor;

        Hit(Actor actor) { this.actor = actor; }
        public Actor getEntity() { return actor; }
    }
}
