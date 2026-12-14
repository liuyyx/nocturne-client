package probe.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.Stream;

public final class HistoryGuardsTest {
    private static int passed;

    public static void main(String[] args) throws Exception {
        FutureConfigGuardTest.run();
        LifecycleTest.run();
        test("camera view shapes agree without relying on ordinals", () -> {
            check(CameraView.fromHost(0) == CameraView.FIRST_PERSON, "legacy first");
            check(CameraView.fromHost(1) == CameraView.THIRD_PERSON_BACK, "legacy back");
            check(CameraView.fromHost(2) == CameraView.THIRD_PERSON_FRONT, "legacy front");
            check(CameraView.fromHost(HostView.FIRST_PERSON) == CameraView.FIRST_PERSON, "direct first");
            check(CameraView.fromHost(HostView.THIRD_PERSON_BACK) == CameraView.THIRD_PERSON_BACK, "direct back");
            check(CameraView.fromHost(HostView.THIRD_PERSON_FRONT) == CameraView.THIRD_PERSON_FRONT, "direct front");
            check(CameraView.fromHost(java.util.Optional.of(HostView.THIRD_PERSON_FRONT))
                    == CameraView.THIRD_PERSON_FRONT, "wrapped front");
            for (Object invalid : new Object[] {null, -1, "FIRST_PERSON", HostView.UNKNOWN,
                    java.util.Optional.empty()}) {
                check(CameraView.fromHost(invalid) == CameraView.UNAVAILABLE, "accepted " + invalid);
            }
        });
        System.out.println("HistoryGuardsTest: " + passed + " tests passed");
    }

    private enum HostView {
        THIRD_PERSON_FRONT,
        FIRST_PERSON,
        UNKNOWN,
        THIRD_PERSON_BACK
    }

    private static void test(String name, CheckedRunnable body) throws Exception {
        body.run();
        passed++;
        System.out.println("PASS " + name);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static <T extends Throwable> T expectThrows(
            Class<T> type, CheckedRunnable action) {
        try {
            action.run();
        } catch (Throwable error) {
            if (type.isInstance(error)) {
                return type.cast(error);
            }
            throw new AssertionError("Expected " + type.getSimpleName()
                    + " but got " + error, error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void inTemp(PathConsumer body) throws Exception {
        Path directory = Files.createTempDirectory("nocturne-history-guards-");
        try {
            body.run(directory);
        } finally {
            if (Files.exists(directory)) {
                try (Stream<Path> paths = Files.walk(directory)) {
                    paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException error) {
                            throw new CleanupFailure(error);
                        }
                    });
                } catch (CleanupFailure error) {
                    throw error.error;
                }
            }
        }
    }

    private static Snapshot snapshot(Path path) throws Exception {
        byte[] bytes = Files.readAllBytes(path);
        return new Snapshot(path, bytes, sha256(bytes));
    }

    private static void assertUnchanged(Snapshot expected) throws Exception {
        byte[] actual = Files.readAllBytes(expected.path);
        check(Arrays.equals(expected.bytes, actual),
                expected.path + " bytes changed");
        check(expected.hash.equals(sha256(actual)),
                expected.path + " SHA-256 changed");
    }

    private static void assertContent(Path path, byte[] expected) throws Exception {
        byte[] actual = Files.readAllBytes(path);
        check(Arrays.equals(expected, actual), path + " has unexpected bytes");
        check(sha256(expected).equals(sha256(actual)), path + " has unexpected hash");
    }

    private static String sha256(byte[] bytes) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder text = new StringBuilder(digest.length * 2);
        for (byte value : digest) {
            text.append(String.format("%02x", value & 0xff));
        }
        return text.toString();
    }

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private interface CheckedRunnable {
        void run() throws Exception;
    }

    private interface PathConsumer {
        void run(Path path) throws Exception;
    }

    private static final class CleanupFailure extends RuntimeException {
        final IOException error;

        CleanupFailure(IOException error) {
            this.error = error;
        }
    }

    private static final class Snapshot {
        final Path path;
        final byte[] bytes;
        final String hash;

        Snapshot(Path path, byte[] bytes, String hash) {
            this.path = path;
            this.bytes = bytes;
            this.hash = hash;
        }
    }

