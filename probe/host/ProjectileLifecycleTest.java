package nocturne;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import nocturne.world.Trajectory;

/** Pure checks for shared projectile lifecycle tracking used by Fabric/Forge world layers. */
public final class ProjectileLifecycleTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static List<ProjectileLifecycle.Sample> samples(ProjectileLifecycle.Sample... items) {
        return items.length == 0 ? Collections.<ProjectileLifecycle.Sample>emptyList()
                : new ArrayList<>(Arrays.asList(items));
    }

    private static final class ProbeFixture {
        private boolean inGround = true;

        private boolean isLanded() {
            return inGround;
        }

        private boolean isInGround() {
            return inGround;
        }
    }

    private static void groundProbeResolutionAndFallback() {
        ProbeFixture fixture = new ProbeFixture();
        ProjectileLifecycle.GroundProbe fieldProbe =
                new ProjectileLifecycle.GroundProbe(ProbeFixture.class, "inGround", null);
        check(fieldProbe.available() && fieldProbe.read(fixture),
                "ground probe resolves boolean field");
        fixture.inGround = false;
        check(!fieldProbe.read(fixture), "ground probe reads field update");

        fixture.inGround = true;
        ProjectileLifecycle.GroundProbe methodProbe =
                new ProjectileLifecycle.GroundProbe(ProbeFixture.class, null, "isLanded");
        check(methodProbe.available() && methodProbe.read(fixture),
                "ground probe resolves boolean method");
        ProjectileLifecycle.GroundProbe fallback =
                new ProjectileLifecycle.GroundProbe(ProbeFixture.class, "missing", "isInGround");
        check(fallback.available() && fallback.read(fixture),
                "ground probe falls back from missing field to method");
        ProjectileLifecycle.GroundProbe missing =
                new ProjectileLifecycle.GroundProbe(ProbeFixture.class, "missing", null);
        check(!missing.available() && !missing.read(fixture),
                "missing ground probe reports unavailable without throwing");
    }

    public static void main(String[] args) {
        baselineIgnoresPreexistingProjectiles();
        arrowEndsOnceWhenLandedOrRemoved();
        kindsRemainIndependent();
        inactiveAndWorldSwitchResetTracking();
        groundProbeResolutionAndFallback();
        System.out.println("ProjectileLifecycleTest passed: " + checks + " checks");
    }

    private static void baselineIgnoresPreexistingProjectiles() {
        ProjectileLifecycle lifecycle = new ProjectileLifecycle();
        Object world = new Object();
        Object oldArrow = new Object();
        List<ProjectileLifecycle.Sample> present = samples(
                new ProjectileLifecycle.Sample(oldArrow, Trajectory.Kind.ARROW, 0, 0, 3));
        lifecycle.observe(world, Trajectory.Kind.ARROW, present);
        check(!lifecycle.ended(Trajectory.Kind.ARROW),
                "baseline observation does not report ended");
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(oldArrow, Trajectory.Kind.ARROW, 0, 0, 0)));
        check(!lifecycle.ended(Trajectory.Kind.ARROW),
                "pre-existing arrows landing do not clear a new preview");

        Object preGround = new Object();
        ProjectileLifecycle other = new ProjectileLifecycle();
        other.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(preGround, Trajectory.Kind.ARROW, 2, 0, 0, true)));
        other.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(preGround, Trajectory.Kind.ARROW, 2, 0, 0, true)));
        other.observe(world, Trajectory.Kind.ARROW, samples());
        check(!other.ended(Trajectory.Kind.ARROW),
                "pre-existing in-ground arrow baseline does not report ended");
    }

    private static void arrowEndsOnceWhenLandedOrRemoved() {
        ProjectileLifecycle lifecycle = new ProjectileLifecycle();
        Object world = new Object();
        Object arrow = new Object();
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples());
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(arrow, Trajectory.Kind.ARROW, 0, 0, 3)));
        check(!lifecycle.ended(Trajectory.Kind.ARROW), "flying arrow is not ended");
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(arrow, Trajectory.Kind.ARROW, 0, 0, 0)));
        check(lifecycle.ended(Trajectory.Kind.ARROW), "landed arrow reports ended");
        check(!lifecycle.ended(Trajectory.Kind.ARROW), "ended is consumed once");

        Object removed = new Object();
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(removed, Trajectory.Kind.ARROW, 0, 0, 2)));
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples());
        check(lifecycle.ended(Trajectory.Kind.ARROW), "vanished arrow reports ended");
        check(!lifecycle.ended(Trajectory.Kind.ARROW), "vanished ended consumed once");

        Object instant = new Object();
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(instant, Trajectory.Kind.ARROW, 0, 0, 0)));
        check(lifecycle.ended(Trajectory.Kind.ARROW),
                "new projectile already at rest reports ended");

        Object stuck = new Object();
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(stuck, Trajectory.Kind.ARROW, 0.05, 0.02, 0.04)));
        check(lifecycle.ended(Trajectory.Kind.ARROW),
                "stuck arrow with small residual motion reports ended");

        Object inGround = new Object();
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(inGround, Trajectory.Kind.ARROW, 2.5, 0.4, 1.0, true)));
        check(lifecycle.ended(Trajectory.Kind.ARROW),
                "in-ground arrow reports ended even with nonzero motion");
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(inGround, Trajectory.Kind.ARROW, 2.5, 0.4, 1.0, true)));
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples());
        check(!lifecycle.ended(Trajectory.Kind.ARROW),
                "disappearance after confirmed landing does not report twice");
    }

    private static void kindsRemainIndependent() {
        ProjectileLifecycle lifecycle = new ProjectileLifecycle();
        Object world = new Object();
        lifecycle.observe(world, Trajectory.Kind.SNOWBALL, samples());
        Object snowball = new Object();
        lifecycle.observe(world, Trajectory.Kind.SNOWBALL, samples(
                new ProjectileLifecycle.Sample(snowball, Trajectory.Kind.SNOWBALL, 0, 0, 1.5)));
        lifecycle.observe(world, Trajectory.Kind.SNOWBALL, samples());
        check(lifecycle.ended(Trajectory.Kind.SNOWBALL), "snowball end reported");
        check(!lifecycle.ended(Trajectory.Kind.ARROW), "snowball does not end arrow preview");

        lifecycle.observe(world, Trajectory.Kind.EGG, samples());
        Object egg = new Object();
        lifecycle.observe(world, Trajectory.Kind.EGG, samples(
                new ProjectileLifecycle.Sample(egg, Trajectory.Kind.EGG, 0, 0, 1.5)));
        lifecycle.observe(world, Trajectory.Kind.EGG, samples());
        check(lifecycle.ended(Trajectory.Kind.EGG), "egg end reported");

        lifecycle.observe(world, Trajectory.Kind.ENDER_PEARL, samples());
        Object pearl = new Object();
        lifecycle.observe(world, Trajectory.Kind.ENDER_PEARL, samples(
                new ProjectileLifecycle.Sample(pearl, Trajectory.Kind.ENDER_PEARL, 0, 0, 1.5)));
        lifecycle.observe(world, Trajectory.Kind.ENDER_PEARL, samples());
        check(lifecycle.ended(Trajectory.Kind.ENDER_PEARL), "ender pearl end reported");
        check(!lifecycle.ended(null), "null kind never reports ended");
    }

    private static void inactiveAndWorldSwitchResetTracking() {
        ProjectileLifecycle lifecycle = new ProjectileLifecycle();
        Object world = new Object();
        Object firstArrow = new Object();
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples());
        lifecycle.observe(world, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(firstArrow, Trajectory.Kind.ARROW, 0, 0, 3)));
        lifecycle.inactive(world);
        Object secondWorld = new Object();
        Object baselineArrow = new Object();
        lifecycle.observe(secondWorld, Trajectory.Kind.ARROW, samples(
                new ProjectileLifecycle.Sample(baselineArrow, Trajectory.Kind.ARROW, 0, 0, 3)));
        lifecycle.observe(secondWorld, Trajectory.Kind.ARROW, samples());
        check(!lifecycle.ended(Trajectory.Kind.ARROW),
                "inactive and world switch rebuild baseline without stale ended state");
    }
}
