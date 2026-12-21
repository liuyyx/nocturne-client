package nocturne.combat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

// P11.1 Kill Aura 纯模型：设置、目标过滤/排序、切换、转角与攻击节奏。
// Pure Kill Aura model: config, target filter/sort, switch, rotation and attack pacing.
public final class KillAura {
    public enum Category {
        PLAYER, VILLAGER, WATER, ANIMAL, AMBIENT, MONSTER, OTHER
    }

    public enum Priority {
        NONE, HEALTH, FOV, RANGE
    }

    public enum TargetMode {
        SINGLE, SWITCH
    }

    public enum AttackMode {
        V1_8, V1_9_PLUS
    }

    public enum EspMode {
        CAPTURE_MARK, CIRCLE, FIREFLY, DEOBF
    }

    public static final class Config {
        public boolean pauseOnEat = true;
        public boolean pauseOnScaffold = true;
        public boolean hitSelect = true;
        public AttackMode mode = AttackMode.V1_8;
        public TargetMode targetMode = TargetMode.SINGLE;
        public int switchDelay = 100;
        public Priority priority = Priority.NONE;
        public double searchRange = 4.0;
        public double aimRange = 3.0;
        public double fov = 360.0;
        public double rotationSpeed = 180.0;
        public boolean players = true;
        public boolean mobs = true;
        public boolean animals = true;
        public boolean villagers = false;
        public boolean ambient = false;
        public boolean water = false;
        public boolean others = false;
        public boolean invisible = true;
        public boolean swingHand = true;
        public int cps = 12;
        public boolean esp = true;
        public EspMode espMode = EspMode.CIRCLE;
        public double espSize = 1.2;
        public double circleRadius = 0.75;
        public double deobfSize = 0.75;
        public double deobfSpins = 3.0;
        public double deobfWobble = 1.0;
        public double deobfFlyHeight = 5.0;
        public double espRotationSpeed = 2.0;
        public double espWaveSpeed = 3.0;
        public int espMain = 0xFFFFB7C5;
        public int espSecond = 0xFFFF85A1;
    }

    public static final class Target {
        public final long id;
        public final Category category;
        public final double x;
        public final double y;
        public final double z;
        public final double width;
        public final double height;
        public final float health;
        public final boolean alive;
        public final boolean invisible;
        public final boolean allied;

        public Target(long id, Category category, double x, double y, double z,
                      double width, double height, float health, boolean alive,
                      boolean invisible, boolean allied) {
            this.id = id;
            this.category = category;
            this.x = x;
            this.y = y;
            this.z = z;
            this.width = width;
            this.height = height;
            this.health = health;
            this.alive = alive;
            this.invisible = invisible;
            this.allied = allied;
        }
    }

    public static final class Candidate {
        public final Target target;
        public final double distance;
        public final float angle;

        Candidate(Target target, double distance, float angle) {
            this.target = target;
            this.distance = distance;
            this.angle = angle;
        }
    }

    public static final class Aim {
        public final float yaw;
        public final float pitch;

        Aim(float yaw, float pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    private final Config config;
    private final List<Candidate> candidates = new ArrayList<Candidate>();
    private Target target;
    private int switchIndex;
    private long lastSwitch;
    private long nextAttack;
    private long lastTick;

    public KillAura(Config config) {
        this.config = config;
    }

    public Config config() {
        return config;
    }

    public Target target() {
        return target;
    }

    public List<Candidate> candidates() {
        return Collections.unmodifiableList(candidates);
    }

    public void reset() {
        target = null;
        switchIndex = 0;
        lastSwitch = 0;
        nextAttack = 0;
        lastTick = 0;
        candidates.clear();
    }

    public List<Candidate> select(List<Target> world, double eyeX, double eyeY, double eyeZ,
                                  float yaw, float pitch) {
        List<Candidate> found = new ArrayList<Candidate>();
        for (Target candidate : world) {
            if (!allowed(candidate)) {
                continue;
            }
            double distance = distance(candidate, eyeX, eyeY, eyeZ);
            if (distance > config.searchRange) {
                continue;
            }
            float angle = angle(candidate, eyeX, eyeY, eyeZ, yaw, pitch);
            if (angle > config.fov) {
                continue;
            }
            found.add(new Candidate(candidate, distance, angle));
        }
        sort(found);
        candidates.clear();
        candidates.addAll(found);
        return candidates;
    }

    public Target choose(long nowMs) {
        if (candidates.isEmpty()) {
            target = null;
            switchIndex = 0;
            lastSwitch = 0;
            return null;
        }
        boolean present = false;
        if (target != null) {
            for (Candidate candidate : candidates) {
                if (candidate.target.id == target.id) {
                    present = true;
                    break;
                }
            }
        }
        if (!present) {
            target = null;
        }
        if (config.targetMode == TargetMode.SINGLE) {
            switchIndex = 0;
            lastSwitch = nowMs;
        } else if (target == null) {
            switchIndex = 0;
            lastSwitch = nowMs;
        } else if (nowMs - lastSwitch >= config.switchDelay) {
            switchIndex = (switchIndex + 1) % candidates.size();
            lastSwitch = nowMs;
        }
        switchIndex %= candidates.size();
        target = candidates.get(switchIndex).target;
        return target;
    }

    public Aim aim(Target aimTarget, double eyeX, double eyeY, double eyeZ) {
        double dx = aimTarget.x - eyeX;
        double dz = aimTarget.z - eyeZ;
        double horizontal = Math.hypot(dx, dz);
        double aimY = aimTarget.y + Math.min(Math.max(eyeY - aimTarget.y, 0.0),
                aimTarget.height * 0.9);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(aimY - eyeY, horizontal));
        return new Aim(yaw, pitch);
    }

