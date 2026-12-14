package probe.config;

/**
 * 同步生命周期状态机。所有方法均同步执行，监听器回调位于调用方线程，
 * 不重试，也不排队执行工作。
 * Synchronous lifecycle state machine. Every method is synchronized and every
 * listener callback runs on its caller's thread; no retries or work are queued.
 */
public final class Lifecycle {
    public enum State {
        DISABLED,
        READY,
        ACTIVE,
        FAILED
    }

    public interface Listener {
        void start();

        /** Receives the one-based update count for the current activation. */
        void update(int updates);

        void stop();
    }

    private final Listener listener;
    private State state = State.DISABLED;
    private RuntimeException failure;
    private boolean enabled;
    private boolean inWorld;
    private boolean paused;
    private int updates;

    public Lifecycle(Listener listener) {
        if (listener == null) {
            throw new NullPointerException("listener");
        }
        this.listener = listener;
    }

    public synchronized State state() {
        return state;
    }

    public synchronized RuntimeException failure() {
        return failure;
    }

    public synchronized State enable() {
        enabled = true;
        return reconcile();
    }

    public synchronized State disable() {
        enabled = false;
        paused = false;
        return reconcile();
    }

    public synchronized State enterWorld() {
        if (!inWorld) {
            paused = false;
        }
        inWorld = true;
        return reconcile();
    }

    public synchronized State leaveWorld() {
        inWorld = false;
        paused = false;
        return reconcile();
    }

    public synchronized State pause(boolean value) {
        paused = value;
        return reconcile();
    }

    /** 非活跃时返回零，否则返回本次激活内的新计数。 Returns zero while inactive, otherwise the new per-activation count. */
    public synchronized int update() {
        if (state != State.ACTIVE) {
            return 0;
        }
        try {
            listener.update(++updates);
            return updates;
        } catch (RuntimeException error) {
            fail(error);
            try {
                listener.stop();
            } catch (RuntimeException cleanup) {
                if (cleanup != error) {
                    error.addSuppressed(cleanup);
                }
            }
            return 0;
        }
    }

    /** 清除粘滞失败并显式尝试一次。 Clears a sticky failure and makes one explicit new attempt. */
    public synchronized State recover() {
        if (state != State.FAILED) {
            return state;
        }
        failure = null;
        state = enabled ? State.READY : State.DISABLED;
        return reconcile();
    }

    private State reconcile() {
        if (state == State.FAILED) {
            return state;
        }
        boolean shouldRun = enabled && inWorld && !paused;
        // 仅在活跃边沿启动、在非活跃边沿停止，并在每次激活时重置计数。
        // Start and stop only on activation edges, resetting the count for each activation.
        if (shouldRun && state != State.ACTIVE) {
            updates = 0;
            state = State.ACTIVE;
            try {
                listener.start();
            } catch (RuntimeException error) {
                fail(error);
            }
        } else if (!shouldRun) {
            boolean wasActive = state == State.ACTIVE;
            state = enabled ? State.READY : State.DISABLED;
            updates = 0;
            if (wasActive) {
                try {
                    listener.stop();
                } catch (RuntimeException error) {
                    fail(error);
                }
            }
        }
        return state;
    }

    private void fail(RuntimeException error) {
        failure = error;
        updates = 0;
        state = State.FAILED;
    }
}
