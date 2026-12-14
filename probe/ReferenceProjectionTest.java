package nocturne;

import java.nio.FloatBuffer;

public final class ReferenceProjectionTest {
    private static void near(double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-6) {
            throw new AssertionError(expected + " != " + actual);
        }
    }

    public static void main(String[] args) {
        double[] out = new double[6];
        double[] r = ReferenceProjection.bounds(100, 100, 90, 0, 0, 0, 0, 0,
                0, 0, 10, 1, 2, 16, out);
        near(400.0 / 9, r[0]);
        near(350.0 / 9, r[1]);
        near(500.0 / 9, r[2]);
        near(50, r[3]);
        near(50, r[4]);
        near(12, r[5]);

        r = ReferenceProjection.bounds(100, 100, 90, 0, 0, 0, 90, 0,
                -10, 0, 0, 1, 2, 16, out);
        near(50, r[4]);
        r = ReferenceProjection.bounds(100, 100, 90, 0, 0, 0, 0, 90,
                0, -10, 0, 1, 2, 16, out);
        near(50, r[4]);
        if (ReferenceProjection.bounds(100, 100, 90, 0, 0, 0, 0, 0,
                0, 0, -10, 1, 2, 16, out) != null) {
            throw new AssertionError("Behind camera accepted");
        }

        FloatBuffer projection = FloatBuffer.allocate(16);
        FloatBuffer view = FloatBuffer.allocate(16);
        view.put(0, 1);
        view.put(5, 1);
        view.put(10, 1);
        view.put(15, 1);
        view.put(14, -10);
        projection.put(0, 1);
        projection.put(5, 1);
        projection.put(10, -1);
        projection.put(11, -1);
        projection.put(14, -.1f);
        r = ReferenceProjection.boundsMatrix(100, 100, projection, view,
                0, 0, 0, 1, 2, 16, out);
        near(400.0 / 9, r[0]);
        near(350.0 / 9, r[1]);
        near(500.0 / 9, r[2]);
        near(50, r[3]);
        near(50, r[4]);
        near(12, r[5]);
        System.out.println("ReferenceProjectionTest: 5 tests passed");
    }
}
