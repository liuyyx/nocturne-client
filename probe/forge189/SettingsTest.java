package nocturne;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.List;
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

        // Kill Aura 村民开关：默认 false，接受 true/false，拒绝非法值且不改已应用状态。
        // Kill Aura villagers: default false, accepts true/false, rejects invalid values without changing state.
        Settings villagers = new Settings(Paths.get("."));
        assert !villagers.flag("killAuraVillagers", false)
                : "killAuraVillagers must default false";
        String villagersPrefix = "1 " + UUID.randomUUID() + " killAuraVillagers ";
        villagers.receive(villagersPrefix + "1 true");
        assert !villagers.flag("killAuraVillagers", false)
                : "killAuraVillagers must not apply before a frame";
        villagers.apply();
        assert villagers.flag("killAuraVillagers", false)
                : "killAuraVillagers true not applied";
        villagers.receive(villagersPrefix + "2 false");
        villagers.apply();
        assert !villagers.flag("killAuraVillagers", false)
                : "killAuraVillagers false not applied";
        villagers.receive(villagersPrefix + "3 true");
        villagers.apply();
        for (String invalid : new String[] {"TRUE", "False", "1", "0", "yes", "", "true extra"}) {
            try {
                villagers.receive(villagersPrefix + "4 " + invalid);
                throw new AssertionError("invalid killAuraVillagers accepted: " + invalid);
            } catch (IllegalArgumentException expected) {
                assert villagers.flag("killAuraVillagers", false)
                        : "invalid input changed applied villager value: " + invalid;
            }
        }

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
        runtime.runtime("stealer", "module-failed");
        assert waitForStatus(runtimeState, stealer, "module-failed", 3000) != null
                : "explicit module-failed must not collapse to idle";
        runtime.runtime("stealer", "fault");
        assert waitForStatus(runtimeState, stealer, "module-failed", 3000) != null
                : "legacy fault token normalizes to module-failed";
        runtime.runtime("stealer", "idle");
        assert waitForStatus(runtimeState, stealer, "idle", 3000) != null;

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
        assert waitForStatus(runtimeState, scaleRequest, "active", 3000) != null
                : "nameScale must reflect owning names module state";
        runtime.runtime("nameScale", "active");
        assert waitForStatus(runtimeState, scaleRequest, "active", 3000) != null
                : "unrelated runtime id must not override names module state";
        runtime.labelFailed(true);
        assert waitForStatus(runtimeState, scaleRequest, "failed", 3000) != null
                : "nameScale must reflect names label failure";
        runtime.labelFailed(false);
        assert waitForStatus(runtimeState, scaleRequest, "active", 3000) != null;

        String rangeRequest = "1 " + runtimeSession + " killAuraRange "
                + revision++ + " 4";
        runtime.receive(rangeRequest);
        runtime.apply();
        publish(runtimeState, rangeRequest);
        assert waitForStatus(runtimeState, rangeRequest, "paused-screen", 3000) != null
                : "killAuraRange must reflect owning killAura status";
        runtime.runtime("killAura", "active");
        assert waitForStatus(runtimeState, rangeRequest, "active", 3000) != null;
        runtime.runtime("killAura", "module-failed");
        assert waitForStatus(runtimeState, rangeRequest, "module-failed", 3000) != null;
        runtime.runtime("killAura", "idle");
        assert waitForStatus(runtimeState, rangeRequest, "idle", 3000) != null;

        String delayRequest = "1 " + runtimeSession + " scaffoldDelay "
                + revision++ + " 3";
        runtime.receive(delayRequest);
        runtime.apply();
        publish(runtimeState, delayRequest);
        assert waitForStatus(runtimeState, delayRequest, "no-material", 3000) != null
                : "scaffoldDelay must reflect scaffold without cross-talk";
        String enderRequest = "1 " + runtimeSession + " stealerEnderChest "
                + revision++ + " true";
        runtime.receive(enderRequest);
        runtime.apply();
        publish(runtimeState, enderRequest);
        assert waitForStatus(runtimeState, enderRequest, "idle", 3000) != null
                : "stealerEnderChest must reflect stealer module status";

        String namesOff = "1 " + runtimeSession + " names " + revision++ + " false";
        runtime.receive(namesOff);
        runtime.apply();
        publish(runtimeState, namesOff);
        assert waitForStatus(runtimeState, namesOff, "", 3000) != null
                : "disabled module must stay applied";
        runtime.runtime("names", "active");
        assert waitForStatus(runtimeState, namesOff, "", 3000) != null;
        String disabledScale = "1 " + runtimeSession + " nameScale "
                + revision++ + " 135";
        runtime.receive(disabledScale);
        runtime.apply();
        publish(runtimeState, disabledScale);
        assert waitForStatus(runtimeState, disabledScale, "", 3000) != null
                : "disabled module parameter must stay applied";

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

        // 缺失模块显式 unsupported：启用返回 unsupported-module，关闭回空，marker 不匹配退回旧逻辑。
        // Explicit unsupported module: enabled reports unsupported-module, disabled empty, stale marker falls back.
        Path unsupportedState = Files.createTempDirectory("nocturne-runtime-unsupported-");
        Settings unsupportedSettings = new Settings(unsupportedState);
        unsupportedSettings.start();
        String unsupportedSession = UUID.randomUUID().toString();
        writeMarker(unsupportedState, unsupportedSession);
        unsupportedSettings.declareUnsupported("killAura");
        assert unsupportedSettings.unsupported("killAura");
        assert !unsupportedSettings.unsupported("scaffold");
        String unsupportedOn = "1 " + unsupportedSession + " killAura 1 true";
        unsupportedSettings.runtime("killAura", "active");
        unsupportedSettings.receive(unsupportedOn);
        unsupportedSettings.apply();
        publish(unsupportedState, unsupportedOn);
        assert waitForStatus(unsupportedState, unsupportedOn, "unsupported-module", 3000) != null
                : "declared unsupported module must report unsupported-module";
        String unsupportedOff = "1 " + unsupportedSession + " killAura 2 false";
        unsupportedSettings.receive(unsupportedOff);
        unsupportedSettings.apply();
        publish(unsupportedState, unsupportedOff);
        assert waitForStatus(unsupportedState, unsupportedOff, "", 3000) != null
                : "disabled unsupported module must stay applied";
        String unsupportedParam = "1 " + unsupportedSession + " killAuraRange 3 4";
        unsupportedSettings.receive(unsupportedParam);
        unsupportedSettings.apply();
        publish(unsupportedState, unsupportedParam);
        assert waitForStatus(unsupportedState, unsupportedParam, "unsupported-module",
                3000) != null
                : "parameter owned by unsupported module must report unsupported-module";
        String unsupportedOther = "1 " + unsupportedSession + " scaffoldDelay 4 3";
        unsupportedSettings.receive(unsupportedOther);
        unsupportedSettings.apply();
        publish(unsupportedState, unsupportedOther);
        assert waitForStatus(unsupportedState, unsupportedOther, "", 3000) != null
                : "unrelated module parameter must not inherit unsupported status";

        Path unsupportedStale = Files.createTempDirectory("nocturne-runtime-unsupported-stale-");
        Settings unsupportedStaleSettings = new Settings(unsupportedStale);
        unsupportedStaleSettings.start();
        String unsupportedStaleSession = UUID.randomUUID().toString();
        writeMarker(unsupportedStale, UUID.randomUUID().toString());
        unsupportedStaleSettings.declareUnsupported("killAura");
        String unsupportedStaleRequest = "1 " + unsupportedStaleSession + " killAura 1 true";
        unsupportedStaleSettings.receive(unsupportedStaleRequest);
        unsupportedStaleSettings.apply();
        publish(unsupportedStale, unsupportedStaleRequest);
        assert waitForStatus(unsupportedStale, unsupportedStaleRequest, "", 3000) != null
                : "stale marker must keep legacy applied status for unsupported module";

        // Marker 不匹配保持旧兼容：请求仍接受，状态回退空(legacy applied)。
        // Marker mismatch stays legacy compatible: requests accepted with empty status.
        Path sessionState = Files.createTempDirectory("nocturne-session-compat-");
        Settings sessionSettings = new Settings(sessionState);
        sessionSettings.start();
        String sessionA = UUID.randomUUID().toString();
        String sessionB = UUID.randomUUID().toString();
        writeMarker(sessionState, sessionA);
        String a2 = "1 " + sessionA + " names 2 true";
        sessionSettings.receive(a2);
        sessionSettings.apply();
        publish(sessionState, a2);
        assert waitForStatus(sessionState, a2, "", 3000) != null;
        String b1 = "1 " + sessionB + " names 1 false";
        sessionSettings.receive(b1);
        sessionSettings.apply();
        publish(sessionState, b1);
        assert waitForStatus(sessionState, b1, "", 3000) != null
                : "marker mismatch must still accept request with legacy empty status";
        String a3 = "1 " + sessionA + " names 3 true";
        sessionSettings.receive(a3);
        sessionSettings.apply();
        publish(sessionState, a3);
        assert waitForStatus(sessionState, a3, "", 3000) != null
                : "later session change remains compatible";

        // 多模块 runtime 顺序/并发：各 id 独立返回 active/idle/disabled，不串值。
        // Multi-module runtime sequential/concurrent: per-id active/idle/disabled without cross-talk.
        Path multiState = Files.createTempDirectory("nocturne-runtime-multi-");
        Settings multi = new Settings(multiState);
        multi.start();
        String multiSession = UUID.randomUUID().toString();
        writeMarker(multiState, multiSession);
        int multiRevision = 1;
        String multiKill = "1 " + multiSession + " killAura " + multiRevision++ + " true";
        multi.receive(multiKill);
        multi.apply();
        publish(multiState, multiKill);
        assert waitForStatus(multiState, multiKill, "idle", 3000) != null;
        String multiScaffold = "1 " + multiSession + " scaffold " + multiRevision++ + " true";
        multi.receive(multiScaffold);
        multi.apply();
        publish(multiState, multiScaffold);
        assert waitForStatus(multiState, multiScaffold, "idle", 3000) != null;
        String multiStealer = "1 " + multiSession + " stealer " + multiRevision++ + " true";
        multi.receive(multiStealer);
        multi.apply();
        publish(multiState, multiStealer);
        assert waitForStatus(multiState, multiStealer, "idle", 3000) != null;
        for (int i = 0; i < 200; i++) {
            multi.runtime("killAura", (i & 1) == 0 ? "active" : "paused-screen");
            multi.runtime("scaffold", (i & 1) == 0 ? "no-material" : "idle");
            multi.runtime("stealer", (i & 1) == 0 ? "paused-screen" : "active");
        }
        multi.runtime("killAura", "active");
        multi.runtime("scaffold", "no-material");
        multi.runtime("stealer", "paused-screen");
        String multiKillActive = "1 " + multiSession + " killAura " + multiRevision++ + " true";
        multi.receive(multiKillActive);
        multi.apply();
        publish(multiState, multiKillActive);
        assert waitForStatus(multiState, multiKillActive, "active", 3000) != null;
        String multiScaffoldMaterial = "1 " + multiSession + " scaffold " + multiRevision++ + " true";
        multi.receive(multiScaffoldMaterial);
        multi.apply();
        publish(multiState, multiScaffoldMaterial);
        assert waitForStatus(multiState, multiScaffoldMaterial, "no-material", 3000) != null;
        String multiStealerPaused = "1 " + multiSession + " stealer " + multiRevision++ + " true";
        multi.receive(multiStealerPaused);
        multi.apply();
        publish(multiState, multiStealerPaused);
        assert waitForStatus(multiState, multiStealerPaused, "paused-screen", 3000) != null;
        String multiStealerOff = "1 " + multiSession + " stealer " + multiRevision++ + " false";
        multi.receive(multiStealerOff);
        multi.apply();
        publish(multiState, multiStealerOff);
        assert waitForStatus(multiState, multiStealerOff, "", 3000) != null
                : "disabled module must report empty status";
        String multiKillAfterDisable = "1 " + multiSession + " killAura " + multiRevision++ + " true";
        multi.receive(multiKillAfterDisable);
        multi.apply();
        publish(multiState, multiKillAfterDisable);
        assert waitForStatus(multiState, multiKillAfterDisable, "active", 3000) != null
                : "disabling another module must not cross-talk runtime status";
        String multiStealerOn = "1 " + multiSession + " stealer " + multiRevision++ + " true";
        multi.receive(multiStealerOn);
        multi.apply();
        publish(multiState, multiStealerOn);
        assert waitForStatus(multiState, multiStealerOn, "paused-screen", 3000) != null
                : "re-enabled module must keep its own runtime token";
        multi.runtime("scaffold", null);
        String multiScaffoldIdle = "1 " + multiSession + " scaffold " + multiRevision++ + " true";
        multi.receive(multiScaffoldIdle);
        multi.apply();
        publish(multiState, multiScaffoldIdle);
        assert waitForStatus(multiState, multiScaffoldIdle, "idle", 3000) != null
                : "cleared runtime token must fall back to idle";

        // 延迟记录: 文件 mtime 为发布时刻，首个呈现帧消费一次，拒绝请求不记录。
        // Latency: file mtime is publish time, consumed once by the first frame, rejected raw ignored.
        Path latencyState = Files.createTempDirectory("nocturne-latency-");
        Settings latency = new Settings(latencyState);
        latency.start();
        String latencySession = UUID.randomUUID().toString();
        String latencyRaw = "1 " + latencySession + " names 1 true";
        long publishMs = 1_700_000_000_000L;
        assert latency.apply(true);
        publishAt(latencyState, latencyRaw, publishMs);
        assert waitForAck(latencyState, latencyRaw, 3000) != null
                : "latency request not acknowledged";
        latency.logLatency(publishMs + 15, latencyState);
        Path latencyLog = latencyState.resolve("latency.jsonl");
        String expected = "{\"id\":\"names\",\"revision\":1,\"publishMs\":" + publishMs
                + ",\"frameMs\":" + (publishMs + 15) + ",\"ms\":15}\n";
        assert new String(Files.readAllBytes(latencyLog), StandardCharsets.US_ASCII)
                .equals(expected) : "latency record mismatch";
        latency.logLatency(publishMs + 25, latencyState);
        assert Files.readAllLines(latencyLog).size() == 1 : "duplicate latency record";
        publishAt(latencyState, "not-a-request", publishMs + 100);
        Thread.sleep(500);
        latency.logLatency(publishMs + 115, latencyState);
        assert Files.readAllLines(latencyLog).size() == 1 : "rejected request recorded latency";
        String staleLatency = "1 " + latencySession + " names 1 false";
        publishAt(latencyState, staleLatency, publishMs + 200);
        Thread.sleep(500);
        latency.logLatency(publishMs + 215, latencyState);
        assert Files.readAllLines(latencyLog).size() == 1 : "stale request recorded latency";
        String clearLatency = "1 " + latencySession + " names 2 false";
        publishAt(latencyState, clearLatency, publishMs + 300);
        assert waitForAck(latencyState, clearLatency, 3000) != null
                : "latency clear request not acknowledged";
        latency.leaveWorld(Settings.WorldState.NOT_READY);
        latency.logLatency(publishMs + 315, latencyState);
        assert Files.readAllLines(latencyLog).size() == 1
                : "leaveWorld must clear pending latency";

        Path menuState = Files.createTempDirectory("nocturne-latency-menu-");
        Settings menuLatency = new Settings(menuState);
        menuLatency.start();
        String menuRaw = "1 " + UUID.randomUUID() + " names 1 true";
        publishAt(menuState, menuRaw, publishMs);
        assert waitForAck(menuState, menuRaw, 3000) != null
                : "menu latency request not acknowledged";
        menuLatency.logLatency(publishMs + 15, menuState);
        assert !Files.exists(menuState.resolve("latency.jsonl"))
                : "menu/non-world request recorded latency";

        Path queueState = Files.createTempDirectory("nocturne-latency-queue-");
        Settings queueLatency = new Settings(queueState);
        queueLatency.start();
        assert queueLatency.apply(true);
        String queueSession = UUID.randomUUID().toString();
        String firstRaw = "1 " + queueSession + " names 1 true";
        String secondRaw = "1 " + queueSession + " names 2 false";
        long firstMs = 1_700_000_100_000L;
        long secondMs = firstMs + 40;
        publishAt(queueState, firstRaw, firstMs);
        assert waitForAck(queueState, firstRaw, 3000) != null
                : "queue first request not acknowledged";
        publishAt(queueState, secondRaw, secondMs);
        assert waitForAck(queueState, secondRaw, 3000) != null
                : "queue second request not acknowledged";
        queueLatency.logLatency(secondMs + 20, queueState);
        Path queueLog = queueState.resolve("latency.jsonl");
        List<String> queueLines = Files.readAllLines(queueLog);
        assert queueLines.size() == 2 : "same-frame queued requests must both be logged";
        assert queueLines.get(0).contains("\"revision\":1")
                && queueLines.get(0).contains("\"ms\":60")
                : "first queued latency mismatch: " + queueLines.get(0);
        assert queueLines.get(1).contains("\"revision\":2")
                && queueLines.get(1).contains("\"ms\":20")
                : "second queued latency mismatch: " + queueLines.get(1);
        queueLatency.logLatency(secondMs + 30, queueState);
        assert Files.readAllLines(queueLog).size() == 2 : "queue must be drained";

        // 拆分轮询: 新 raw 在 50ms 内 ack；无新 raw 不按 5ms 重写 ack，200ms 心跳仍生效。
        // Split polling: new raw ack within 50ms; no 5ms ack rewrites; 200ms heartbeat remains.
        Path fastState = Files.createTempDirectory("nocturne-fast-ack-");
        Settings fast = new Settings(fastState);
        fast.start();
        assert fast.apply(true);
        String fastSession = UUID.randomUUID().toString();
        String warmRaw = "1 " + fastSession + " names 1 true";
        publish(fastState, warmRaw);
        assert waitForAck(fastState, warmRaw, 3000) != null
                : "fast warmup request not acknowledged";
        String fastRaw = "1 " + fastSession + " names 2 false";
        long ackStarted = System.nanoTime();
        publish(fastState, fastRaw);
        String fastAck = waitForAckWithin(fastState, fastRaw, 200);
        long ackMs = (System.nanoTime() - ackStarted) / 1_000_000L;
        assert fastAck != null && ackMs < 50 : "new raw ack took " + ackMs + "ms";
        String firstAck = new String(Files.readAllBytes(fastState.resolve("ack")),
                StandardCharsets.US_ASCII);
        Thread.sleep(80);
        String unchangedAck = new String(Files.readAllBytes(fastState.resolve("ack")),
                StandardCharsets.US_ASCII);
        assert unchangedAck.equals(firstAck) : "ack rewritten without new raw/status change";
        String heartbeatAck = waitForAckChange(fastState, firstAck, 1000);
        assert heartbeatAck != null && heartbeatAck.startsWith(fastRaw + "\n")
                : "ack heartbeat not written";
        long statusStarted = System.nanoTime();
        fast.apply();
        String statusAck = waitForStatus(fastState, fastRaw, "", 250);
        long statusMs = (System.nanoTime() - statusStarted) / 1_000_000L;
        assert statusAck != null && statusMs < 50 : "status change ack took " + statusMs + "ms";

        // Owner 线程校验、start 幂等、stop 回收与重启 hello；worker 同步/ack 不受校验影响。
        // Owner checks, idempotent start, stop cleanup and hello on restart; worker sync/ack still works.
        Path lifecycleState = Files.createTempDirectory("nocturne-lifecycle-");
        int baselineThreads = settingsThreadCount();
        Settings lifecycle = new Settings(lifecycleState);
        lifecycle.stop();
        lifecycle.start();
        lifecycle.start();
        assert settingsThreadCount() == baselineThreads + 1
                : "start must create exactly one worker";
        Files.write(lifecycleState.resolve("hello"), "stale".getBytes(StandardCharsets.US_ASCII));
        lifecycle.stop();
        lifecycle.stop();
        assert settingsThreadCount() == baselineThreads : "stop must terminate worker";
        lifecycle.start();
        assert settingsThreadCount() == baselineThreads + 1 : "restart must start a new worker";
        String restartedHello = new String(Files.readAllBytes(lifecycleState.resolve("hello")),
                StandardCharsets.US_ASCII);
        assert !restartedHello.equals("stale") : "restart must rewrite hello";
        String lifecycleSession = UUID.randomUUID().toString();
        String lifecycleRaw = "1 " + lifecycleSession + " names 1 false";
        lifecycle.receive(lifecycleRaw);
        lifecycle.apply();
        publish(lifecycleState, lifecycleRaw);
        assert waitForAck(lifecycleState, lifecycleRaw, 3000) != null
                : "owner checks broke worker ack";
        assertOwnerRejected("apply", () -> lifecycle.apply());
        assertOwnerRejected("leaveWorld",
                () -> lifecycle.leaveWorld(Settings.WorldState.NOT_READY));
        assertOwnerRejected("runtime", () -> lifecycle.runtime("names", "active"));
        assertOwnerRejected("receive", () -> lifecycle.receive(lifecycleRaw));
        lifecycle.stop();
        assert settingsThreadCount() == baselineThreads : "final stop must terminate worker";

        // 保留临时目录，避免 daemon worker 重建 ack/ack.new 时删除竞态。
        // Keep the temp directory to avoid races with the daemon worker recreating ack files.
        System.out.println(
                "Shared intent cases, 50 changes, scale cases, duplicates, stale revisions, runtime status, ack, latency and restart: OK");
    }

    private static int settingsThreadCount() {
        int count = 0;
        for (Thread thread : Thread.getAllStackTraces().keySet()) {
            if (thread.isAlive() && "Nocturne settings".equals(thread.getName())) {
                count++;
            }
        }
        return count;
    }

    private static void assertOwnerRejected(String name, Runnable action)
            throws InterruptedException {
        boolean[] rejected = new boolean[1];
        Throwable[] failure = new Throwable[1];
        Thread thread = new Thread(() -> {
            try {
                action.run();
            } catch (IllegalStateException expected) {
                rejected[0] = true;
            } catch (Throwable error) {
                failure[0] = error;
            }
        }, "settings-owner-check-" + name);
        thread.start();
        thread.join(3000);
        assert !thread.isAlive() : name + " owner check hung";
        assert failure[0] == null : name + " threw " + failure[0];
        assert rejected[0] : name + " accepted cross-thread call";
    }

    private static void publish(Path state, String raw) throws IOException {
        Path temp = state.resolve("request.new");
        Files.write(temp, raw.getBytes(StandardCharsets.US_ASCII));
        Files.move(temp, state.resolve("request"), StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING);
    }

    private static void publishAt(Path state, String raw, long mtimeMs) throws IOException {
        Path temp = state.resolve("request.new");
        Files.write(temp, raw.getBytes(StandardCharsets.US_ASCII));
        Files.setLastModifiedTime(temp, FileTime.fromMillis(mtimeMs));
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
                Thread.sleep(5);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    private static String waitForAckWithin(Path state, String request, long timeoutMs)
            throws IOException {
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
                Thread.sleep(1);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    private static String waitForAckChange(Path state, String previous, long timeoutMs)
            throws IOException {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        while (System.nanoTime() < deadline) {
            Path ack = state.resolve("ack");
            if (Files.exists(ack)) {
                String text = new String(Files.readAllBytes(ack), StandardCharsets.US_ASCII);
                if (!text.equals(previous)) {
                    return text;
                }
            }
            try {
                Thread.sleep(5);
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
