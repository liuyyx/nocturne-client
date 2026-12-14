package nocturne;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.UUID;

public class SettingsTest {
    public static void main(String[] args) throws IOException {
        for (String file : new String[] {"probe/intent-cases.tsv", "probe/intent-cases-scale.tsv"}) {
            for (String line : Files.readAllLines(Paths.get(file))) {
                String[] fields = line.split("\t", 2);
                boolean accepted;
                try {
                    new Settings.Intent(fields[1]);
                    accepted = true;
                } catch (IllegalArgumentException rejected) {
                    accepted = false;
                }
                assert accepted == fields[0].equals("accept") : fields[1];
            }
        }
        Settings game = new Settings(Paths.get("."));
        String prefix = "1 " + UUID.randomUUID() + " names ";
        boolean actual = true;
        for (int i = 1; i <= 50; i++) {
            boolean value = !actual;
            String raw = prefix + i + " " + value;
            game.receive(raw);
            actual = game.apply(actual);
            assert actual == value;
            game.receive(raw);
            assert game.apply(!actual) == actual : "duplicate request must stay applied once";
            if (i > 1) {
                game.receive(prefix + (i - 1) + " " + !value);
            }
            assert game.apply(actual) == actual;
        }
        try {
            game.receive("2 " + UUID.randomUUID() + " names 51 false");
            throw new AssertionError("version mismatch accepted");
        } catch (IllegalArgumentException expected) {
            assert game.apply(actual) == actual;
        }
        String fresh = "1 " + UUID.randomUUID() + " names 1 false";
        game.receive(fresh);
        assert !game.apply(actual);
        Settings restart = new Settings(Paths.get("."));
        restart.receive(fresh);
        assert !restart.apply(true);
        restart.leaveWorld(Settings.WorldState.NOT_READY);
        assert !restart.apply(true) : "the next world must apply the saved intent again";

        // 字号设置:首帧应用、重复与倒退不重放、断连后恢复一次。
        // Font scale: applied once per frame, duplicates/stale ignored, one reapply after leaving.
        Settings scale = new Settings(Paths.get("."));
        String scalePrefix = "1 " + UUID.randomUUID() + " nameScale ";
        scale.receive(scalePrefix + "1 50");
        assert scale.nameScale() == 100 : "not applied before a frame";
        assert scale.apply(true);
        assert scale.nameScale() == 50;
        scale.receive(scalePrefix + "2 200");
        assert scale.apply(true);
        assert scale.nameScale() == 200;
        scale.receive(scalePrefix + "2 200");
        scale.receive(scalePrefix + "1 125");
        assert scale.apply(true);
        assert scale.nameScale() == 200 : "duplicate or stale revision changed the applied value";
        for (String invalid : new String[] {"49", "201", "-10", "+150", "150.5", ""}) {
            try {
                scale.receive(scalePrefix + "3 " + invalid);
                throw new AssertionError("invalid scale accepted: " + invalid);
            } catch (IllegalArgumentException expected) {
                assert scale.apply(true);
                assert scale.nameScale() == 200 : "invalid input changed the last valid value";
            }
        }
        try {
            scale.receive("1 " + UUID.randomUUID() + " accent 3 150");
            throw new AssertionError("unknown setting accepted");
        } catch (IllegalArgumentException expected) {
            assert scale.nameScale() == 200;
        }
        scale.leaveWorld(Settings.WorldState.NOT_READY);
        assert scale.nameScale() == 100;
        assert scale.apply(true);
        assert scale.nameScale() == 200 : "the saved scale must reapply exactly once";
        Settings restartedScale = new Settings(Paths.get("."));
        restartedScale.receive(scalePrefix + "2 200");
        assert restartedScale.apply(true);
        assert restartedScale.nameScale() == 200;
        System.out.println(
                "Shared intent cases, 50 changes, scale cases, duplicates, stale revisions and restart: OK");
    }
}
