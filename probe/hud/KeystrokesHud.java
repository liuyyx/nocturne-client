package nocturne.hud;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class KeystrokesHud {
    private final LinkedHashSet<String> pressed = new LinkedHashSet<>();
    private boolean focused = true;

    public void setFocused(boolean value) {
        focused = value;
        if (!focused) {
            pressed.clear();
        }
    }

    public boolean focused() {
        return focused;
    }

    public void press(String key) {
        if (focused && key != null && !key.isEmpty()) {
            pressed.add(key);
        }
    }

    public void release(String key) {
        if (key != null) {
            pressed.remove(key);
        }
    }

    public void releaseAll() {
        pressed.clear();
    }

    public boolean isPressed(String key) {
        return pressed.contains(key);
    }

    public List<String> pressed() {
        return new ArrayList<>(pressed);
    }
}
