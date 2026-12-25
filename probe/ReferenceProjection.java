package nocturne;

import java.nio.FloatBuffer;

/**
 * 独立的相机空间参考投影，不调用宿主投影或 GL。
 * Independent camera-space reference. No host projection or GL calls.
 */
final class ReferenceProjection {
    private ReferenceProjection() {
    }

    /**
     * 使用独立的列主序 OpenGL 变换，坐标为相对相机的世界位移。
     * Independent column-major OpenGL transform; coordinates are camera-relative world deltas.
     */
    static double[] boundsMatrix(int width, int height, FloatBuffer projection, FloatBuffer view,
            double x, double y, double z, double radius, double size, int fontHeight, double[] out) {
        double left = Double.POSITIVE_INFINITY;
        double top = left;
        double right = Double.NEGATIVE_INFINITY;
        double bottom = right;

        // 投影包围盒的八个角，再取屏幕空间极值。
        // Project all eight bounding-box corners, then take screen-space extrema.
        for (int i = 0; i < 8; i++) {
            double[] p = transform(projection, view, width, height,
                    x + ((i & 1) == 0 ? -radius : radius),
                    y + ((i & 2) == 0 ? 0 : size),
                    z + ((i & 4) == 0 ? -radius : radius));
            if (p == null) {
                return null;
            }
            left = Math.min(left, p[0]);
            right = Math.max(right, p[0]);
            top = Math.min(top, p[1]);
            bottom = Math.max(bottom, p[1]);
        }
        double[] label = transform(projection, view, width, height, x, y + size, z);
        if (label == null) {
            return null;
        }
        out[0] = left;
        out[1] = top;
        out[2] = right;
        out[3] = bottom;
        out[4] = label[0];
        out[5] = label[1] - 12 - fontHeight;
        return out;
    }

    private static double[] transform(FloatBuffer projection, FloatBuffer view,
            int viewWidth, int viewHeight, double x, double y, double z) {
        double vx = view.get(0) * x + view.get(4) * y + view.get(8) * z + view.get(12);
        double vy = view.get(1) * x + view.get(5) * y + view.get(9) * z + view.get(13);
        double vz = view.get(2) * x + view.get(6) * y + view.get(10) * z + view.get(14);
        double vw = view.get(3) * x + view.get(7) * y + view.get(11) * z + view.get(15);
        double cx = projection.get(0) * vx + projection.get(4) * vy
                + projection.get(8) * vz + projection.get(12) * vw;
        double cy = projection.get(1) * vx + projection.get(5) * vy
                + projection.get(9) * vz + projection.get(13) * vw;
        double cw = projection.get(3) * vx + projection.get(7) * vy
                + projection.get(11) * vz + projection.get(15) * vw;
        // 非正 W 位于相机后方或裁剪边界上，不能参与屏幕投影。
        // Non-positive W is behind the camera or on the clip boundary and must not be projected.
        if (cw <= 1e-6) {
            return null;
        }
        return new double[] {(1 + cx / cw) * viewWidth / 2, (1 - cy / cw) * viewHeight / 2};
    }

    /** 所有包围盒角点与标签是否都在相机前方 minForward 之外。 */
    /** Whether all bounding-box corners and the label are more than minForward ahead of the camera. */
    static boolean clearOfNearPlane(double cx, double cy, double cz, float yaw, float pitch,
            double x, double y, double z, double radius, double size, double minForward) {
        double yr = Math.toRadians(yaw);
        double pr = Math.toRadians(pitch);
        double fx = -Math.sin(yr) * Math.cos(pr);
        double fy = -Math.sin(pr);
        double fz = Math.cos(yr) * Math.cos(pr);
        for (int i = 0; i < 8; i++) {
            double dx = x + ((i & 1) == 0 ? -radius : radius) - cx;
            double dy = y + ((i & 2) == 0 ? 0 : size) - cy;
            double dz = z + ((i & 4) == 0 ? -radius : radius) - cz;
            if (dx * fx + dy * fy + dz * fz <= minForward) {
                return false;
            }
        }
        double dx = x - cx;
        double dy = y + size - cy;
        double dz = z - cz;
        return dx * fx + dy * fy + dz * fz > minForward;
    }

    /** out: left, top, right, bottom, labelX, labelTop; null means clipped. */
    static double[] bounds(int width, int height, float fov,
            double cx, double cy, double cz, float yaw, float pitch,
            double x, double y, double z, double radius, double size,
            int fontHeight, double[] out) {
        // 由视角构造右、前、上三个相机基向量。
        // Build the right, forward and up camera basis vectors from yaw and pitch.
        double yr = Math.toRadians(yaw);
        double pr = Math.toRadians(pitch);
        double sy = Math.sin(yr);
        double cyaw = Math.cos(yr);
        double sp = Math.sin(pr);
        double cp = Math.cos(pr);
        double rx = -cyaw;
        double rz = -sy;
        double fx = -sy * cp;
        double fy = -sp;
        double fz = cyaw * cp;
        // 上向量等于右向量叉乘前向量。 Up is right cross forward.
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;
        double tan = Math.tan(Math.toRadians(fov) / 2);
        double aspect = (double) width / height;
        double left = Double.POSITIVE_INFINITY;
        double top = left;
        double right = Double.NEGATIVE_INFINITY;
        double bottom = right;
        for (int i = 0; i < 8; i++) {
            double dx = x + ((i & 1) == 0 ? -radius : radius) - cx;
            double dy = y + ((i & 2) == 0 ? 0 : size) - cy;
            double dz = z + ((i & 4) == 0 ? -radius : radius) - cz;
            double forward = dx * fx + dy * fy + dz * fz;
            if (forward <= 1e-6) {
                return null;
            }
            double sx = dx * rx + dz * rz;
            double syScreen = dx * ux + dy * uy + dz * uz;
            double px = (1 + sx / (forward * tan * aspect)) * width / 2;
            double py = (1 - syScreen / (forward * tan)) * height / 2;
            left = Math.min(left, px);
            right = Math.max(right, px);
            top = Math.min(top, py);
            bottom = Math.max(bottom, py);
        }
        double dx = x - cx;
        double dy = y + size - cy;
        double dz = z - cz;
        double forward = dx * fx + dy * fy + dz * fz;
        if (forward <= 1e-6) {
            return null;
        }
        double labelX = (1 + (dx * rx + dz * rz) / (forward * tan * aspect)) * width / 2;
        double labelY = (1 - (dx * ux + dy * uy + dz * uz) / (forward * tan)) * height / 2;
        out[0] = left;
        out[1] = top;
        out[2] = right;
        out[3] = bottom;
        out[4] = labelX;
        out[5] = labelY - 12 - fontHeight;
        return out;
    }
}
