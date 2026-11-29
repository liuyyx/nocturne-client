package dev.nocturne.client.module.modules.render.hud;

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
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 胜利横幅必须由真实死亡触发，实体卸载不得触发。 */
class VictoryBannerDeathTest {
    static final class Vec {
        final double x = 1, y = 64, z = 1;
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
    private VictoryBannerElementModule module;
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
        module = (VictoryBannerElementModule) client.modules().get("Victory Banner");
        set("world", world);
        set("target", target);
        set("targetId", Integer.valueOf(7));
        set("started", Long.valueOf(0));
    }

    @AfterEach
    void tearDown() {
        TestSupport.resetClient();
        FakeMinecraft.reset();
    }

    @Test
    void livingOrUnloadedTargetDoesNotStartTheBanner() throws Exception {
        module.onTick();
        assertEquals(0L, started());
        set("target", target);
        set("targetId", Integer.valueOf(7));
        world.entities.clear();
        module.onTick();
        assertEquals(0L, started(), "离开视距不能冒充胜利");
    }

    @Test
    void observedDeathStartsTheBanner() throws Exception {
        target.health = 0;
        module.onTick();
        assertTrue(started() > 0L);
        assertEquals(-1, get("targetId"));
    }

    private long started() throws Exception {
        return ((Long) get("started")).longValue();
    }

    private Object get(String name) throws Exception {
        Field field = VictoryBannerElementModule.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(module);
    }

    private void set(String name, Object value) {
        try {
            Field field = VictoryBannerElementModule.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(module, value);
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }
}
