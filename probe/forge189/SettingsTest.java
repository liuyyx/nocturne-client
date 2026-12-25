package nocturne;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

public class SettingsTest {
    public static void main(String[] args) throws IOException, InterruptedException {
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

        // 被拒绝的倒退修订不得把 ack 指向陈旧请求。
        // Rejected stale revisions must not point ack at an old request.
        Path state = Files.createTempDirectory("nocturne-settings-");
        Settings live = new Settings(state);
        live.start();
        String ackPrefix = "1 " + UUID.randomUUID() + " names ";
        String current = ackPrefix + "2 false";
        publish(state, current);
        String ack = waitForAck(state, current, 3000);
        assert ack != null && ack.startsWith(current + "\n") : "current request not acknowledged";
        String stale = ackPrefix + "1 true";
        publish(state, stale);
        Thread.sleep(500);
        String after = new String(Files.readAllBytes(state.resolve("ack")), StandardCharsets.US_ASCII);
        assert after.startsWith(current + "\n") : "stale revision replaced ack: " + after;

        // 无 marker 时保持旧状态；marker 匹配当前会话时才发送运行状态 token。
        // No marker keeps legacy status; runtime tokens require a marker matching the request session.
        Path legacy = Files.createTempDirectory("nocturne-runtime-legacy-");
        Settings legacySettings = new Settings(legacy);
        legacySettings.start();
        String legacySession = UUID.randomUUID().toString();
        legacySettings.runtime("names", "active");
        String legacyRequest = "1 " + legacySession + " names 1 true";
        legacySettings.receive(legacyRequest);
        legacySettings.apply();
        publish(legacy, legacyRequest);
        assert waitForStatus(legacy, legacyRequest, "", 3000) != null
                : "without runtime marker new Java must emit legacy applied status";

        Path runtimeState = Files.createTempDirectory("nocturne-runtime-");
        Settings runtime = new Settings(runtimeState);
        runtime.start();
        String runtimeSession = UUID.randomUUID().toString();
        writeMarker(runtimeState, runtimeSession);
        int revision = 1;

        String killAura = "1 " + runtimeSession + " killAura " + revision++ + " true";
        runtime.receive(killAura);
        runtime.apply();
        publish(runtimeState, killAura);
        assert waitForStatus(runtimeState, killAura, "idle", 3000) != null
                : "enabled module without runtime report must default to idle";
        runtime.runtime("killAura", "active");
        assert waitForStatus(runtimeState, killAura, "active", 3000) != null;
        runtime.runtime("killAura", "paused-screen");
        assert waitForStatus(runtimeState, killAura, "paused-screen", 3000) != null;

        String scaffold = "1 " + runtimeSession + " scaffold " + revision++ + " true";
        runtime.receive(scaffold);
        runtime.apply();
        publish(runtimeState, scaffold);
        assert waitForStatus(runtimeState, scaffold, "idle", 3000) != null;
        runtime.runtime("scaffold", "no-material");
        assert waitForStatus(runtimeState, scaffold, "no-material", 3000) != null;

        String stealer = "1 " + runtimeSession + " stealer " + revision++ + " true";
        runtime.receive(stealer);
        runtime.apply();
        publish(runtimeState, stealer);
        assert waitForStatus(runtimeState, stealer, "idle", 3000) != null;
        runtime.runtime("stealer", "active");
        assert waitForStatus(runtimeState, stealer, "active", 3000) != null;

        String names = "1 " + runtimeSession + " names " + revision++ + " true";
        runtime.receive(names);
        runtime.apply();
        publish(runtimeState, names);
        assert waitForStatus(runtimeState, names, "", 3000) != null
                : "names without runtime report stays applied";
        runtime.runtime("names", "active");
        assert waitForStatus(runtimeState, names, "active", 3000) != null;
        runtime.labelFailed(true);
        assert waitForStatus(runtimeState, names, "failed", 3000) != null
                : "names failure must take priority over runtime state";
        runtime.labelFailed(false);
        assert waitForStatus(runtimeState, names, "active", 3000) != null;

        String scaleRequest = "1 " + runtimeSession + " nameScale " + revision++ + " 125";
        runtime.receive(scaleRequest);
        runtime.apply();
        publish(runtimeState, scaleRequest);
        assert waitForStatus(runtimeState, scaleRequest, "", 3000) != null
                : "parameter settings must stay applied";
        runtime.runtime("nameScale", "active");
        assert waitForStatus(runtimeState, scaleRequest, "", 3000) != null;

        String namesOff = "1 " + runtimeSession + " names " + revision++ + " false";
        runtime.receive(namesOff);
        runtime.apply();
        publish(runtimeState, namesOff);
        assert waitForStatus(runtimeState, namesOff, "", 3000) != null
                : "disabled module must stay applied";
        runtime.runtime("names", "active");
        assert waitForStatus(runtimeState, namesOff, "", 3000) != null;

        Path staleMarker = Files.createTempDirectory("nocturne-runtime-stale-");
        Settings staleSettings = new Settings(staleMarker);
        staleSettings.start();
        String staleSession = UUID.randomUUID().toString();
        writeMarker(staleMarker, UUID.randomUUID().toString());
        staleSettings.runtime("killAura", "active");
        String staleRequest = "1 " + staleSession + " killAura 1 true";
        staleSettings.receive(staleRequest);
        staleSettings.apply();
        publish(staleMarker, staleRequest);
        assert waitForStatus(staleMarker, staleRequest, "", 3000) != null
                : "stale marker must fall back to legacy applied status";

        Path leaveState = Files.createTempDirectory("nocturne-runtime-leave-");
        Settings leave = new Settings(leaveState);
        leave.start();
        String leaveSession = UUID.randomUUID().toString();
        writeMarker(leaveState, leaveSession);
        String leaveRequest = "1 " + leaveSession + " scaffold 1 true";
        leave.runtime("scaffold", "no-material");
        leave.receive(leaveRequest);
        leave.apply();
        publish(leaveState, leaveRequest);
        assert waitForStatus(leaveState, leaveRequest, "no-material", 3000) != null;
        leave.leaveWorld(Settings.WorldState.NOT_READY);
        assert waitForStatus(leaveState, leaveRequest, "not-ready", 3000) != null;
        leave.apply();
        assert waitForStatus(leaveState, leaveRequest, "idle", 3000) != null
                : "leaveWorld must clear runtime state";

        Path stickyState = Files.createTempDirectory("nocturne-runtime-sticky-");
        Settings sticky = new Settings(stickyState);
        sticky.start();
        String stickySession = UUID.randomUUID().toString();
        writeMarker(stickyState, stickySession);
        String stickyRequest = "1 " + stickySession + " names 1 true";
        sticky.runtime("names", "active");
        sticky.labelFailed(true);
        sticky.receive(stickyRequest);
        sticky.apply();
        publish(stickyState, stickyRequest);
        assert waitForStatus(stickyState, stickyRequest, "failed", 3000) != null;
        sticky.leaveWorld(Settings.WorldState.NOT_READY);
        assert waitForStatus(stickyState, stickyRequest, "not-ready", 3000) != null;
        sticky.apply();
        assert waitForStatus(stickyState, stickyRequest, "failed", 3000) != null
                : "leaveWorld must keep labelFailed sticky";
        sticky.labelFailed(false);
        assert waitForStatus(stickyState, stickyRequest, "", 3000) != null
                : "leaveWorld must clear runtime state";

        // 保留临时目录，避免 daemon worker 重建 ack/ack.new 时删除竞态。
        // Keep the temp directory to avoid races with the daemon worker recreating ack files.
        System.out.println(
                "Shared intent cases, 50 changes, scale cases, duplicates, stale revisions, runtime status, ack and restart: OK");
    }

