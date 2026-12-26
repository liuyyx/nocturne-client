package nocturne.hud;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class KeybindHud {
    public static final class Binding {
        public final String action;
        public final String label;
        public final String key;

        Binding(String action, String label, String key) {
            this.action = action;
            this.label = label;
            this.key = key == null ? "" : key;
        }
    }

    // 旧文件/夹具允许带空格的键名；解析时优先匹配这些后缀，其余按最后一个空格切分。
    // Legacy files/fixtures allow multi-word keys; match these suffixes before splitting at the last space.
    private static final String[] MULTI_WORD_KEYS = {
        "Right Shift", "Left Shift", "Right Control", "Left Control", "Right Alt", "Left Alt"
    };

    private final LinkedHashMap<String, Binding> bindings = new LinkedHashMap<>();

    public void add(String action, String label, String key) {
        bindings.put(action, new Binding(action, label, key));
    }

    public void rebind(String action, String key) {
        Binding old = bindings.get(action);
        if (old == null) {
            throw new IllegalArgumentException("Unknown action: " + action);
        }
        bindings.put(action, new Binding(action, old.label, key));
    }

    public void unbind(String action) {
        bindings.remove(action);
    }

    public List<Binding> bindings() {
        return new ArrayList<>(bindings.values());
    }

    public String keyFor(String action, String fallback) {
        Binding binding = bindings.get(action);
        if (binding == null) {
            return fallback;
        }
        String key = binding.key.trim();
        if (key.isEmpty() || "none".equalsIgnoreCase(key)) {
            return fallback;
        }
        return key;
    }

    // 将配置中的显示键名规范为 LWJGL Keyboard.getKeyIndex 接受的名称。
    // Normalize display key names to the names accepted by LWJGL Keyboard.getKeyIndex.
    public static String lwjglKeyName(String key) {
        String trimmed = key == null ? "" : key.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        switch (trimmed.toLowerCase(Locale.ROOT)) {
            case "right shift":
            case "rshift":
                return "RSHIFT";
            case "left shift":
            case "lshift":
                return "LSHIFT";
            case "right control":
            case "rcontrol":
            case "right ctrl":
                return "RCONTROL";
            case "left control":
            case "lcontrol":
            case "left ctrl":
                return "LCONTROL";
            case "right alt":
            case "ralt":
                return "RMENU";
            case "left alt":
            case "lalt":
                return "LMENU";
            case "space":
                return "SPACE";
            case "enter":
            case "return":
                return "RETURN";
            case "escape":
            case "esc":
                return "ESCAPE";
            case "backspace":
            case "back":
                return "BACK";
            case "tab":
                return "TAB";
            case "insert":
                return "INSERT";
            case "delete":
            case "del":
                return "DELETE";
            case "home":
                return "HOME";
            case "end":
                return "END";
            case "pageup":
            case "prior":
                return "PRIOR";
            case "pagedown":
            case "next":
                return "NEXT";
            case "arrowleft":
            case "left":
                return "LEFT";
            case "arrowright":
            case "right":
                return "RIGHT";
            case "arrowup":
            case "up":
                return "UP";
            case "arrowdown":
            case "down":
                return "DOWN";
            default:
                return trimmed.toUpperCase(Locale.ROOT);
        }
    }

    public String conflictOf(String action) {
        Binding target = bindings.get(action);
        if (target == null || target.key.isEmpty()) {
            return null;
        }
        for (Binding other : bindings.values()) {
            if (!other.action.equals(action) && other.key.equalsIgnoreCase(target.key)) {
                return other.action;
            }
        }
        return null;
    }

    public List<String> conflictLabels() {
        List<String> out = new ArrayList<>();
        for (Binding binding : bindings.values()) {
            String other = conflictOf(binding.action);
            if (other != null) {
                out.add(binding.action + " -> " + other);
            }
        }
        return out;
    }

    public void save(Path path) throws IOException {
        StringBuilder text = new StringBuilder("nocturne-keybinds 1\n");
        for (Binding b : bindings.values()) {
            text.append("bind ").append(b.action).append(' ').append(b.label).append(' ')
                .append(b.key.isEmpty() ? "none" : b.key).append('\n');
        }
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = path.resolveSibling(path.getFileName().toString() + ".new");
        Files.write(temp, text.toString().getBytes(StandardCharsets.UTF_8));
        Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    public static KeybindHud load(Path path) throws IOException {
        KeybindHud out = new KeybindHud();
        if (!Files.exists(path)) {
            return out;
        }
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !"nocturne-keybinds 1".equals(lines.get(0).trim())) {
            throw new IOException("Unsupported keybind table");
        }
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            if (!line.startsWith("bind ")) {
                throw new IOException("Invalid keybind line: " + line);
            }
            int actionEnd = line.indexOf(' ', 5);
            if (actionEnd <= 5) {
                throw new IOException("Invalid keybind line: " + line);
            }
            String action = line.substring(5, actionEnd);
            String rest = line.substring(actionEnd + 1);
            String key;
            String label;
            String multiKey = null;
            for (String candidate : MULTI_WORD_KEYS) {
                if (rest.endsWith(" " + candidate)) {
                    multiKey = candidate;
                    break;
                }
            }
            if (multiKey != null) {
                key = multiKey;
                label = rest.substring(0, rest.length() - multiKey.length() - 1);
            } else {
                int last = rest.lastIndexOf(' ');
                if (last < 0) {
                    throw new IOException("Invalid keybind line: " + line);
                }
                label = rest.substring(0, last);
                key = rest.substring(last + 1);
            }
            if (key.isEmpty()) {
                throw new IOException("Invalid keybind line: " + line);
            }
            key = "none".equals(key) ? "" : key;
            out.bindings.put(action, new Binding(action, label, key));
        }
        return out;
    }
}