    /** Config regression suite, including the deliberately broken old store. */
    static final class FutureConfigGuardTest {
        static void run() throws Exception {
            test("legacy future config is overwritten", FutureConfigGuardTest::legacyOverwrites);
            test("future config survives startup, set, two closes and restart",
                    FutureConfigGuardTest::futureIsByteImmutable);
            test("future config can only saveAs a new path",
                    FutureConfigGuardTest::futureSaveAs);
            test("current config saves atomically and rotates backup",
                    FutureConfigGuardTest::currentSaveAndBackup);
            test("unknown current field is explicit and non-mutating",
                    FutureConfigGuardTest::unknownField);
            test("missing current fields are explicit and non-mutating",
                    FutureConfigGuardTest::missingFields);
            test("invalid values and unknown set keys are rejected",
                    FutureConfigGuardTest::invalidValues);
        }

        private static void legacyOverwrites() throws Exception {
            inTemp(directory -> {
                Path main = directory.resolve("config.txt");
                Path backup = directory.resolve("config.txt.bak");
                byte[] originalMain = utf8("version=8\nenabled=true\nfuture=x\n");
                byte[] originalBackup = new byte[]{0, 1, 2, 3, -1};
                Files.write(main, originalMain);
                Files.write(backup, originalBackup);

                LegacyFutureConfig legacy = new LegacyFutureConfig(main);
                legacy.start();
                legacy.set("enabled", "false");
                legacy.close();
                legacy.close();

                check(!Arrays.equals(originalMain, Files.readAllBytes(main)),
                        "legacy negative control did not overwrite main");
                check(!Arrays.equals(originalBackup, Files.readAllBytes(backup)),
                        "legacy negative control did not overwrite backup");
            });
        }

        private static void futureIsByteImmutable() throws Exception {
            inTemp(directory -> {
                Path main = directory.resolve("config.txt");
                Path backup = directory.resolve("config.txt.bak");
                Files.write(main, utf8("version=9\nfuture_only=opaque\n"));
                Files.write(backup, new byte[]{9, 8, 7, 0, -1});
                Snapshot mainBefore = snapshot(main);
                Snapshot backupBefore = snapshot(backup);

                FutureConfigGuard guard = new FutureConfigGuard(main);
                check(guard.status() == FutureConfigGuard.Status.READ_ONLY_FUTURE_VERSION,
                        "future version was not reported read-only");
                check(guard.sourceVersion() == 9, "source version was not retained");
                assertUnchanged(mainBefore);
                assertUnchanged(backupBefore);
                check(guard.set("enabled", "false")
                                == FutureConfigGuard.Result.READ_ONLY_FUTURE_VERSION,
                        "set did not return READ_ONLY_FUTURE_VERSION");
                guard.close();
                guard.close();
                assertUnchanged(mainBefore);
                assertUnchanged(backupBefore);

                FutureConfigGuard restarted = new FutureConfigGuard(main);
                restarted.close();
                restarted.close();
                assertUnchanged(mainBefore);
                assertUnchanged(backupBefore);
            });
        }

        private static void futureSaveAs() throws Exception {
            inTemp(directory -> {
                Path main = directory.resolve("future.txt");
                Path backup = directory.resolve("future.txt.bak");
                byte[] future = utf8("version=12\nnew_shape={ arbitrary }\n");
                Files.write(main, future);
                Files.write(backup, utf8("different backup"));
                Snapshot mainBefore = snapshot(main);
                Snapshot backupBefore = snapshot(backup);
                FutureConfigGuard guard = new FutureConfigGuard(main);

                Path exported = directory.resolve("exported.txt");
                guard.saveAs(exported);
                assertContent(exported, future);
                Snapshot exportBefore = snapshot(exported);
                expectThrows(FileAlreadyExistsException.class, () -> guard.saveAs(exported));
                expectThrows(IllegalArgumentException.class, () -> guard.saveAs(main));
                expectThrows(IllegalArgumentException.class, () -> guard.saveAs(backup));
                assertUnchanged(exportBefore);
                assertUnchanged(mainBefore);
                assertUnchanged(backupBefore);
            });
        }