    private static void publish(Path state, String raw) throws IOException {
        Path temp = state.resolve("request.new");
        Files.write(temp, raw.getBytes(StandardCharsets.US_ASCII));
        Files.move(temp, state.resolve("request"), StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING);
    }

    private static void writeMarker(Path state, String session) throws IOException {
        Files.write(state.resolve("runtime"), session.getBytes(StandardCharsets.US_ASCII));
    }

    private static String waitForStatus(Path state, String request, String expected, long timeoutMs)
            throws IOException {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        while (System.nanoTime() < deadline) {
            Path ack = state.resolve("ack");
            if (Files.exists(ack)) {
                String text = new String(Files.readAllBytes(ack), StandardCharsets.US_ASCII);
                int newline = text.indexOf('\n');
                if (newline > 0 && text.startsWith(request + "\n")) {
                    String heartbeat = text.substring(newline + 1);
                    int space = heartbeat.indexOf(' ');
                    String status = space < 0 ? "" : heartbeat.substring(0, space);
                    if (status.equals(expected)) {
                        return text;
                    }
                }
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    private static String waitForAck(Path state, String request, long timeoutMs) throws IOException {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        while (System.nanoTime() < deadline) {
            Path ack = state.resolve("ack");
            if (Files.exists(ack)) {
                String text = new String(Files.readAllBytes(ack), StandardCharsets.US_ASCII);
                if (text.startsWith(request + "\n")) {
                    return text;
                }
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }
}
