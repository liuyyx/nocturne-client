package nocturne;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class Settings {
    private static final class Spec {
        final boolean flag;
        final int min;
        final int max;

        Spec(boolean flag, int min, int max) {
            this.flag = flag;
            this.min = min;
            this.max = max;
        }
    }

    private static final Map<String, Spec> SPECS = new HashMap<String, Spec>();

    static {
        for (String id : new String[] {
                "names", "worldEsp", "worldTraj", "worldOre",
                "killAura", "killAuraPlayers", "killAuraMobs", "killAuraAnimals",
                "killAuraEsp", "scaffold", "stealer", "stealerEnderChest", "invManager",
                "hudTarget", "hudArrayList", "hudKeybinds", "hudKeystrokes",
                "hudPotions", "hudNotifications", "hudInventory"
        }) {
            SPECS.put(id, new Spec(true, 0, 0));
        }
        SPECS.put("nameScale", new Spec(false, 50, 200));
        SPECS.put("killAuraRange", new Spec(false, 1, 8));
        SPECS.put("killAuraCps", new Spec(false, 1, 20));
        SPECS.put("scaffoldDelay", new Spec(false, 0, 10));
        SPECS.put("invManagerDelay", new Spec(false, 20, 500));
    }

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
            Spec spec = SPECS.get(id);
            if (spec == null) {
                throw new IllegalArgumentException("Unknown setting ID");
            }
            if (spec.flag) {
                if (!(fields[4].equals("true") || fields[4].equals("false"))) {
                    throw new IllegalArgumentException("Invalid boolean value for " + id);
                }
                flag = Boolean.parseBoolean(fields[4]);
                number = 0;
            } else {
                if (!fields[4].matches("[0-9]{1,4}")) {
                    throw new IllegalArgumentException("Invalid integer value for " + id);
                }
                int value = Integer.parseInt(fields[4]);
                if (value < spec.min || value > spec.max) {
                    throw new IllegalArgumentException(id + " out of range");
                }
                flag = false;
                number = value;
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
        try {
            Files.createDirectories(directory);
            Path hello = directory.resolve("hello");
            Path temp = directory.resolve("hello.new");
            Files.write(temp, Long.toString(System.nanoTime()).getBytes(StandardCharsets.US_ASCII));
            Files.move(temp, hello, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            System.err.println("Nocturne: cannot publish hello: " + error);
        }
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
        apply();
        return flag("names", current);
    }

    void apply() {
        applied.putAll(desired);
    }

    boolean flag(String id, boolean fallback) {
        Intent next = applied.get(id);
        return next == null ? fallback : next.flag;
    }

    int number(String id, int fallback) {
        Intent next = applied.get(id);
        return next == null ? fallback : next.number;
    }

    // 字号百分比由已消费的意图提供，未应用时为默认 100。
    // Font scale comes from the applied intent; 100 until one is applied.
    int nameScale() {
        return number("nameScale", 100);
    }

    void receive(String raw) {
        Intent next = new Intent(raw);
        Intent prior = desired.get(next.id);
        if (prior == null || !next.session.equals(prior.session)
                || next.revision > prior.revision) {
            desired.put(next.id, next);
            request = next;
        }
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
