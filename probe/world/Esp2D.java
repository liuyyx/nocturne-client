package nocturne.world;

/** Pure 2D screen-space clipping and visibility gate for ESP boxes. */
public final class Esp2D {
    private Esp2D() {
    }

    public enum Visibility {
        VISIBLE,
        OCCLUDED,
        UNKNOWN
    }

    /**
     * Clip a projected AABB to the viewport. Returns {left, top, right, bottom} or null.
     * Invalid/near/behind projections are rejected before this call; this also rejects
     * boxes that would cover the whole viewport (a near-camera stretch, not a real box).
     */
    public static int[] clip(double left, double top, double right, double bottom,
                             int viewportWidth, int viewportHeight) {
        if (viewportWidth <= 0 || viewportHeight <= 0
                || !Double.isFinite(left) || !Double.isFinite(top)
                || !Double.isFinite(right) || !Double.isFinite(bottom)) {
            return null;
        }
        if (right <= left || bottom <= top) {
            return null;
        }
        double rawW = right - left;
        double rawH = bottom - top;
        double maxSpan = Math.max(viewportWidth, viewportHeight) * 4.0;
        if (rawW > maxSpan || rawH > maxSpan) {
            return null;
        }
        double l = Math.max(0.0, left);
        double t = Math.max(0.0, top);
        double r = Math.min(viewportWidth, right);
        double b = Math.min(viewportHeight, bottom);
        if (r <= l || b <= t) {
            return null;
        }
        // A box wider and higher than the whole viewport is not a thin target outline.
        if (rawW >= viewportWidth && rawH >= viewportHeight) {
            return null;
        }
        return new int[] {(int) Math.round(l), (int) Math.round(t),
            (int) Math.round(r), (int) Math.round(b)};
    }

    public static boolean renderable(Visibility visibility, boolean enabled) {
        return enabled && visibility == Visibility.VISIBLE;
    }
}
