package probe.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 小型单所有者配置存储。公共方法同步执行，不使用回调或工作线程。
 * 宿主文件系统必须支持原子移动；此类绝不退化为非原子替换。
 * A small, single-owner config store. Public methods are synchronized; callbacks
 * and worker threads are not used. Atomic moves must be supported by the host
 * filesystem: this class never falls back to a non-atomic replacement.
 */
public final class FutureConfigGuard implements AutoCloseable {
    public static final int SUPPORTED_VERSION = 1;

    public enum Status {
        READY,
        READ_ONLY_FUTURE_VERSION
    }

    public enum Result {
        SAVED,
        READ_ONLY_FUTURE_VERSION
    }

    private static final String VERSION = "version";
    private static final String ENABLED = "enabled";

    private final Path main;
    private final Path backup;
    private final Map<String, String> fields = new LinkedHashMap<String, String>();
    private byte[] futureBytes;
    private Status status;
    private int sourceVersion;
    private boolean closed;

    public FutureConfigGuard(Path file) throws IOException {
        main = file.toAbsolutePath().normalize();
        backup = main.resolveSibling(main.getFileName().toString() + ".bak");
        if (Files.exists(main)) {
            load(Files.readAllBytes(main));
        } else {
            sourceVersion = SUPPORTED_VERSION;
            status = Status.READY;
            fields.put(VERSION, Integer.toString(SUPPORTED_VERSION));
            fields.put(ENABLED, "false");
        }
    }

    public synchronized Status status() {
        return status;
    }

    public synchronized int sourceVersion() {
        return sourceVersion;
    }

    /** The only mutable P02.1 field is {@code enabled}; writes are immediate. */
    public synchronized Result set(String key, String value) throws IOException {
        ensureOpen();
        if (status == Status.READ_ONLY_FUTURE_VERSION) {
            return Result.READ_ONLY_FUTURE_VERSION;
        }
        if (!ENABLED.equals(key)) {
            throw new IllegalArgumentException("Unknown config field: " + key);
        }
        if (!"true".equals(value) && !"false".equals(value)) {
            throw new IllegalArgumentException("enabled must be true or false");
        }
        if (value.equals(fields.get(ENABLED))) {
            return Result.SAVED;
        }

        Map<String, String> next = new LinkedHashMap<String, String>(fields);
        next.put(ENABLED, value);
        // 先原子落盘，再发布内存状态；写入失败时当前状态保持不变。
        // Persist atomically before publishing in memory; a failed write leaves current state intact.
        saveCurrent(serialize(next));
        fields.clear();
        fields.putAll(next);
        return Result.SAVED;
    }

    /**
     * Writes the loaded/specified state to a different, previously absent path.
     * The active main and backup files are never changed by this operation.
     */
    public synchronized void saveAs(Path destination) throws IOException {
        ensureOpen();
        Path target = destination.toAbsolutePath().normalize();
        if (target.equals(main) || target.equals(backup)) {
            throw new IllegalArgumentException("saveAs requires a new path");
        }
        if (Files.exists(target)) {
            throw new FileAlreadyExistsException(target.toString());
        }
        byte[] bytes = status == Status.READ_ONLY_FUTURE_VERSION
                ? futureBytes : serialize(fields);
        writeNewAtomically(target, bytes);
    }

    /** Deliberately has no persistence side effects and is idempotent. */
    @Override
    public synchronized void close() {
        closed = true;
    }

    private void load(byte[] bytes) throws IOException {
        String text = new String(bytes, StandardCharsets.UTF_8);
        sourceVersion = parseVersion(text);
        if (sourceVersion > SUPPORTED_VERSION) {
            // 未来版本无需理解其结构，原始字节必须原样保留。
            // Future versions need no structural interpretation; preserve their original bytes verbatim.
            status = Status.READ_ONLY_FUTURE_VERSION;
            futureBytes = bytes;
            return;
        }
        if (sourceVersion < 1) {
            throw new IllegalArgumentException("Unsupported config version: " + sourceVersion);
        }

        Map<String, String> parsed = parseCurrent(text);
        fields.clear();
        fields.putAll(parsed);
        status = Status.READY;
    }

    private static int parseVersion(String text) {
        String version = null;
        String[] lines = text.split("\\n", -1);
        for (String raw : lines) {
            String line = withoutCarriageReturn(raw);
            if (line.startsWith(VERSION + "=")) {
                if (version != null) {
                    throw new IllegalArgumentException("Duplicate config field: version");
                }
                version = line.substring(VERSION.length() + 1);
            }
        }
        if (version == null) {
            throw new IllegalArgumentException("Missing required config field: version");
        }
        try {
            return Integer.parseInt(version);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Invalid config version: " + version, error);
        }
    }

    private static Map<String, String> parseCurrent(String text) {
        Map<String, String> parsed = new LinkedHashMap<String, String>();
        String[] lines = text.split("\\n", -1);
        for (int index = 0; index < lines.length; index++) {
            String line = withoutCarriageReturn(lines[index]);
            if (line.isEmpty() && index == lines.length - 1) {
                continue;
            }
            int separator = line.indexOf('=');
            if (separator <= 0) {
                throw new IllegalArgumentException("Malformed config line " + (index + 1));
            }
            String key = line.substring(0, separator);
            String value = line.substring(separator + 1);
            if (!VERSION.equals(key) && !ENABLED.equals(key)) {
                throw new IllegalArgumentException("Unknown config field: " + key);
            }
            if (parsed.put(key, value) != null) {
                throw new IllegalArgumentException("Duplicate config field: " + key);
            }
        }
        if (!parsed.containsKey(VERSION)) {
            throw new IllegalArgumentException("Missing required config field: version");
        }
        if (!parsed.containsKey(ENABLED)) {
            throw new IllegalArgumentException("Missing required config field: enabled");
        }
        String enabled = parsed.get(ENABLED);
        if (!"true".equals(enabled) && !"false".equals(enabled)) {
            throw new IllegalArgumentException("enabled must be true or false");
        }
        return parsed;
    }

    private static String withoutCarriageReturn(String line) {
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }

    private static byte[] serialize(Map<String, String> values) {
        String text = VERSION + "=" + values.get(VERSION) + "\n"
                + ENABLED + "=" + values.get(ENABLED) + "\n";
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private void saveCurrent(byte[] bytes) throws IOException {
        Path parent = main.getParent();
        Path mainTemp = Files.createTempFile(parent, ".config-", ".tmp");
        Path backupTemp = null;
        try {
            Files.write(mainTemp, bytes);
            // 先把旧主文件原子轮换为备份，再原子替换主文件。
            // Atomically rotate the old main file to backup before atomically replacing main.
            if (Files.exists(main)) {
                backupTemp = Files.createTempFile(parent, ".config-backup-", ".tmp");
                Files.write(backupTemp, Files.readAllBytes(main));
                Files.move(backupTemp, backup, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
                backupTemp = null;
            }
            Files.move(mainTemp, main, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            mainTemp = null;
        } finally {
            deleteTemp(mainTemp);
            deleteTemp(backupTemp);
        }
    }

    private static void writeNewAtomically(Path target, byte[] bytes) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), ".config-save-as-", ".tmp");
        try {
            Files.write(temp, bytes);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            temp = null;
        } finally {
            deleteTemp(temp);
        }
    }

    private static void deleteTemp(Path temp) throws IOException {
        if (temp != null) {
            Files.deleteIfExists(temp);
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Config store is closed");
        }
    }
}
