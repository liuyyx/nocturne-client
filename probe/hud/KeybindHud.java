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
            String[] p = line.split(" ", 4);
            if (p.length != 4 || !"bind".equals(p[0])) {
                throw new IOException("Invalid keybind line: " + line);
            }
            String key = "none".equals(p[3]) ? "" : p[3];
            out.bindings.put(p[1], new Binding(p[1], p[2], key));
        }
        return out;
    }
}
