package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 覆盖层停用后不得保留跨世界的实体/方框快照。 */
class OverlayLifecycleTest {
    @Test void entityOverlaysClearCachesOnStop() throws Exception {
        TracersModule tracers = new TracersModule();
        Map<Object, Object> tracerCache = new IdentityHashMap<Object, Object>();
        tracerCache.put(new Object(), null);
        set(tracers, "cache", tracerCache);
        List<Object> tracerVisible = new ArrayList<Object>();
        tracerVisible.add(null);
        set(tracers, "visible", tracerVisible);
        tracers.onStop();
        assertTrue(tracerCache.isEmpty());
        assertTrue(tracerVisible.isEmpty());

        ItemEspModule items = new ItemEspModule();
        Map<Object, Object> itemCache = new IdentityHashMap<Object, Object>();
        itemCache.put(new Object(), null);
        set(items, "cache", itemCache);
        List<Object> itemVisible = new ArrayList<Object>();
        itemVisible.add(null);
        set(items, "visible", itemVisible);
        items.onStop();
        assertTrue(itemCache.isEmpty());
        assertTrue(itemVisible.isEmpty());
    }

    @Test void worldOverlaysDropSnapshotsOnStop() throws Exception {
        StorageEspModule storage = new StorageEspModule();
        List<Object> boxes = new ArrayList<Object>();
        boxes.add(null);
        set(storage, "boxes", boxes);
        storage.onStop();
        assertTrue(((List<?>) get(storage, "boxes")).isEmpty());

        SearchModule search = new SearchModule();
        List<Object> scanning = new ArrayList<Object>();
        scanning.add(new int[3]);
        set(search, "scanning", scanning);
        set(search, "found", new int[][]{{1, 2, 3}});
        search.onStop();
        assertTrue(scanning.isEmpty());
        assertEquals(0, ((int[][]) get(search, "found")).length);
    }

    @Test void espAndNametagsClearCachesOnStop() throws Exception {
        Esp2DModule esp = new Esp2DModule();
        Map<Object, Object> espCache = new IdentityHashMap<Object, Object>();
        espCache.put(new Object(), null);
        set(esp, "cache", espCache);
        List<Object> espVisible = new ArrayList<Object>();
        espVisible.add(null);
        set(esp, "visible", espVisible);
        esp.onStop();
        assertTrue(espCache.isEmpty());
        assertTrue(espVisible.isEmpty());

        NameTagsModule tags = new NameTagsModule();
        Map<Object, Object> tagCache = new IdentityHashMap<Object, Object>();
        tagCache.put(new Object(), null);
        set(tags, "cache", tagCache);
        List<Object> tagVisible = new ArrayList<Object>();
        tagVisible.add(null);
        set(tags, "visible", tagVisible);
        tags.onStop();
        assertTrue(tagCache.isEmpty());
        assertTrue(tagVisible.isEmpty());
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object get(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
