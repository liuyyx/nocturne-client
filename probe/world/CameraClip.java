package nocturne.world;

/**
 * 1.8.9 第三人称相机碰撞采样（纯几何，无 Minecraft/GL 依赖）。
 * 1.8.9 third-person camera collision sampling (pure geometry, no Minecraft/GL).
 */
public final class CameraClip {
    // vanilla 1.8.9 orientCamera 的 ±0.1 偏移，同时作为防贴面安全余量。
    // Vanilla 1.8.9 orientCamera ±0.1 offsets, also the anti-clipping safety margin.
    public static final double OFFSET = 0.1;
    private static final int SAMPLES = 8;

    /** 返回从中心眼位到命中点的距离；未命中返回 NaN 或负数。 */
    /** Returns distance from the center eye to the hit point; NaN/negative means miss. */
    public interface Ray {
        double hitDistance(double x0, double y0, double z0, double x1, double y1, double z1);
    }

    private CameraClip() {
    }

    /** 第 index 个采样点的轴偏移，顺序与 vanilla 1.8.9 位掩码一致。 */
    /** Axis offset of sample index, matching vanilla 1.8.9 bit-mask order. */
    public static double offset(int index, int axis) {
        if (axis == 0) {
            return ((index & 1) * 2 - 1) * OFFSET;
        }
        if (axis == 1) {
            return (((index >> 1) & 1) * 2 - 1) * OFFSET;
        }
        return (((index >> 2) & 1) * 2 - 1) * OFFSET;
    }

    /**
     * 返回 vanilla 1.8.9 orientCamera 8 条 ±0.1 偏移射线的最小命中距离，上限为候选偏移长度。
     * 偏移端点与 vanilla 一致（终点 X 同样叠加 Z 偏移）；不额外投射中心射线。
     * Minimum hit distance over vanilla 1.8.9 orientCamera's 8 ±0.1 offset rays,
     * capped at the candidate offset length. Endpoints match vanilla (the end X
     * also includes the Z offset); no extra center ray is cast.
     */
    public static double distance(double ex, double ey, double ez,
                                  double ox, double oy, double oz, Ray ray) {
        double full = Math.sqrt(ox * ox + oy * oy + oz * oz);
        if (full <= 0.0) {
            return 0.0;
        }
        double best = full;
        for (int i = 0; i < SAMPLES; i++) {
            double dx = offset(i, 0);
            double dy = offset(i, 1);
            double dz = offset(i, 2);
            double hit = ray.hitDistance(ex + dx, ey + dy, ez + dz,
                    ex + ox + dx + dz, ey + oy + dy, ez + oz + dz);
            if (hit >= 0.0 && hit < best) {
                best = hit;
            }
        }
        return best;
    }
}
