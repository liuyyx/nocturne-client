package nocturne;

/** Coordinates are normalized device coordinates until the final raster rounding. */
abstract class Markers {
    private static final int COLOR = 0xff22ffdd;

    final Settings settings;

    private boolean names = true;
    private boolean labelFailed;
    private int width;
    private int height;
    private double px;
    private double py;
    private double depth;

    Markers() {
        String directory = System.getenv("NOCTURNE_STATE");
        settings = directory == null ? null : new Settings(java.nio.file.Paths.get(directory));
        if (settings != null) {
            settings.start();
        }
    }

    final void begin(int width, int height) {
        this.width = width;
        this.height = height;
        if (settings != null) {
            setNames(settings.apply(names));
        }
    }

    final void toggleNames() {
        if (settings == null) {
            setNames(!names);
        }
    }

    private void setNames(boolean enabled) {
        if (enabled && !names) {
            labelFailed = false;
            if (settings != null) {
                settings.labelFailed(false);
            }
        }
        names = enabled;
    }

    abstract void project(double x, double y, double z);

    abstract void outline(int left, int top, int width, int height, int color);

    abstract void centered(String text, int x, int y, int color);

    abstract int fontHeight();

    final void projected(double x, double y, double z) {
        px = (1 + x) * width / 2;
        py = (1 - y) * height / 2;
        depth = z;
    }

    private boolean valid() {
        return depth >= -1 && depth <= 1 && Double.isFinite(px) && Double.isFinite(py);
    }

    static boolean fixture(String name) {
        return "Left".equals(name) || "Right".equals(name) || "Hidden".equals(name);
    }

    final double[] draw(String label, double x, double y, double z, double radius, double size) {
        if (width <= 0 || height <= 0) {
            return null;
        }
        double left = Double.POSITIVE_INFINITY;
        double top = Double.POSITIVE_INFINITY;
        double right = Double.NEGATIVE_INFINITY;
        double bottom = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 8; i++) {
            project(x + ((i & 1) == 0 ? -radius : radius),
                    y + ((i & 2) == 0 ? 0 : size),
                    z + ((i & 4) == 0 ? -radius : radius));
            if (!valid()) {
                return null;
            }
            left = Math.min(left, px);
            right = Math.max(right, px);
            top = Math.min(top, py);
            bottom = Math.max(bottom, py);
        }
        if (right <= left || bottom <= top) {
            return null;
        }
        int l = (int) Math.round(left);
        int t = (int) Math.round(top);
        int r = (int) Math.round(right);
        int b = (int) Math.round(bottom);
        outline(l, t, r - l, b - t, COLOR);
        double labelX = l;
        double labelTop = t - 12 - fontHeight();
        if (names) {
            project(x, y + size, z);
            if (valid()) {
                labelX = Math.round(px);
                labelTop = Math.round(py) - 12 - fontHeight();
                if (!labelFailed) {
                    try {
                        centered(label, (int) Math.round(px), (int) Math.round(py) - 12, COLOR);
                    } catch (RuntimeException error) {
                        labelFailed = true;
                        if (settings != null) {
                            settings.labelFailed(true);
                        }
                        System.err.println("[Nocturne] names failed; disable and enable to recover");
                        error.printStackTrace(System.err);
                    }
                }
            }
        }
        return new double[] {l, t, r, b, labelX, labelTop};
    }
}
