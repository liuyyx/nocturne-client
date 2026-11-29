package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class HurtTrackerTest {
    @Test void reportsOnlyRisingHurtEdges() {
        HurtTracker tracker = new HurtTracker();
        UUID id = UUID.randomUUID();

        assertFalse(tracker.observe(id, 0, 1));
        assertTrue(tracker.observe(id, 20, 2));
        assertFalse(tracker.observe(id, 19, 3));
        assertFalse(tracker.observe(id, 0, 4));
        assertTrue(tracker.observe(id, 20, 5));
        assertFalse(tracker.observe(id, 20, 6));
    }

    @Test void ignoresExistingDamageWhenEntityFirstSeen() {
        HurtTracker tracker = new HurtTracker();
        UUID id = UUID.randomUUID();

        assertFalse(tracker.observe(id, 15, 1));
        assertFalse(tracker.observe(id, 14, 2));
        assertTrue(tracker.observe(id, 20, 3));
    }

    @Test void ignoresMissingIdentity() {
        HurtTracker tracker = new HurtTracker();

        assertFalse(tracker.observe(null, 20, 1));
    }

    @Test void forgetsEntitiesThatLeftTheWorld() {
        HurtTracker tracker = new HurtTracker();
        UUID id = UUID.randomUUID();

        assertFalse(tracker.observe(id, 0, 1));
        tracker.prune(42);
        assertFalse(tracker.observe(id, 0, 43));
        assertTrue(tracker.observe(id, 20, 44));
    }
}
