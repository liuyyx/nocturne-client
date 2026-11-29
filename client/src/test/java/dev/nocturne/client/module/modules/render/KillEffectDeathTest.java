package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.NocturneClient;
import dev.nocturne.client.TestSupport;
import dev.nocturne.client.game.FakeMinecraft;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.game.TestMapping;
import dev.nocturne.client.mapping.ClassType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** 击杀效果必须由真实死亡状态触发，而不是实体离开视距。 */
class KillEffectDeathTest {
    static final class Vec {
        final double x = 2, y = 64, z = -3;
    }

    static final class Target {
        final int id = 7;
        float health = 20;
        int getId() { return id; }
        float getHealth() { return health; }
        Vec position() { return new Vec(); }
    }

    static final class World {
        final List<Object> entities = new ArrayList<Object>();
        List<Object> entitiesForRendering() { return entities; }
    }

    private NocturneClient client;
    private KillEffectModule module;
    private Target target;
    private World world;

    @BeforeEach
    void setUp() {
        TestSupport.resetClient();
        FakeMinecraft.reset();
        client = NocturneClient.boot(null);
        target = new Target();
        world = new World();
        world.entities.add(target);
        FakeMinecraft.instance.level = world;
        GameBridge bridge = new GameBridge(null, new TestMapping(FakeMinecraft.class)
                .classOverride(ClassType.ENTITY, Target.class)
                .classOverride(ClassType.LIVING_ENTITY, Target.class)
                .classOverride(ClassType.PLAYER, Target.class)
                .classOverride(ClassType.CLIENT_LEVEL, World.class));
        client.setGameBridge(bridge);
        module = (KillEffectModule) client.modules().get("Kill Effect");
        set("world", world);
        set("target", target);
        set("targetId", Integer.valueOf(7));
        set("targetSinceMs", Long.valueOf(System.currentTimeMillis()));
        set("positioned", Boolean.TRUE);
        set("x", Double.valueOf(2));
        set("y", Double.valueOf(64));
        set("z", Double.valueOf(-3));
    }

    @AfterEach
    void tearDown() {
        TestSupport.resetClient();
        FakeMinecraft.reset();
    }

    @Test
    void unloadingWithoutDeathDoesNotCreateAnEffect() throws Exception {
        module.onTick();
        assertEquals(Integer.valueOf(7), get("targetId"), "活体仍需继续观察");
        world.entities.clear();
        module.onTick();
        assertEquals(Integer.valueOf(-1), get("targetId"));
        for (double[] effect : effects()) assertEquals(0.0, effect[3], 0.0);
    }

    @Test
    void observedDeathCreatesOnlyOneEffect() throws Exception {
        target.health = 0;
        module.onTick();
        double created = effects()[0][3];
        assertNotEquals(0.0, created);
        assertEquals(Integer.valueOf(-1), get("targetId"));
        module.onTick();
        assertEquals(created, effects()[0][3], 0.0, "同一目标不能重复触发");
    }

    private double[][] effects() throws Exception {
        Field field = KillEffectModule.class.getDeclaredField("effects");
        field.setAccessible(true);
        return (double[][]) field.get(module);
    }

    private Object get(String name) throws Exception {
        Field field = KillEffectModule.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(module);
    }

    private void set(String name, Object value) {
        try {
            Field field = KillEffectModule.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(module, value);
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }
}
