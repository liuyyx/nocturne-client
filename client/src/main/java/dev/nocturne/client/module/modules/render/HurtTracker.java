package dev.nocturne.client.module.modules.render;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 按实体跟踪受伤计时，只在真实上升沿报告一次命中。 */
final class HurtTracker {
    private final Map<UUID, HurtState> states = new HashMap<UUID, HurtState>();

    void clear() {
        states.clear();
    }

    boolean observe(UUID id, int hurtTime, int tick) {
        if (id == null) {
            return false;
        }
        HurtState state = states.get(id);
        if (state == null) {
            state = new HurtState();
            state.hurt = hurtTime;
            state.seen = tick;
            states.put(id, state);
            return false;
        }
        state.seen = tick;
        int previous = state.hurt;
        state.hurt = hurtTime;
        return hurtTime > previous;
    }

    void prune(int tick) {
        java.util.Iterator<HurtState> iterator = states.values().iterator();
        while (iterator.hasNext()) {
            if (tick - iterator.next().seen > 40) {
                iterator.remove();
            }
        }
    }

    private static final class HurtState {
        private int hurt;
        private int seen;
    }
}
