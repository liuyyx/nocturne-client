package nocturne;

/** Pure overlay-key token parser/matcher shared by Probe and tests. */
final class OverlayKey {
    static final String DEFAULT_KEY = "RSHIFT";

    private final String key;
    private final boolean ctrl;
    private final boolean shift;
    private final boolean alt;

    private OverlayKey(String key, boolean ctrl, boolean shift, boolean alt) {
        this.key = key;
        this.ctrl = ctrl;
        this.shift = shift;
        this.alt = alt;
    }

    static OverlayKey defaultKey() {
        return new OverlayKey(DEFAULT_KEY, false, false, false);
    }

    static OverlayKey parse(String token) {
        if (token == null) {
            return defaultKey();
        }
        String text = token.trim();
        if (text.isEmpty() || "none".equals(text)) {
            return defaultKey();
        }
        String[] parts = text.split("\\+", -1);
        boolean ctrl = false;
        boolean shift = false;
        boolean alt = false;
        String key = null;
        for (String part : parts) {
            if (part.isEmpty()) {
                return defaultKey();
            }
            if ("Ctrl".equals(part)) {
                ctrl = true;
            } else if ("Shift".equals(part)) {
                shift = true;
            } else if ("Alt".equals(part)) {
                alt = true;
            } else {
                if (key != null || part.length() > 24) {
                    return defaultKey();
                }
                for (int i = 0; i < part.length(); i++) {
                    char ch = part.charAt(i);
                    if (ch < 0x21 || ch > 0x7e) {
                        return defaultKey();
                    }
                }
                key = part;
            }
        }
        if (key == null) {
            return defaultKey();
        }
        return new OverlayKey(key, ctrl, shift, alt);
    }

    String key() {
        return key;
    }

    boolean ctrl() {
        return ctrl;
    }

    boolean shift() {
        return shift;
    }

    boolean alt() {
        return alt;
    }

    String name() {
        StringBuilder out = new StringBuilder();
        if (ctrl) {
            out.append("Ctrl+");
        }
        if (alt) {
            out.append("Alt+");
        }
        if (shift) {
            out.append("Shift+");
        }
        out.append(key);
        return out.toString();
    }

    boolean matches(boolean keyDown, boolean ctrlDown, boolean shiftDown, boolean altDown) {
        return keyDown
                && (!ctrl || ctrlDown)
                && (!shift || shiftDown)
                && (!alt || altDown);
    }
}
