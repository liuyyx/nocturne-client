package dev.nocturne.client.module.modules.render;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** JumpCircle 的纯状态机：跟踪最后站立点，只在真实离地沿返回一次生成快照。 */
final class JumpTracker {
    private final Map<UUID, GroundState> ground = new HashMap<UUID, GroundState>();

    void clear() {
        ground.clear();
    }

    void prune(int tick) {
        java.util.Iterator<GroundState> iterator = ground.values().iterator();
        while (iterator.hasNext()) {
            if (tick - iterator.next().seen > 40) {
                iterator.remove();
            }
        }
    }

    /** 首次采样不生成；current=true 时只刷新最后站立坐标，current=false 时检查离地沿。 */
    GroundState observe(UUID id, boolean current, boolean positionAvailable,
                        double x, double y, double z, int tick) {
        if (id == null) {
            return null;
        }
        GroundState state = ground.get(id);
        if (state == null) {
            state = new GroundState();
            state.ground = current;
            state.seen = tick;
            if (current) {
                state.update(positionAvailable, x, y, z);
            }
            ground.put(id, state);
            return null;
        }
        state.seen = tick;
        boolean previous = state.ground;
        state.ground = current;
        if (current) {
            state.update(positionAvailable, x, y, z);
            return null;
        }
        return previous && state.positionValid ? state : null;
    }

    static final class GroundState {
        private boolean ground;
        private boolean positionValid;
        private double x;
        private double y;
        private double z;
        private int seen;

        private void update(boolean available, double x, double y, double z) {
            if (!available) {
                return;
            }
            this.x = x;
            this.y = Math.floor(y) + .001;
            this.z = z;
            positionValid = true;
        }

        double x() {
            return x;
        }

        double y() {
            return y;
        }

        double z() {
            return z;
        }
    }
}
