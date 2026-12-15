package nocturne;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class Settings {
    enum WorldState {
        NOT_READY("not-ready "),
        UNSUPPORTED("unsupported ");

        final String wire;

        WorldState(String wire) {
            this.wire = wire;
        }
    }

    // 单个设置意图。协议字段不变:版本、会话、设置 ID、修订、值。
    // One setting intent. Wire fields stay: version, session, setting ID, revision, value.
    static final class Intent {
        final String raw;
        final String session;
        final String id;
        final long revision;
        final boolean flag;
        final int number;

        Intent(String raw) {
            String[] fields = raw.split(" ", -1);
            if (fields.length != 5 || !fields[0].equals("1")) {
                throw new IllegalArgumentException("Unsupported version or invalid setting");
            }
            session = UUID.fromString(fields[1]).toString();
            if (!session.equals(fields[1]) || !fields[3].matches("[1-9][0-9]*")) {
                throw new IllegalArgumentException("Invalid session or revision");
            }
            revision = Long.parseLong(fields[3]);
            id = fields[2];
            if (id.equals("names")) {
                if (!(fields[4].equals("true") || fields[4].equals("false"))) {
                    throw new IllegalArgumentException("Invalid names value");
                }
                flag = Boolean.parseBoolean(fields[4]);
                number = 0;
            } else if (id.equals("nameScale")) {
                if (!fields[4].matches("[0-9]{1,3}")) {
                    throw new IllegalArgumentException("Invalid nameScale value");
                }
                int value = Integer.parseInt(fields[4]);
                if (value < 50 || value > 200) {
                    throw new IllegalArgumentException("nameScale out of range");
                }
                flag = false;
                number = value;
            } else {
                throw new IllegalArgumentException("Unknown setting ID");
            }
            this.raw = raw;
        }
    }

    private final Path directory;
    private final ConcurrentMap<String, Intent> desired = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Intent> applied = new ConcurrentHashMap<>();
    private volatile Intent request;
    private volatile boolean labelFailed;
    private volatile WorldState worldState = WorldState.NOT_READY;
    private volatile String hold;
    private volatile String overlayKey = "RSHIFT";

    Settings(Path directory) {
        this.directory = directory;
    }

    void overlay(boolean open) {
        hold = (open ? "open " : "closed ") + System.nanoTime();
    }

    String overlayKey() {
        return overlayKey;
    }

    void start() {
        Thread worker = new Thread(this::synchronize, "Nocturne settings");
        worker.setDaemon(true);
        worker.start();
    }

    // 仅宿主客户端线程更新 applied,不访问文件系统。
    // Only the host client thread updates applied, without filesystem work.
    void leaveWorld(WorldState state) {
        applied.clear();
        worldState = state;
    }

    void labelFailed(boolean failed) {
        labelFailed = failed;
    }

    // 每帧把当前意图标记为已消费，返回名字开关的当前值。
    // Mark current intents consumed once per frame; return the names toggle.
    boolean apply(boolean current) {
        applied.putAll(desired);
        Intent next = applied.get("names");
        return next == null ? current : next.flag;
    }

    // 字号百分比由已消费的意图提供，未应用时为默认 100。
    // Font scale comes from the applied intent; 100 until one is applied.
    int nameScale() {
        Intent scale = applied.get("nameScale");
        return scale == null ? 100 : scale.number;
    }

    void receive(String raw) {
        Intent next = new Intent(raw);
        Intent prior = desired.get(next.id);
        if (prior == null || !next.session.equals(prior.session)
                || next.revision > prior.revision) {
            desired.put(next.id, next);
        }
        request = next;
    }

    private void synchronize() {
        byte[] buffer = new byte[257];
        String failure = null;
        Path path = directory.resolve("request");
        Path temp = directory.resolve("ack.new");
        String sent = null;
        long nextSync = 0;
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(20);
                String event = hold;
                if (event != null && !event.equals(sent)) {
                    Path pending = directory.resolve("hold.new");
                    Files.write(pending, event.getBytes(StandardCharsets.US_ASCII));
                    Files.move(pending, directory.resolve("hold"), StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                    sent = event;
                }
                long now = System.nanoTime();
                if (now - nextSync < 0) {
                    continue;
                }
                nextSync = now + 200_000_000L;
                Path keyFile = directory.resolve("overlay-key");
                if (Files.exists(keyFile) && Files.size(keyFile) <= 32) {
                    String key = new String(Files.readAllBytes(keyFile), StandardCharsets.US_ASCII).trim();
                    if (key.matches("[A-Za-z0-9]{1,16}")) {
                        overlayKey = key;
                    }
                }
                if (!Files.exists(path)) {
                    continue;
                }
                try (InputStream stream = Files.newInputStream(path)) {
                    int count = 0;
                    int n;
                    while (count < buffer.length
                            && (n = stream.read(buffer, count, buffer.length - count)) > 0) {
                        count += n;
                    }
                    if (count == buffer.length) {
                        throw new IOException("Request exceeds 256 bytes");
                    }
                    receive(new String(buffer, 0, count, StandardCharsets.US_ASCII));
                }
                Intent requestIntent = request;
                if (requestIntent != null) {
                    Intent actual = applied.get(requestIntent.id);
                    String status = actual == null ? worldState.wire
                            : !actual.raw.equals(requestIntent.raw) ? "not-ready "
                            : requestIntent.id.equals("names") && actual.flag && labelFailed
                                    ? "failed " : "";
                    String response = requestIntent.raw + "\n" + status + now;
                    Files.write(temp, response.getBytes(StandardCharsets.US_ASCII));
                    Files.move(temp, directory.resolve("ack"), StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                }
                failure = null;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException | IllegalArgumentException e) {
                if (!e.toString().equals(failure)) {
                    System.err.println("Nocturne: " + e);
                }
                failure = e.toString();
            }
        }
    }
}