        private static void currentSaveAndBackup() throws Exception {
            inTemp(directory -> {
                Path main = directory.resolve("config.txt");
                Path backup = directory.resolve("config.txt.bak");
                byte[] original = utf8("version=1\nenabled=false\n");
                byte[] enabled = utf8("version=1\nenabled=true\n");
                Files.write(main, original);
                Files.write(backup, utf8("old unrelated backup"));
                FutureConfigGuard guard = new FutureConfigGuard(main);

                check(guard.set("enabled", "true") == FutureConfigGuard.Result.SAVED,
                        "current config was not saved");
                assertContent(main, enabled);
                assertContent(backup, original);
                check(guard.set("enabled", "false") == FutureConfigGuard.Result.SAVED,
                        "second current save failed");
                assertContent(main, original);
                assertContent(backup, enabled);

                Snapshot mainBeforeExport = snapshot(main);
                Snapshot backupBeforeExport = snapshot(backup);
                Path exported = directory.resolve("copy.txt");
                guard.saveAs(exported);
                assertContent(exported, original);
                assertUnchanged(mainBeforeExport);
                assertUnchanged(backupBeforeExport);
                guard.close();
                guard.close();
                assertUnchanged(mainBeforeExport);
                assertUnchanged(backupBeforeExport);
            });
        }

        private static void unknownField() throws Exception {
            inTemp(directory -> {
                Path main = directory.resolve("config.txt");
                Path backup = directory.resolve("config.txt.bak");
                Files.write(main, utf8("version=1\nenabled=true\nunknown=true\n"));
                Files.write(backup, utf8("backup"));
                Snapshot mainBefore = snapshot(main);
                Snapshot backupBefore = snapshot(backup);
                expectThrows(IllegalArgumentException.class,
                        () -> new FutureConfigGuard(main));
                assertUnchanged(mainBefore);
                assertUnchanged(backupBefore);
            });
        }

        private static void missingFields() throws Exception {
            inTemp(directory -> {
                Path main = directory.resolve("config.txt");
                Path backup = directory.resolve("config.txt.bak");
                Files.write(backup, utf8("backup"));
                Snapshot backupBefore = snapshot(backup);

                Files.write(main, utf8("version=1\n"));
                Snapshot missingEnabled = snapshot(main);
                expectThrows(IllegalArgumentException.class,
                        () -> new FutureConfigGuard(main));
                assertUnchanged(missingEnabled);
                assertUnchanged(backupBefore);

                Files.write(main, utf8("enabled=true\n"));
                Snapshot missingVersion = snapshot(main);
                expectThrows(IllegalArgumentException.class,
                        () -> new FutureConfigGuard(main));
                assertUnchanged(missingVersion);
                assertUnchanged(backupBefore);
            });
        }

        private static void invalidValues() throws Exception {
            inTemp(directory -> {
                Path main = directory.resolve("config.txt");
                Path backup = directory.resolve("config.txt.bak");
                Files.write(main, utf8("version=1\nenabled=perhaps\n"));
                Files.write(backup, utf8("backup"));
                Snapshot invalidMain = snapshot(main);
                Snapshot backupBefore = snapshot(backup);
                expectThrows(IllegalArgumentException.class,
                        () -> new FutureConfigGuard(main));
                assertUnchanged(invalidMain);
                assertUnchanged(backupBefore);

                Files.write(main, utf8("version=1\nenabled=false\n"));
                FutureConfigGuard guard = new FutureConfigGuard(main);
                Snapshot validMain = snapshot(main);
                expectThrows(IllegalArgumentException.class,
                        () -> guard.set("unknown", "true"));
                expectThrows(IllegalArgumentException.class,
                        () -> guard.set("enabled", "yes"));
                assertUnchanged(validMain);
                assertUnchanged(backupBefore);
            });
        }

        /** Test-only historical failure: every lifecycle action overwrites both files. */
        private static final class LegacyFutureConfig {
            private final Path main;
            private final Path backup;

            LegacyFutureConfig(Path main) {
                this.main = main;
                backup = main.resolveSibling(main.getFileName().toString() + ".bak");
            }

            void start() throws IOException {
                overwrite();
            }

            void set(String key, String value) throws IOException {
                overwrite();
            }

            void close() throws IOException {
                overwrite();
            }

            private void overwrite() throws IOException {
                if (Files.exists(main)) {
                    Files.write(backup, Files.readAllBytes(main));
                }
                Files.write(main, utf8("version=1\nenabled=false\n"));
            }
        }
    }

