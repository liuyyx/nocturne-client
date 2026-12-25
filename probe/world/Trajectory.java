package nocturne.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Deterministic 1.8.9 projectile integration, independent of Minecraft classes. */
public final class Trajectory {
    public enum Kind {
        ARROW(0.99, 0.05),
        SNOWBALL(0.99, 0.03),
        EGG(0.99, 0.03),
        ENDER_PEARL(0.99, 0.03);

        public final double drag;
        public final double gravity;

        Kind(double drag, double gravity) {
            this.drag = drag;
            this.gravity = gravity;
        }
    }

    public static final class Hit {
        public final double x;
        public final double y;
        public final double z;
        public final String axis;

        public Hit(double x, double y, double z, String axis) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.axis = axis;
        }
    }

    public interface Collision {
        /** Raycast from the previous point to the next point; null when clear. */
        Hit cast(double x0, double y0, double z0, double x1, double y1, double z1);
    }

    public static final class Result {
        public final double x;
        public final double y;
        public final double z;
        public final int ticks;
        public final String axis;
        public final List<double[]> path;

        Result(double x, double y, double z, int ticks, String axis, List<double[]> path) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.ticks = ticks;
            this.axis = axis;
            this.path = Collections.unmodifiableList(path);
        }
    }

    private Trajectory() {
    }

    public static Result simulate(Kind kind, double x, double y, double z,
                                  double mx, double my, double mz, Collision collision) {
        return simulate(kind, x, y, z, mx, my, mz, collision, 400);
    }

    public static Result simulate(Kind kind, double x, double y, double z,
                                  double mx, double my, double mz, Collision collision, int maxTicks) {
        List<double[]> path = new ArrayList<>();
        path.add(new double[] {x, y, z});
        for (int tick = 0; tick < maxTicks; tick++) {
            double nx = x + mx;
            double ny = y + my;
            double nz = z + mz;
            Hit hit = collision == null ? null : collision.cast(x, y, z, nx, ny, nz);
            if (hit != null) {
                path.add(new double[] {hit.x, hit.y, hit.z});
                return new Result(hit.x, hit.y, hit.z, tick, hit.axis, path);
            }
            x = nx;
            y = ny;
            z = nz;
            path.add(new double[] {x, y, z});
            mx *= kind.drag;
            my *= kind.drag;
            mz *= kind.drag;
            my -= kind.gravity;
            if (Math.abs(mx) + Math.abs(my) + Math.abs(mz) < 1e-7) {
                break;
            }
        }
        return new Result(x, y, z, maxTicks, "NONE", path);
    }

    /** A preview owns only its own current ray; cancel leaves no stale points. */
    public static final class Preview {
        private boolean active;
        private Kind kind;
        private Result result;

        public void aim(Kind kind, double x, double y, double z,
                        double mx, double my, double mz, Collision collision) {
            aim(kind, x, y, z, mx, my, mz, collision, 400);
        }

        public void aim(Kind kind, double x, double y, double z,
                        double mx, double my, double mz, Collision collision, int maxTicks) {
            this.kind = kind;
            this.result = simulate(kind, x, y, z, mx, my, mz, collision, maxTicks);
            this.active = true;
        }

        public void cancel() {
            active = false;
            kind = null;
            result = null;
        }

        public boolean active() {
            return active;
        }

        public Kind kind() {
            return kind;
        }

        public Result result() {
            return result;
        }
    }
}
