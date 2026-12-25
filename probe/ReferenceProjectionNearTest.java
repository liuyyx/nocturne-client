package nocturne;

public final class ReferenceProjectionNearTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        check(ReferenceProjection.clearOfNearPlane(0, 0, 0, 0, 0,
                0, 0, 2, 0.3, 1, 0.2), "clear target accepted");
        check(!ReferenceProjection.clearOfNearPlane(0, 0, 0, 0, 0,
                0, 0, 0.4, 0.3, 1, 0.2), "near-plane corner rejected");
        check(!ReferenceProjection.clearOfNearPlane(0, 0, 0, 0, 0,
                0, 0, -2, 0.3, 1, 0.2), "behind-camera target rejected");
        check(ReferenceProjection.clearOfNearPlane(0, 0, 0, 90, 0,
                -2, 0, 0, 0.3, 1, 0.2), "yaw-rotated clear target accepted");
        check(!ReferenceProjection.clearOfNearPlane(0, 0, 0, 90, 0,
                -0.4, 0, 0, 0.3, 1, 0.2), "yaw-rotated near corner rejected");
        check(!ReferenceProjection.clearOfNearPlane(0, 0, 0, 0, 0,
                0, 0, 2, 0.3, 1, 1.9), "margin boundary rejected");
        System.out.println("ReferenceProjectionNearTest passed: " + checks + " checks");
    }
}
