package nocturne.combat;

import java.util.Arrays;
import java.util.List;

public final class KillAuraTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static KillAura.Target target(long id, KillAura.Category category,
                                          double x, double z, float health) {
        return new KillAura.Target(id, category, x, 4, z, 0.6, 1.8, health, true, false, false);
    }

    public static void main(String[] args) {
        KillAura.Config config = new KillAura.Config();
        check(config.players && config.mobs && config.animals && config.invisible, "defaults");
        check(!config.villagers && !config.ambient && !config.water && !config.others,
                "default disabled categories");
        check(config.cps == 12 && config.searchRange == 4.0 && config.rotationSpeed == 180.0,
                "default numbers");
        check(config.swingHand && config.esp && config.espMode == KillAura.EspMode.CIRCLE,
                "default combat and esp flags");
        check(config.espSize == 1.2 && config.circleRadius == 0.75
                && config.deobfSize == 0.75 && config.deobfSpins == 3.0,
                "default esp numbers");

        List<KillAura.Target> world = Arrays.asList(
                target(1, KillAura.Category.ANIMAL, 0, 3, 10),
                target(2, KillAura.Category.MONSTER, 0, 2, 4),
                target(3, KillAura.Category.PLAYER, 0, 1, 20),
                target(4, KillAura.Category.VILLAGER, 0, 1.5, 20),
                new KillAura.Target(5, KillAura.Category.MONSTER, 0, 4, 1, 0.6, 1.8, 1,
                        false, false, false),
                new KillAura.Target(6, KillAura.Category.PLAYER, 0, 4, 1, 0.6, 1.8, 20,
                        true, true, false),
                new KillAura.Target(7, KillAura.Category.PLAYER, 0, 4, 1, 0.6, 1.8, 20,
                        true, false, true));
        List<KillAura.Target> villagerOnly = Arrays.asList(
                target(4, KillAura.Category.VILLAGER, 0, 1.5, 20));
        KillAura aura = new KillAura(config);
        List<KillAura.Candidate> visible = aura.select(world, 0.5, 5.62, 0.5, 0, 0);
        boolean visibleHasVillager = false;
        for (KillAura.Candidate candidate : visible) {
            visibleHasVillager |= candidate.target.category == KillAura.Category.VILLAGER;
        }
        check(visible.size() == 4 && !visibleHasVillager
                        && new KillAura(config).select(villagerOnly, 0.5, 5.62, 0.5, 0, 0).isEmpty(),
                "filter category/dead/ally/invisible; villagers=false excludes VILLAGER");
        check(aura.choose(0).id == 1, "default single target order");

        config.villagers = true;
        config.searchRange = 6;
        List<KillAura.Candidate> all = aura.select(world, 0.5, 5.62, 0.5, 0, 0);
        boolean allHasVillager = false;
        for (KillAura.Candidate candidate : all) {
            allHasVillager |= candidate.target.id == 4
                    && candidate.target.category == KillAura.Category.VILLAGER;
        }
        KillAura villagerAura = new KillAura(config);
        List<KillAura.Candidate> onlyVillager = villagerAura.select(villagerOnly, 0.5, 5.62, 0.5, 0, 0);
        check(all.size() == 5 && allHasVillager && onlyVillager.size() == 1
                        && onlyVillager.get(0).target.category == KillAura.Category.VILLAGER
                        && villagerAura.choose(0).category == KillAura.Category.VILLAGER,
                "villagers=true selects VILLAGER category");
        config.priority = KillAura.Priority.HEALTH;
        aura.select(world, 0.5, 5.62, 0.5, 0, 0);
        check(aura.choose(0).id == 2, "health priority");
        config.priority = KillAura.Priority.RANGE;
        aura.select(world, 0.5, 5.62, 0.5, 0, 0);
        check(aura.choose(0).id == 3, "range priority");
        config.priority = KillAura.Priority.FOV;
        aura.select(world, 0.5, 5.62, 0.5, 0, 0);
        check(aura.choose(0).id == 1, "fov priority");

        config.targetMode = KillAura.TargetMode.SWITCH;
        config.switchDelay = 100;
        config.priority = KillAura.Priority.NONE;
        aura.reset();
        aura.select(world, 0.5, 5.62, 0.5, 0, 0);
        KillAura.Target first = aura.choose(1000);
        KillAura.Target early = aura.choose(1050);
        // 宿主每 tick 重建 Target；切换必须按 id 保持同一目标，而非对象身份。
        List<KillAura.Target> rebuilt = Arrays.asList(
                target(1, KillAura.Category.ANIMAL, 0, 3, 10),
                target(2, KillAura.Category.MONSTER, 0, 2, 4),
                target(3, KillAura.Category.PLAYER, 0, 1, 20),
                target(4, KillAura.Category.VILLAGER, 0, 1.5, 20),
                new KillAura.Target(6, KillAura.Category.PLAYER, 0, 4, 1, 0.6, 1.8, 20,
                        true, true, false));
        aura.select(rebuilt, 0.5, 5.62, 0.5, 0, 0);
        KillAura.Target second = aura.choose(1100);
        check(first.id == 1 && early.id == 1 && second.id == 2, "switch delay");
        check(aura.select(Arrays.<KillAura.Target>asList(), 0.5, 5.62, 0.5, 0, 0).isEmpty(),
                "empty selection");
        check(aura.choose(1200) == null, "empty clears target");

        KillAura.Target dummy = new KillAura.Target(9, KillAura.Category.MONSTER, 0, 3, 4,
                0.6, 1.8, 20, true, false, false);
        KillAura.Aim goal = aura.aim(dummy, 0, 5.62, 0);
        check(Math.abs(goal.yaw) < 0.001 && goal.pitch > 0, "center target aims down");
        KillAura.Aim opposite = aura.aim(target(10, KillAura.Category.MONSTER, 0, -4, 20),
                0, 5.62, 0);
        check(Math.abs(Math.abs(opposite.yaw) - 180) < 0.001, "behind target yaw");
        KillAura.Aim turn = aura.approach(179, 0, new KillAura.Aim(-179, -20), 1000);
        check(turn.yaw < -170 && turn.yaw > -180, "yaw wraps across 180");
        KillAura.Aim turn2 = aura.approach(turn.yaw, turn.pitch,
                new KillAura.Aim(-179, -20), 1050);
        check(Math.abs(turn2.yaw + 179) < 0.001 && Math.abs(turn2.pitch + 18) < 0.001,
                "rotation speed per second");
        check(aura.aimed(new KillAura.Aim(-179, -20), new KillAura.Aim(-175, -22)),
                "aim tolerance");
        check(!aura.aimed(new KillAura.Aim(-179, -20), new KillAura.Aim(-174, -20)),
                "aim tolerance rejects");

        aura.select(Arrays.asList(target(11, KillAura.Category.MONSTER, 0, 4, 20)),
                0, 5.62, 0, 0, 0);
        aura.choose(2000);
        aura.reset();
        check(aura.target() == null && aura.candidates().isEmpty(), "reset clears state");
        aura.select(Arrays.asList(target(12, KillAura.Category.MONSTER, 0, 4, 20)),
                0, 5.62, 0, 0, 0);
        aura.choose(2000);
        aura.recordAttack(2000);
        check(!aura.canAttack(2050, 1.0f, true), "1.8 cps interval blocks");
        check(aura.canAttack(2084, 1.0f, true), "1.8 cps interval allows");
        check(!aura.canAttack(2084, 1.0f, false), "aim tolerance gates attack");
        config.mode = KillAura.AttackMode.V1_9_PLUS;
        aura.recordAttack(3000);
        check(!aura.canAttack(3000, 0.9f, true), "1.9+ attack strength");
        check(aura.canAttack(3000, 1.0f, true), "1.9+ charged attack");
        System.out.println("KillAuraTest passed: " + checks + " checks");
    }
}