    public Aim approach(float currentYaw, float currentPitch, Aim goal, long nowMs) {
        long elapsed = lastTick == 0 ? 50L : Math.max(0L, Math.min(250L, nowMs - lastTick));
        lastTick = nowMs;
        float step = (float) (config.rotationSpeed * elapsed / 1000.0);
        float yaw = currentYaw + clamp(wrap(goal.yaw - currentYaw), -step, step);
        float pitch = currentPitch + clamp(goal.pitch - currentPitch, -step, step);
        return new Aim(wrap(yaw), clamp(pitch, -90.0f, 90.0f));
    }

    public boolean aimed(Aim current, Aim goal) {
        return Math.abs(wrap(goal.yaw - current.yaw)) <= 4.0f
                && Math.abs(goal.pitch - current.pitch) <= 4.0f;
    }

    public boolean canAttack(long nowMs, float attackStrengthScale, boolean aimed) {
        if (target == null || !aimed || nowMs < nextAttack) {
            return false;
        }
        if (config.mode == AttackMode.V1_9_PLUS && attackStrengthScale < 1.0f) {
            return false;
        }
        return true;
    }

    public void recordAttack(long nowMs) {
        nextAttack = config.mode == AttackMode.V1_8
                ? nowMs + Math.max(1L, (long) Math.ceil(1000.0 / Math.max(1, config.cps)))
                : nowMs;
    }

    private boolean allowed(Target candidate) {
        if (!candidate.alive) {
            return false;
        }
        if (candidate.category == Category.PLAYER && candidate.allied) {
            return false;
        }
        if (candidate.category == Category.PLAYER && candidate.invisible && !config.invisible) {
            return false;
        }
        switch (candidate.category) {
            case PLAYER:
                return config.players;
            case VILLAGER:
                return config.villagers;
            case WATER:
                return config.water;
            case ANIMAL:
                return config.animals;
            case AMBIENT:
                return config.ambient;
            case MONSTER:
                return config.mobs;
            default:
                return config.others;
        }
    }

    private void sort(List<Candidate> found) {
        if (config.priority == Priority.NONE) {
            return;
        }
        Collections.sort(found, new Comparator<Candidate>() {
            @Override
            public int compare(Candidate first, Candidate second) {
                switch (config.priority) {
                    case HEALTH:
                        return Float.compare(first.target.health, second.target.health);
                    case FOV:
                        return Float.compare(first.angle, second.angle);
                    default:
                        return Double.compare(first.distance, second.distance);
                }
            }
        });
    }

    private static double distance(Target target, double eyeX, double eyeY, double eyeZ) {
        double half = target.width / 2.0;
        double dx = axisGap(eyeX, target.x - half, target.x + half);
        double dy = axisGap(eyeY, target.y, target.y + target.height);
        double dz = axisGap(eyeZ, target.z - half, target.z + half);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double axisGap(double value, double min, double max) {
        if (value < min) {
            return min - value;
        }
        if (value > max) {
            return value - max;
        }
        return 0.0;
    }

    private float angle(Target candidate, double eyeX, double eyeY, double eyeZ,
                        float yaw, float pitch) {
        Aim goal = aim(candidate, eyeX, eyeY, eyeZ);
        double yawDiff = Math.toRadians(wrap(goal.yaw - yaw));
        double pitchDiff = Math.toRadians(goal.pitch - pitch);
        double diff = Math.sqrt(yawDiff * yawDiff + pitchDiff * pitchDiff);
        return (float) Math.toDegrees(Math.min(Math.PI, diff));
    }

    static float wrap(float angle) {
        float wrapped = angle % 360.0f;
        if (wrapped >= 180.0f) {
            wrapped -= 360.0f;
        }
        if (wrapped < -180.0f) {
            wrapped += 360.0f;
        }
        return wrapped;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
