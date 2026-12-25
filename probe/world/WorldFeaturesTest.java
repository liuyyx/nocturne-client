package nocturne.world;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

public final class WorldFeaturesTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        esp();
        nameTags();
        trajectory();
        ores();
        cameraClip();
        System.out.println("WorldFeaturesTest passed: " + checks + " checks");
    }

    private static void esp() {
        int[] clip = Esp2D.clip(-20, 10, 80, 60, 100, 100);
        check(clip != null && clip[0] == 0 && clip[1] == 10 && clip[2] == 80 && clip[3] == 60,
            "box clipped at left/top edge");
        clip = Esp2D.clip(70, 70, 130, 140, 100, 100);
        check(clip != null && clip[0] == 70 && clip[1] == 70 && clip[2] == 100 && clip[3] == 100,
            "box clipped at right/bottom edge");
        check(Esp2D.clip(110, 10, 130, 30, 100, 100) == null, "fully offscreen rejected");
        check(Esp2D.clip(10, 10, 10, 30, 100, 100) == null, "zero-width rejected");
        check(Esp2D.clip(Double.NaN, 10, 30, 30, 100, 100) == null, "non-finite rejected");
        check(Esp2D.clip(-100000, -100000, 100000, 100000, 100, 100) == null,
            "near-camera full-screen stretch rejected");
        check(Esp2D.clip(-50, -50, 150, 150, 100, 100) == null,
            "box both wider and higher than viewport rejected");
        check(Esp2D.renderable(Esp2D.Visibility.VISIBLE, true), "visible enabled renders");
        check(!Esp2D.renderable(Esp2D.Visibility.VISIBLE, false), "disabled does not render");
        check(!Esp2D.renderable(Esp2D.Visibility.OCCLUDED, true), "occluded hidden");
        check(!Esp2D.renderable(Esp2D.Visibility.UNKNOWN, true), "unknown hidden");
    }

    private static void nameTags() {
        NameTagStyle style = NameTagStyle.from("#FFAA00", 200);
        check(NameTagStyle.parseColor("#ffaa00") == 0xFFAA00, "hex color");
        check(NameTagStyle.parseColor("0x00ff11") == 0x00FF11, "0x color");
        check(NameTagStyle.parseColor("bad") == NameTagStyle.DEFAULT_COLOR, "invalid color fallback");
        check(style.color() == 0xFFAA00, "color applied");
        check(style.scalePercent() == 200 && style.fontHeight() == 32, "scale 200 font height");
        check(NameTagStyle.from(null, 10).scalePercent() == 50, "scale low clamp");
        check(NameTagStyle.from(null, 999).scalePercent() == 200, "scale high clamp");
        check(NameTagStyle.isFixture("P10:Fixed") && NameTagStyle.display("P10:Fixed").equals("Fixed"),
            "fixture prefix stripped");
        check(!NameTagStyle.isFixture("Left") && NameTagStyle.display("Left").equals("Left"),
            "non-fixture name unchanged");
        check(style.labelTop(100) == 56, "label anchor uses font height");
    }

    private static final class Planes implements Trajectory.Collision {
        final double ground;
        final double wallZ;
        final double wallMaxY;

        Planes(double ground, double wallZ, double wallMaxY) {
            this.ground = ground;
            this.wallZ = wallZ;
            this.wallMaxY = wallMaxY;
        }

        @Override
        public Trajectory.Hit cast(double x0, double y0, double z0, double x1, double y1, double z1) {
            if (wallZ > 0 && z0 < wallZ && z1 >= wallZ && y1 <= wallMaxY) {
                double t = (wallZ - z0) / (z1 - z0);
                double y = y0 + (y1 - y0) * t;
                if (y <= wallMaxY) {
                    return new Trajectory.Hit(x0 + (x1 - x0) * t, y, wallZ, "WALL_Z");
                }
            }
            if (y1 <= ground) {
                double t = (ground - y0) / (y1 - y0);
                double tClamped = Math.max(0, Math.min(1, t));
                return new Trajectory.Hit(x0 + (x1 - x0) * tClamped, ground,
                    z0 + (z1 - z0) * tClamped, "GROUND_Y");
            }
            return null;
        }
    }

    private static void trajectory() {
        Trajectory.Kind snow = Trajectory.Kind.SNOWBALL;
        Trajectory.Result ground = Trajectory.simulate(snow, 0.5, 5.5, 0.5,
                0, 0.25, 0.25, new Planes(4.0, 0, 0));
        check(ground.axis.equals("GROUND_Y") && Math.abs(ground.y - 4.0) < 1e-9,
            "open ground lands on floor plane");
        check(ground.ticks > 5, "ground flight has deterministic ticks");
        Trajectory.Result wall = Trajectory.simulate(snow, 0.5, 5.5, 6.5,
                0, 0.0, 0.6, new Planes(4.0, 10.0, 8.0));
        check(wall.axis.equals("WALL_Z") && Math.abs(wall.z - 10.0) < 1e-9,
            "near wall hits wall first face");
        check(wall.ticks < ground.ticks, "near wall stops earlier than open ground");
        Trajectory.Result high = Trajectory.simulate(snow, 0.5, 8.0, 0.5,
                0, 0.25, 0.25, new Planes(4.0, 0, 0));
        check(high.axis.equals("GROUND_Y") && high.ticks > ground.ticks,
            "height difference extends flight and lands on ground");
        Trajectory.Result r1 = Trajectory.simulate(snow, 0.5, 5.5, 0.5,
                0.1, 0.2, 0.5, new Planes(4.0, 10.0, 8.0));
        for (int i = 0; i < 10; i++) {
            Trajectory.Result rn = Trajectory.simulate(snow, 0.5, 5.5, 0.5,
                    0.1, 0.2, 0.5, new Planes(4.0, 10.0, 8.0));
            check(rn.axis.equals(r1.axis) && rn.ticks == r1.ticks
                    && Math.abs(rn.x - r1.x) + Math.abs(rn.y - r1.y) + Math.abs(rn.z - r1.z) < 1e-12,
                "deterministic sample repeat " + i);
        }
        Trajectory.Preview preview = new Trajectory.Preview();
        for (int i = 0; i < 10; i++) {
            preview.aim(snow, 0.5, 5.5, 0.5, 0.1, 0.2, 0.5, new Planes(4.0, 10.0, 8.0));
            check(preview.active() && preview.result() != null, "preview owns active ray " + i);
            check(Math.abs(preview.result().x - r1.x) < 1e-12, "preview matches simulation " + i);
            preview.cancel();
            check(!preview.active() && preview.result() == null && preview.kind() == null,
                "cancel clears preview next frame " + i);
        }
        Trajectory.Result arrow = Trajectory.simulate(Trajectory.Kind.ARROW, 0.5, 5.5, 0.5,
                0, 0, 0, new Planes(4.0, 0, 0));
        check(arrow.ticks > 0 && Math.abs(arrow.y - 4.0) < 1e-9, "arrow drops to floor");
        Trajectory.Result pearl = Trajectory.simulate(Trajectory.Kind.ENDER_PEARL, 0.5, 5.5, 0.5,
                0, 0, 0, new Planes(4.0, 0, 0));
        check(pearl.ticks > 0 && Math.abs(pearl.y - 4.0) < 1e-9, "ender pearl drops to floor");
        check(Arrays.equals(new int[] {1, 2}, new int[] {1, 2}), "array baseline");
    }

    private static void cameraClip() {
        check(CameraClip.OFFSET == 0.1, "vanilla offset safety margin");
        final double[][] rays = new double[8][6];
        final int[] count = {0};
        double distance = CameraClip.distance(1, 2, 3, 0, 4, 0, new CameraClip.Ray() {
            @Override
            public double hitDistance(double x0, double y0, double z0,
                                      double x1, double y1, double z1) {
                if (count[0] < rays.length) {
                    rays[count[0]] = new double[] {x0, y0, z0, x1, y1, z1};
                }
                count[0]++;
                return Double.NaN;
            }
        });
        check(count[0] == 8, "vanilla 8 offset samples");
        check(distance == 4.0, "miss keeps full camera distance");
        boolean[] seen = new boolean[8];
        for (int i = 0; i < 8; i++) {
            double[] ray = rays[i];
            double dx = CameraClip.offset(i, 0);
            double dy = CameraClip.offset(i, 1);
            double dz = CameraClip.offset(i, 2);
            check(Math.abs(Math.abs(dx) - 0.1) < 1e-9
                    && Math.abs(Math.abs(dy) - 0.1) < 1e-9
                    && Math.abs(Math.abs(dz) - 0.1) < 1e-9, "offset magnitude " + i);
            check(Math.abs(ray[0] - (1.0 + dx)) < 1e-9
                    && Math.abs(ray[1] - (2.0 + dy)) < 1e-9
                    && Math.abs(ray[2] - (3.0 + dz)) < 1e-9, "offset start " + i);
            check(Math.abs(ray[3] - (1.0 + dx + dz)) < 1e-9
                    && Math.abs(ray[4] - (6.0 + dy)) < 1e-9
                    && Math.abs(ray[5] - (3.0 + dz)) < 1e-9, "offset end " + i);
            int bits = (dx > 0 ? 1 : 0) | (dy > 0 ? 2 : 0) | (dz > 0 ? 4 : 0);
            check(!seen[bits], "unique offset " + i);
            seen[bits] = true;
        }
        final int[] call = {0};
        double clipped = CameraClip.distance(0, 0, 0, 0, 0, 4, new CameraClip.Ray() {
            @Override
            public double hitDistance(double x0, double y0, double z0,
                                      double x1, double y1, double z1) {
                int index = call[0]++;
                if (index == 0) {
                    return 3.0;
                }
                if (index == 1) {
                    return 1.5;
                }
                if (index == 7) {
                    return 2.0;
                }
                return Double.NaN;
            }
        });
        check(clipped == 1.5, "minimum hit distance across samples");
        check(call[0] == 8, "only 8 vanilla collision rays");
        final int[] centerCalls = {0};
        double centerOnly = CameraClip.distance(0, 0, 0, 0, 0, 4, new CameraClip.Ray() {
            @Override
            public double hitDistance(double x0, double y0, double z0,
                                      double x1, double y1, double z1) {
                centerCalls[0]++;
                return x0 == 0.0 && y0 == 0.0 && z0 == 0.0 ? 2.0 : Double.NaN;
            }
        });
        check(centerOnly == 4.0 && centerCalls[0] == 8,
            "center-only hit ignored (vanilla 8 offset rays)");
        double ignored = CameraClip.distance(0, 0, 0, 0, 0, 4, new CameraClip.Ray() {
            @Override
            public double hitDistance(double x0, double y0, double z0,
                                      double x1, double y1, double z1) {
                return 5.0;
            }
        });
        check(ignored == 4.0, "hits beyond candidate distance ignored");
        final int[] zeroCalls = {0};
        double zero = CameraClip.distance(0, 0, 0, 0, 0, 0, new CameraClip.Ray() {
            @Override
            public double hitDistance(double x0, double y0, double z0,
                                      double x1, double y1, double z1) {
                zeroCalls[0]++;
                return 0.0;
            }
        });
        check(zero == 0.0 && zeroCalls[0] == 0, "zero offset casts no rays");
    }

    private static void ores() {
        OreCatalog.Ore[] all = OreCatalog.Ore.values();
        check(all.length == 8, "1.8.9 ore catalog size");
        check(OreCatalog.ore(OreCatalog.BLOCK_COAL) == OreCatalog.Ore.COAL, "coal id maps");
        check(OreCatalog.ore(OreCatalog.BLOCK_REDSTONE_LIT) == OreCatalog.Ore.REDSTONE,
            "lit redstone maps to redstone ore");
        check(OreCatalog.ore(54) == null, "chest is not an ore");
        check(OreCatalog.ore(173) == null, "coal block is not an ore");
        check(OreCatalog.ore(41) == null, "gold block is not an ore");
        check(OreCatalog.supportNote("1.18.2").startsWith("UNKNOWN"), "unknown version explicit");

        final Set<Long> removed = new HashSet<>();
        final boolean[] wall = {true};
        final boolean[] hiddenExposed = {false};
        final boolean[] visibleRay = {true};
        final int[] calls = {0};
        VisibleOres.View view = new VisibleOres.View() {
            @Override
            public int blockId(int x, int y, int z) {
                calls[0]++;
                if (hiddenExposed[0] && x == 0 && y == 5 && z == 0) {
                    return OreCatalog.BLOCK_IRON;
                }
                if (x == 0 && y == 5 && z == 2) {
                    return OreCatalog.BLOCK_COAL;
                }
                if (x == 0 && y == 5 && z == 1) {
                    return removed.contains(VisibleOres.key(x, y, z)) ? 0 : OreCatalog.BLOCK_DIAMOND;
                }
                if (x == 0 && y == 5 && z == 3) {
                    return OreCatalog.BLOCK_GOLD;
                }
                return 0;
            }

            @Override
            public boolean exposed(int x, int y, int z) {
                return !(x == 0 && y == 5 && z == 0);
            }

            @Override
            public boolean rayVisible(int x, int y, int z) {
                if (!visibleRay[0]) {
                    return false;
                }
                if (wall[0] && x == 0 && y == 5 && z == 1) {
                    return false;
                }
                return true;
            }
        };
        VisibleOres ores = new VisibleOres();
        Set<OreCatalog.Ore> filter = EnumSet.of(OreCatalog.Ore.DIAMOND, OreCatalog.Ore.COAL,
            OreCatalog.Ore.IRON);
        java.util.List<VisibleOres.Mark> marks = ores.update(view, filter, 0, 5, 2, 3);
        check(marks.size() == 1 && marks.get(0).ore == OreCatalog.Ore.COAL,
            "visible selected ores: diamond hidden by wall, coal visible");
        check(ores.size() == 1, "mark set bounded to selected visible ores");
        for (VisibleOres.Mark mark : marks) {
            check(mark.ore == OreCatalog.Ore.COAL || mark.ore == OreCatalog.Ore.DIAMOND,
                "unselected gold and non-ore filtered");
            check(!(mark.x == 0 && mark.y == 5 && mark.z == 0), "enclosed ore excluded");
        }
        wall[0] = false;
        marks = ores.update(view, filter, 0, 5, 2, 3);
        check(marks.size() == 2, "removing cover exposes diamond ore");
        removed.add(VisibleOres.key(0, 5, 1));
        marks = ores.update(view, filter, 0, 5, 2, 3);
        check(marks.size() == 1 && ores.size() == 1, "removed ore disappears");
        removed.clear();
        marks = ores.update(view, filter, 0, 5, 2, 3);
        check(marks.size() == 2, "reloaded ore reappears");
        marks = ores.update(view, EnumSet.of(OreCatalog.Ore.DIAMOND), 0, 5, 2, 3);
        check(marks.size() == 1 && marks.get(0).ore == OreCatalog.Ore.DIAMOND,
            "filter switch shows only selected ore");
        marks = ores.update(view, EnumSet.of(OreCatalog.Ore.IRON), 0, 5, 2, 3);
        hiddenExposed[0] = true;
        marks = ores.update(view, EnumSet.of(OreCatalog.Ore.IRON), 0, 5, 2, 3);
        check(marks.isEmpty(), "fully enclosed iron never marked even when filtered in");
        hiddenExposed[0] = false;
        visibleRay[0] = false;
        marks = ores.update(view, filter, 0, 5, 2, 3);
        check(marks.isEmpty(), "occluded ray hides all marks");
        visibleRay[0] = true;
        ores.clear();
        marks = ores.update(null, filter, 0, 5, 2, 3);
        check(marks.isEmpty() && ores.size() == 0, "null view clears and leaves no old marks");
        marks = ores.update(view, EnumSet.noneOf(OreCatalog.Ore.class), 0, 5, 2, 3);
        check(marks.isEmpty() && ores.size() == 0, "empty filter clears marks");
        check(calls[0] > 0, "view was queried");
    }
}
