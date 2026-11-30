package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.nocturne.client.event.AttackEvent;
import dev.nocturne.client.event.UseItemEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

/** 被其它模块取消的交互不能进入 ServerGuard 的观察/告警状态。 */
class ServerGuardCancelledTest {
    @Test void cancelledUseIsNotObserved() throws Exception {
        ServerGuardModule module = new ServerGuardModule();
        UseItemEvent event = new UseItemEvent(false);
        event.cancelled = true;
        invoke(module, "use", UseItemEvent.class, event);
        assertEquals(0L, get(module, "blockAt"));
    }

    @Test void cancelledAttackIsNotObserved() throws Exception {
        ServerGuardModule module = new ServerGuardModule();
        AttackEvent event = new AttackEvent(new Object(), true);
        event.cancelled = true;
        invoke(module, "attack", AttackEvent.class, event);
        assertNull(get(module, "target"));
        assertEquals(0L, get(module, "attackAt"));
    }

    private static void invoke(ServerGuardModule module, String name,
                               Class<?> parameter, Object argument) throws Exception {
        Method method = ServerGuardModule.class.getDeclaredMethod(name, parameter);
        method.setAccessible(true);
        method.invoke(module, argument);
    }

    private static Object get(ServerGuardModule module, String name) throws Exception {
        Field field = ServerGuardModule.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(module);
    }
}