    static final class LifecycleTest {
        static void run() throws Exception {
            test("update failure is isolated until explicit recovery", LifecycleTest::isolatedUpdateFailure);
            test("legacy lifecycle repeats start and updates after stop",
                    LifecycleTest::legacyFaults);
            test("enable, leave, pause-disable, enter and re-enable",
                    LifecycleTest::activationSequence);
            test("pause and resume form separate activation periods",
                    LifecycleTest::pauseResume);
            test("start failure is sticky until explicit recover",
                    LifecycleTest::failedStartAndRecover);
            test("world transitions never duplicate start or retain updates",
                    LifecycleTest::worldTransitions);
        }

        private static void isolatedUpdateFailure() {
            RuntimeException fault = new IllegalStateException("component update");
            RuntimeException cleanup = new IllegalStateException("component cleanup");
            int[] stops = {0};
            Lifecycle broken = new Lifecycle(new Lifecycle.Listener() {
                @Override
                public void start() {
                    // This component fails only on its first update.
                }

                @Override
                public void update(int count) {
                    if (stops[0] == 0) {
                        throw fault;
                    }
                }

                @Override
                public void stop() {
                    if (++stops[0] == 1) {
                        throw cleanup;
                    }
                }
            });
            Lifecycle neighbor = new Lifecycle(new RecordingListener());
            broken.enable();
            neighbor.enable();
            broken.enterWorld();
            neighbor.enterWorld();
            check(broken.update() == 0 && neighbor.update() == 1, "failure interrupted dispatch");
            check(broken.state() == Lifecycle.State.FAILED && broken.failure() == fault,
                    "component failure lost");
            check(fault.getSuppressed().length == 1 && fault.getSuppressed()[0] == cleanup,
                    "cleanup failure lost");
            broken.leaveWorld();
            broken.enterWorld();
            check(broken.update() == 0 && stops[0] == 1 && neighbor.update() == 2,
                    "failed component retried or neighbor stalled");
            check(broken.recover() == Lifecycle.State.ACTIVE && broken.update() == 1,
                    "explicit recovery did not start a new activation");
        }

        private static void legacyFaults() {
            LegacyListener listener = new LegacyListener();
            LegacyLifecycle legacy = new LegacyLifecycle(listener);
            legacy.enable();
            legacy.enable();
            legacy.enterWorld();
            check(listener.starts == 3, "legacy negative control missed duplicate starts");
            int beforeDisable = legacy.update();
            legacy.disable();
            int afterDisable = legacy.update();
            check(afterDisable == beforeDisable + 1,
                    "legacy negative control missed post-stop update");
            check(listener.stops == 0, "legacy negative control unexpectedly stopped");
        }

        private static void activationSequence() {
            RecordingListener listener = new RecordingListener();
            Lifecycle lifecycle = new Lifecycle(listener);
            check(lifecycle.enable() == Lifecycle.State.READY, "enable without world");
            check(lifecycle.enterWorld() == Lifecycle.State.ACTIVE, "enter did not activate");
            check(listener.starts == 1, "first activation did not start exactly once");
            check(lifecycle.update() == 1 && lifecycle.update() == 2,
                    "active updates were not counted");

            check(lifecycle.leaveWorld() == Lifecycle.State.READY, "leave did not deactivate");
            check(listener.stops == 1, "leave did not stop exactly once");
            int updateCalls = listener.updateCalls;
            check(lifecycle.update() == 0, "update survived leaveWorld");
            lifecycle.pause(true);
            check(lifecycle.disable() == Lifecycle.State.DISABLED, "disable while paused");
            check(lifecycle.enterWorld() == Lifecycle.State.DISABLED,
                    "disabled lifecycle entered active state");
            check(lifecycle.enable() == Lifecycle.State.ACTIVE,
                    "re-enable retained stale pause state");
            check(listener.starts == 2, "re-enable did not start a new activation");
            check(lifecycle.update() == 1 && listener.lastUpdates == 1,
                    "new activation retained old update count");
            lifecycle.enable();
            check(listener.starts == 2, "repeated enable restarted listener");
            lifecycle.disable();
            lifecycle.disable();
            check(listener.stops == 2, "repeated disable was not idempotent");
            check(lifecycle.update() == 0 && listener.updateCalls == updateCalls + 1,
                    "stopped lifecycle delivered stale updates");
        }

