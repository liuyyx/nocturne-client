package nocturne;

/** Regression for AABBs wholly outside the viewport. */
public final class MarkersTest extends Markers {
    private int boxes;
    private int labels;
    private boolean failLabel;
    @Override
    void project(double x, double y, double z) {
        projected(x, y, z);
    }

    @Override
    void outline(int left, int top, int width, int height, int color) {
        boxes++;
    }

    @Override
    void centered(String text, int x, int y, int color) {
        labels++;
        if (failLabel) {
            failLabel = false;
            throw new IllegalStateException("deliberate label failure");
        }
    }

    @Override
    int fontHeight() {
        return 16;
    }

    public static void main(String[] args) {
        MarkersTest markers = new MarkersTest();
        markers.begin(100, 100);
        double[] bounds = markers.draw("Left", 40, 0, 0, 1, 2);
        if (bounds[0] != 2000 || bounds[2] != 2100) {
            throw new AssertionError("Off-screen AABB was clamped");
        }
        int priorLabels = markers.labels;
        markers.failLabel = true;
        markers.draw("Left", 0, 0, 0, 1, 2);
        markers.begin(100, 100);
        markers.draw("Right", 0, 0, 0, 1, 2);
        if (markers.boxes != 3 || markers.labels != priorLabels + 1) {
            throw new AssertionError("Label failure must not stop boxes or retry labels");
        }
        markers.toggleNames();
        markers.toggleNames();
        markers.draw("Left", 0, 0, 0, 1, 2);
        if (markers.boxes != 4 || markers.labels != priorLabels + 2) {
            throw new AssertionError("Explicit re-enable must recover labels");
        }
        System.out.println("MarkersTest: off-screen bounds and label fault isolation passed");
    }
}
