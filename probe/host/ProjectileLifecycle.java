package nocturne;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nocturne.world.Trajectory;

/**
 * Shared projectile lifecycle tracking for world trajectory previews.
 * Hosts only provide identity handles, kinds and motion; state/business stays here.
 */
public final class ProjectileLifecycle {
    private static final double STILL_MOTION = 0.25;

    private final Map<Object, Trajectory.Kind> tracked = new IdentityHashMap<>();
    private final Set<Object> seen = Collections.newSetFromMap(
            new IdentityHashMap<Object, Boolean>());
    private final Set<Trajectory.Kind> ended = EnumSet.noneOf(Trajectory.Kind.class);
    private Object world;
    private Trajectory.Kind held;
    private boolean baseline;

    public static final class Sample {
        final Object handle;
        final Trajectory.Kind kind;
        final double motionX;
        final double motionY;
        final double motionZ;
        final boolean landed;

        public Sample(Object handle, Trajectory.Kind kind,
                double motionX, double motionY, double motionZ) {
            this(handle, kind, motionX, motionY, motionZ, false);
        }

        public Sample(Object handle, Trajectory.Kind kind,
                double motionX, double motionY, double motionZ, boolean landed) {
            this.handle = handle;
            this.kind = kind;
            this.motionX = motionX;
            this.motionY = motionY;
            this.motionZ = motionZ;
            this.landed = landed;
        }
    }

    /** Host-side adapter for version-specific in-ground flags; pure reflection, cached once. */
    public static final class GroundProbe {
        private final Field field;
        private final Method method;

        public GroundProbe(Class<?> owner, String fieldName, String methodName) {
            Field resolvedField = null;
            Method resolvedMethod = null;
            if (fieldName != null) {
                try {
                    resolvedField = owner.getDeclaredField(fieldName);
                    resolvedField.setAccessible(true);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    resolvedField = null;
                }
            }
            if (methodName != null) {
                try {
                    resolvedMethod = owner.getDeclaredMethod(methodName);
                    resolvedMethod.setAccessible(true);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    resolvedMethod = null;
                }
            }
            this.field = resolvedField;
            this.method = resolvedMethod;
            if (!available() && (fieldName != null || methodName != null)) {
                System.err.println("[Nocturne] projectile ground probe unavailable: "
                        + owner.getName() + " field=" + fieldName + " method=" + methodName);
            }
        }

        public boolean available() {
            return field != null || method != null;
        }

        public boolean read(Object target) {
            if (field != null) {
                try {
                    return field.getBoolean(target);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // Fall through to the method fallback when both are supplied.
                }
            }
            if (method != null) {
                try {
                    Object value = method.invoke(target);
                    return value instanceof Boolean && ((Boolean) value).booleanValue();
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return false;
                }
            }
            return false;
        }
    }

    /** Observes the current world snapshot and queues ended kinds once. */
    public void observe(Object currentWorld, Trajectory.Kind heldKind, List<Sample> samples) {
        if (currentWorld != world) {
            world = currentWorld;
            reset();
        }
        if (heldKind != held) {
            held = heldKind;
            reset();
        }
        if (currentWorld == null) {
            return;
        }
        Map<Object, Sample> present = new IdentityHashMap<>();
        for (Sample sample : samples) {
            if (sample != null && sample.handle != null && sample.kind != null) {
                present.put(sample.handle, sample);
            }
        }
        if (!baseline) {
            seen.addAll(present.keySet());
            baseline = true;
            return;
        }
        Iterator<Map.Entry<Object, Trajectory.Kind>> iterator = tracked.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Object, Trajectory.Kind> entry = iterator.next();
            Sample sample = present.get(entry.getKey());
            if (sample == null || landing(sample)) {
                ended.add(entry.getValue());
                iterator.remove();
            }
        }
        for (Sample sample : present.values()) {
            if (seen.add(sample.handle)) {
                if (landing(sample)) {
                    ended.add(sample.kind);
                } else {
                    tracked.put(sample.handle, sample.kind);
                }
            }
        }
    }

    /** True once for each landed or vanished projectile of the given kind. */
    public boolean ended(Trajectory.Kind kind) {
        return kind != null && ended.remove(kind);
    }

    /** Host capability adapter resets observation when no throwable is held. */
    public void inactive(Object currentWorld) {
        observe(currentWorld, null, Collections.<Sample>emptyList());
    }

    private void reset() {
        tracked.clear();
        seen.clear();
        ended.clear();
        baseline = false;
    }

    private static boolean landing(Sample sample) {
        return sample.landed || Math.abs(sample.motionX) + Math.abs(sample.motionY)
                + Math.abs(sample.motionZ) < STILL_MOTION;
    }
}