        private static void pauseResume() {
            RecordingListener listener = new RecordingListener();
            Lifecycle lifecycle = new Lifecycle(listener);
            lifecycle.enable();
            lifecycle.enterWorld();
            check(lifecycle.update() == 1, "initial update missing");
            check(lifecycle.pause(true) == Lifecycle.State.READY, "pause did not deactivate");
            lifecycle.pause(true);
            check(listener.stops == 1, "repeated pause stopped twice");
            check(lifecycle.update() == 0, "paused update was delivered");
            check(lifecycle.pause(false) == Lifecycle.State.ACTIVE, "resume did not activate");
            check(listener.starts == 2, "resume did not start exactly once");
            check(lifecycle.update() == 1 && listener.lastUpdates == 1,
                    "resume retained stale update count");
        }

        private static void failedStartAndRecover() {
            RecordingListener listener = new RecordingListener();
            listener.failStarts = 1;
            Lifecycle lifecycle = new Lifecycle(listener);
            lifecycle.enable();
            check(lifecycle.enterWorld() == Lifecycle.State.FAILED,
                    "start exception did not return FAILED");
            check(listener.starts == 1 && lifecycle.failure() != null,
                    "start failure was not observable");
            for (int index = 0; index < 5; index++) {
                check(lifecycle.update() == 0, "failed lifecycle updated");
                lifecycle.enable();
                lifecycle.enterWorld();
            }
            check(listener.starts == 1, "failed start was retried per frame/event");
            check(lifecycle.recover() == Lifecycle.State.ACTIVE,
                    "explicit recover did not retry start");
            check(listener.starts == 2 && lifecycle.failure() == null,
                    "recover did not clear failure after success");
            check(lifecycle.update() == 1, "recovered lifecycle did not update");
            lifecycle.disable();
            check(listener.stops == 1, "recovered lifecycle did not stop once");

            RecordingListener deferredListener = new RecordingListener();
            deferredListener.failStarts = 1;
            Lifecycle deferred = new Lifecycle(deferredListener);
            deferred.enable();
            deferred.enterWorld();
            deferred.leaveWorld();
            check(deferred.recover() == Lifecycle.State.READY,
                    "recover outside world should not start");
            check(deferredListener.starts == 1, "deferred recover started prematurely");
            check(deferred.enterWorld() == Lifecycle.State.ACTIVE,
                    "recovered lifecycle could not enter world");
            check(deferredListener.starts == 2, "deferred retry count was not one");
        }

        private static void worldTransitions() {
            RecordingListener listener = new RecordingListener();
            Lifecycle lifecycle = new Lifecycle(listener);
            lifecycle.enable();
            for (int activation = 1; activation <= 3; activation++) {
                check(lifecycle.enterWorld() == Lifecycle.State.ACTIVE,
                        "world activation missing");
                lifecycle.enterWorld();
                check(listener.starts == activation,
                        "duplicate enterWorld caused duplicate start");
                check(lifecycle.update() == 1 && listener.lastUpdates == 1,
                        "world activation retained updates");
                check(lifecycle.leaveWorld() == Lifecycle.State.READY,
                        "world leave did not deactivate");
                lifecycle.leaveWorld();
                check(listener.stops == activation, "world leave stop was not idempotent");
                int calls = listener.updateCalls;
                check(lifecycle.update() == 0 && listener.updateCalls == calls,
                        "world leave delivered stale update");
            }
            lifecycle.disable();
            check(listener.starts == 3 && listener.stops == 3,
                    "world transition start/stop counts differ");
        }

        private static class RecordingListener implements Lifecycle.Listener {
            int starts;
            int stops;
            int updateCalls;
            int lastUpdates;
            int failStarts;

            @Override
            public void start() {
                starts++;
                if (starts <= failStarts) {
                    throw new IllegalStateException("intentional start failure");
                }
            }

            @Override
            public void update(int updates) {
                updateCalls++;
                lastUpdates = updates;
            }

            @Override
            public void stop() {
                stops++;
            }
        }

        /** Test-only historical failure with no real stop/inactive transition. */
        private static final class LegacyLifecycle {
            private final LegacyListener listener;
            private boolean active;

            LegacyLifecycle(LegacyListener listener) {
                this.listener = listener;
            }

            void enable() {
                start();
            }

            void enterWorld() {
                start();
            }

            void disable() {
                // Historical bug: active remains true.
            }

            int update() {
                if (!active) {
                    return 0;
                }
                listener.updates++;
                listener.update(listener.updates);
                return listener.updates;
            }

            private void start() {
                active = true;
                listener.starts++;
                listener.start();
            }
        }

        private static final class LegacyListener {
            int starts;
            int stops;
            int updates;

            void start() {
            }

            void update(int count) {
            }
        }
    }
}
