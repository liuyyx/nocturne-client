package nocturne;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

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
                "killAuraVillagers", "killAuraEsp", "scaffold", "stealer",
                "stealerEnderChest", "invManager",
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

    private static final String[] RUNTIME_IDS = {
            "names", "worldEsp", "worldTraj", "worldOre",
            "killAura", "scaffold", "stealer", "invManager",
            "hudTarget", "hudArrayList", "hudKeybinds", "hudKeystrokes",
            "hudPotions", "hudNotifications", "hudInventory"
    };

    private static final Map<String, Integer> RUNTIME_INDEX = new HashMap<String, Integer>();
    private static final Map<String, String> MODULE_OWNER = new HashMap<String, String>();

    static {
        for (int i = 0; i < RUNTIME_IDS.length; i++) {
            RUNTIME_INDEX.put(RUNTIME_IDS[i], i);
            MODULE_OWNER.put(RUNTIME_IDS[i], RUNTIME_IDS[i]);
        }
        for (String id : new String[] {
                "killAuraPlayers", "killAuraMobs", "killAuraAnimals",
                "killAuraVillagers", "killAuraEsp", "killAuraRange", "killAuraCps"}) {
            MODULE_OWNER.put(id, "killAura");
        }
        MODULE_OWNER.put("stealerEnderChest", "stealer");
        MODULE_OWNER.put("nameScale", "names");
        MODULE_OWNER.put("scaffoldDelay", "scaffold");
        MODULE_OWNER.put("invManagerDelay", "invManager");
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

    // 一次 GUI 发布对应的设置意图与文件 mtime；仅接受新 raw 时创建。
    // One accepted GUI intent plus request file mtime; allocated only for a new raw.
    private static final class PendingLatency {
        final String id;
        final long revision;
        final long publishMs;

        PendingLatency(String id, long revision, long publishMs) {
            this.id = id;
            this.revision = revision;
            this.publishMs = publishMs;
        }
    }

    private final Path directory;
    private final Thread owner = Thread.currentThread();
    private Thread worker;
    private final ConcurrentLinkedQueue<PendingLatency> pendingLatency =
            new ConcurrentLinkedQueue<PendingLatency>();
    private final Object latencyLock = new Object();
    private volatile boolean inWorld;
    private volatile boolean latencyFailed;
    private final ConcurrentMap<String, Intent> desired = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Intent> applied = new ConcurrentHashMap<>();
    private final Set<String> unsupportedIds = ConcurrentHashMap.newKeySet();
    private volatile Intent request;
    private volatile boolean labelFailed;
    private volatile WorldState worldState = WorldState.NOT_READY;
    private volatile String hold;
    private volatile String overlayKey = "RSHIFT";
    private final AtomicReferenceArray<String> runtimeStates =
            new AtomicReferenceArray<String>(RUNTIME_IDS.length);

    Settings(Path directory) {
        this.directory = directory;
    }

    static Settings fromEnvironment() {
        String directory = System.getenv("NOCTURNE_STATE");
        return directory == null ? null : new Settings(Paths.get(directory));
    }

    // 客户端线程归属校验；worker 直接读字段/走私有路径，不受此限。
    // Client-thread ownership check; the worker reads fields and private paths directly.
    private void checkOwner() {
        if (Thread.currentThread() != owner) {
            throw new IllegalStateException("Settings must be used on its owner thread");
        }
    }

    void overlay(boolean open) {
        checkOwner();
        hold = (open ? "open " : "closed ") + System.nanoTime();
    }

    String overlayKey() {
        checkOwner();
        return overlayKey;
    }

    void start() {
        checkOwner();
        if (worker != null) {
            if (worker.isAlive()) {
                return;
            }
            worker = null;
        }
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
        Thread created = new Thread(this::synchronize, "Nocturne settings");
        created.setDaemon(true);
        worker = created;
        created.start();
    }

    void stop() {
        checkOwner();
        Thread current = worker;
        if (current == null) {
            return;
        }
        current.interrupt();
        boolean interrupted = false;
        try {
            current.join(1000);
        } catch (InterruptedException ignored) {
            interrupted = true;
        }
        if (!current.isAlive()) {
            worker = null;
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    // 仅宿主客户端线程更新 applied/runtime,不访问文件系统。
    // Only the host client thread updates applied/runtime, without filesystem work.
    void leaveWorld(WorldState state) {
        checkOwner();
        synchronized (latencyLock) {
            inWorld = false;
            pendingLatency.clear();
        }
        applied.clear();
        for (int i = 0; i < RUNTIME_IDS.length; i++) {
            if (runtimeStates.get(i) != null) {
                runtimeStates.set(i, null);
            }
        }
        worldState = state;
    }

    // 仅客户端线程上报运行状态；token 用常量，变化时才写入。
    // Client thread reports runtime state; tokens are constants and writes only happen on change.
    void runtime(String id, String token) {
        checkOwner();
        Integer index = RUNTIME_INDEX.get(id);
        if (index == null) {
            return;
        }
        String current = runtimeStates.get(index);
        if (token == null ? current != null : !token.equals(current)) {
            runtimeStates.set(index, token);
        }
    }

    // 宿主声明当前版本未实现某模块；能力声明不随世界切换清除。
    // Host declares a module missing on this version; capability survives world changes.
    void declareUnsupported(String id) {
        checkOwner();
        if (id != null) {
            unsupportedIds.add(id);
        }
    }

    boolean unsupported(String id) {
        return id != null && unsupportedIds.contains(id);
    }

    private String runtimeFor(String id) {
        Integer index = RUNTIME_INDEX.get(id);
        return index == null ? null : runtimeStates.get(index);
    }

    void labelFailed(boolean failed) {
        checkOwner();
        labelFailed = failed;
    }

    // 每帧把当前意图标记为已消费，返回名字开关的当前值。
    // Mark current intents consumed once per frame; return the names toggle.
    boolean apply(boolean current) {
        checkOwner();
        apply();
        return flag("names", current);
    }

    void apply() {
        checkOwner();
        inWorld = true;
        applied.putAll(desired);
    }

    boolean flag(String id, boolean fallback) {
        checkOwner();
        Intent next = applied.get(id);
        return next == null ? fallback : next.flag;
    }

    int number(String id, int fallback) {
        checkOwner();
        Intent next = applied.get(id);
        return next == null ? fallback : next.number;
    }

    // 字号百分比由已消费的意图提供，未应用时为默认 100。
    // Font scale comes from the applied intent; 100 until one is applied.
    int nameScale() {
        checkOwner();
        return number("nameScale", 100);
    }

    void receive(String raw) {
        checkOwner();
        receive(new Intent(raw));
    }

    private boolean receive(Intent next) {
        Intent prior = desired.get(next.id);
        if (prior == null || !next.session.equals(prior.session)
                || next.revision > prior.revision) {
            desired.put(next.id, next);
            request = next;
            return true;
        }
        return false;
    }

    // 非世界/菜单期间丢弃待记录延迟，不把回放请求带到首个世界帧。
    // Drop pending latency outside a world so menu/replay requests never leak into the first world frame.
    void discardLatency() {
        checkOwner();
        synchronized (latencyLock) {
            pendingLatency.clear();
        }
    }

    // GUI 设置发布到首个呈现帧的延迟；同帧多条请求按队列全部写出，无 pending 时零 I/O。
    // GUI publish to first presented frame latency; all queued requests from the same frame
    // are written, zero I/O without pending records, and a write failure logs once and disables.
    void logLatency(long frameMs) {
        checkOwner();
        logLatency(frameMs, directory);
    }

    void logLatency(long frameMs, Path directory) {
        checkOwner();
        if (latencyFailed || pendingLatency.isEmpty()) {
            return;
        }
        PendingLatency pending;
        while ((pending = pendingLatency.poll()) != null) {
            if (latencyFailed) {
                pendingLatency.clear();
                return;
            }
            long ms = frameMs - pending.publishMs;
            String line = "{\"id\":\"" + pending.id + "\",\"revision\":" + pending.revision
                    + ",\"publishMs\":" + pending.publishMs + ",\"frameMs\":" + frameMs
                    + ",\"ms\":" + ms + "}\n";
            try {
                Files.write(directory.resolve("latency.jsonl"),
                        line.getBytes(StandardCharsets.US_ASCII),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException error) {
                latencyFailed = true;
                pendingLatency.clear();
                System.err.println("Nocturne: cannot write latency: " + error);
                return;
            }
        }
    }

    private void synchronize() {
        byte[] buffer = new byte[257];
        String failure = null;
        Path path = directory.resolve("request");
        Path marker = directory.resolve("runtime");
        Path temp = directory.resolve("ack.new");
        String sent = null;
        String lastRaw = null;
        String lastAckStatus = null;
        long nextAck = 0;
        while (!Thread.currentThread().isInterrupted()) {
            try {
                // request/overlay-key 5ms 轮询；ack 心跳仍为 200ms，新 raw/状态变化立即写。
                // Poll request/overlay-key at 5ms; keep ack heartbeat at 200ms and write
                // immediately on a new raw or status change.
                Thread.sleep(5);
                String event = hold;
                if (event != null && !event.equals(sent)) {
                    Path pending = directory.resolve("hold.new");
                    Files.write(pending, event.getBytes(StandardCharsets.US_ASCII));
                    Files.move(pending, directory.resolve("hold"), StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                    sent = event;
                }
                Path keyFile = directory.resolve("overlay-key");
                if (Files.exists(keyFile) && Files.size(keyFile) <= 64) {
                    String key = new String(Files.readAllBytes(keyFile), StandardCharsets.US_ASCII).trim();
                    if (key.matches("(?:(?:Ctrl|Alt|Shift)\\+)*[A-Za-z0-9]{1,24}")) {
                        overlayKey = key;
                    }
                }
                boolean rawChanged = false;
                if (Files.exists(path)) {
                    String raw;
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
                        raw = new String(buffer, 0, count, StandardCharsets.US_ASCII);
                    }
                    if (!raw.equals(lastRaw)) {
                        rawChanged = true;
                        lastRaw = raw;
                        long publishMs = Files.getLastModifiedTime(path).toMillis();
                        Intent next = new Intent(raw);
                        if (receive(next)) {
                            synchronized (latencyLock) {
                                if (inWorld) {
                                    pendingLatency.add(new PendingLatency(next.id, next.revision, publishMs));
                                }
                            }
                        }
                    }
                }
                long now = System.nanoTime();
                Intent requestIntent = request;
                if (requestIntent != null) {
                    Intent actual = applied.get(requestIntent.id);
                    String runtimeSession = readMarker(marker);
                    String status;
                    if (actual == null) {
                        status = worldState.wire;
                    } else if (!actual.raw.equals(requestIntent.raw)) {
                        status = "not-ready ";
                    } else if (requestIntent.id.equals("names") && actual.flag && labelFailed) {
                        status = "failed ";
                    } else {
                        status = runtimeStatus(requestIntent, actual, runtimeSession);
                    }
                    boolean statusChanged = lastAckStatus == null || !status.equals(lastAckStatus);
                    if (rawChanged || statusChanged || now - nextAck >= 0) {
                        String response = requestIntent.raw + "\n" + status + now;
                        Files.write(temp, response.getBytes(StandardCharsets.US_ASCII));
                        Files.move(temp, directory.resolve("ack"), StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING);
                        nextAck = now + 200_000_000L;
                        lastAckStatus = status;
                    }
                } else {
                    lastAckStatus = null;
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

    private String runtimeStatus(Intent requestIntent, Intent actual, String runtimeSession) {
        if (runtimeSession == null || runtimeSession.isEmpty()
                || !runtimeSession.equals(requestIntent.session)) {
            return "";
        }
        String owner = MODULE_OWNER.get(requestIntent.id);
        if (owner == null) {
            return "";
        }
        boolean mainModule = owner.equals(requestIntent.id);
        if (!mainModule && unsupported(owner)) {
            return "unsupported-module ";
        }
        if (mainModule) {
            if (!actual.flag) {
                return "";
            }
            if (unsupported(owner)) {
                return "unsupported-module ";
            }
        } else {
            Intent ownerIntent = applied.get(owner);
            if (ownerIntent == null || !ownerIntent.flag) {
                return "";
            }
        }
        if ("names".equals(owner) && labelFailed) {
            return "failed ";
        }
        String token = runtimeFor(owner);
        if (token != null) {
            if ("fault".equals(token) || "module-failed".equals(token)) {
                return "module-failed ";
            }
            return token + " ";
        }
        if ("worldTraj".equals(owner) || "killAura".equals(owner)
                || "scaffold".equals(owner) || "stealer".equals(owner)
                || "invManager".equals(owner)) {
            return "idle ";
        }
        return "";
    }

    private static String readMarker(Path marker) {
        try {
            if (!Files.exists(marker) || Files.size(marker) > 64) {
                return null;
            }
            return new String(Files.readAllBytes(marker), StandardCharsets.US_ASCII).trim();
        } catch (IOException error) {
            return null;
        }
    }
}
