package dev.nocturne.client.bootstrap;

import dev.nocturne.bootstrap.GameplaySink;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 26.x state 关联必须取出一次即删除，且 panic 后不能重放实体。 */
class GameplayHookChamsStateTest {
    @BeforeEach
    @AfterEach
    void reset() {
        GameplayHook.kill();
        GameplayHook.install(null);
        GameplaySink.resetForTests();
        GameplayHook.resetFailureLogsForTests();
    }

    @Test
    void submitResolvesEntityOnceAndKeepsPrePostPairing() {
        List<String> events = new ArrayList<String>();
        GameplayHook.install(new GameplayHook.Sink() {
            @Override
            public void entityRender(Object entity, boolean post) {
                events.add((post ? "post:" : "pre:") + System.identityHashCode(entity));
            }
        });
        Object entity = new Object();
        Object state = new Object();
        GameplayHook.chamsExtract(entity, state);
        GameplayHook.chamsStatePre(state);
        GameplayHook.chamsPost();
        GameplayHook.chamsStatePre(state);
        GameplayHook.chamsPost();
        assertEquals(Arrays.asList("pre:" + System.identityHashCode(entity),
                "post:" + System.identityHashCode(entity)), events);
    }

    @Test
    void panicDropsUnsubmittedAssociations() {
        List<Object> entities = new ArrayList<Object>();
        GameplayHook.install(new GameplayHook.Sink() {
            @Override
            public void entityRender(Object entity, boolean post) {
                entities.add(entity);
            }
        });
        GameplayHook.chamsExtract(new Object(), new Object());
        GameplayHook.kill();
        GameplayHook.chamsStatePre(new Object());
        GameplayHook.chamsPost();
        assertEquals(0, entities.size());
    }
}
