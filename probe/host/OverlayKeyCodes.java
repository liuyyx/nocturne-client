package nocturne;

/** Pure key-name mapping for Fabric GLFW and SDL Hosts; no Minecraft dependencies. */
final class OverlayKeyCodes {
    static final int GLFW_LEFT_SHIFT = 340;
    static final int GLFW_LEFT_CONTROL = 341;
    static final int GLFW_LEFT_ALT = 342;
    static final int GLFW_RIGHT_SHIFT = 344;
    static final int GLFW_RIGHT_CONTROL = 345;
    static final int GLFW_RIGHT_ALT = 346;

    static final int SDL_LEFT_CTRL = 224;
    static final int SDL_LEFT_SHIFT = 225;
    static final int SDL_LEFT_ALT = 226;
    static final int SDL_RIGHT_CTRL = 228;
    static final int SDL_RIGHT_SHIFT = 229;
    static final int SDL_RIGHT_ALT = 230;

    private OverlayKeyCodes() {
    }

    static int glfwKey(String token) {
        int code = glfwKeyStrict(token);
        return code < 0 ? GLFW_RIGHT_SHIFT : code;
    }

    /** Returns -1 for unknown keys instead of the overlay fallback. */
    static int glfwKeyStrict(String token) {
        String name = token == null ? "" : token;
        if (name.length() == 1) {
            char ch = Character.toUpperCase(name.charAt(0));
            if (ch >= 'A' && ch <= 'Z') {
                return 65 + (ch - 'A');
            }
            if (ch >= '0' && ch <= '9') {
                return 48 + (ch - '0');
            }
        }
        if (name.length() == 2 && Character.toUpperCase(name.charAt(0)) == 'F') {
            char digit = name.charAt(1);
            if (digit >= '1' && digit <= '9') {
                return 290 + (digit - '1');
            }
        }
        if (name.length() == 3 && Character.toUpperCase(name.charAt(0)) == 'F') {
            int number = digits(name.charAt(1), name.charAt(2));
            if (number >= 10 && number <= 25) {
                return 290 + number - 1;
            }
        }
        if (same(name, "RSHIFT", "RIGHT_SHIFT")) {
            return GLFW_RIGHT_SHIFT;
        }
        if (same(name, "LSHIFT", "LEFT_SHIFT")) {
            return GLFW_LEFT_SHIFT;
        }
        if (same(name, "LCONTROL", "LCTRL", "LEFT_CONTROL")) {
            return GLFW_LEFT_CONTROL;
        }
        if (same(name, "RCONTROL", "RCTRL", "RIGHT_CONTROL")) {
            return GLFW_RIGHT_CONTROL;
        }
        if (same(name, "LALT", "LEFT_ALT")) {
            return GLFW_LEFT_ALT;
        }
        if (same(name, "RALT", "RIGHT_ALT")) {
            return GLFW_RIGHT_ALT;
        }
        if (same(name, "SPACE")) {
            return 32;
        }
        if (same(name, "ENTER", "RETURN")) {
            return 257;
        }
        if (same(name, "ESCAPE")) {
            return 256;
        }
        if (same(name, "TAB")) {
            return 258;
        }
        if (same(name, "BACKSPACE", "BACK")) {
            return 259;
        }
        if (same(name, "INSERT")) {
            return 260;
        }
        if (same(name, "DELETE", "DEL")) {
            return 261;
        }
        if (same(name, "RIGHT", "ARROWRIGHT")) {
            return 262;
        }
        if (same(name, "LEFT", "ARROWLEFT")) {
            return 263;
        }
        if (same(name, "DOWN", "ARROWDOWN")) {
            return 264;
        }
        if (same(name, "UP", "ARROWUP")) {
            return 265;
        }
        if (same(name, "PAGEUP", "PRIOR")) {
            return 266;
        }
        if (same(name, "PAGEDOWN", "NEXT")) {
            return 267;
        }
        if (same(name, "HOME")) {
            return 268;
        }
        if (same(name, "END")) {
            return 269;
        }
        return -1;
    }

    static int sdlScancode(String token) {
        String name = token == null ? "" : token;
        if (name.length() == 1) {
            char ch = Character.toUpperCase(name.charAt(0));
            if (ch >= 'A' && ch <= 'Z') {
                return 4 + (ch - 'A');
            }
            if (ch == '0') {
                return 39;
            }
            if (ch >= '1' && ch <= '9') {
                return 30 + (ch - '1');
            }
        }
        if (name.length() == 2 && Character.toUpperCase(name.charAt(0)) == 'F') {
            char digit = name.charAt(1);
            if (digit >= '1' && digit <= '9') {
                return 58 + (digit - '1');
            }
        }
        if (name.length() == 3 && Character.toUpperCase(name.charAt(0)) == 'F') {
            int number = digits(name.charAt(1), name.charAt(2));
            if (number >= 10 && number <= 12) {
                return 58 + number - 1;
            }
            if (number >= 13 && number <= 24) {
                return 104 + number - 13;
            }
        }
        if (same(name, "RSHIFT", "RIGHT_SHIFT")) {
            return SDL_RIGHT_SHIFT;
        }
        if (same(name, "LSHIFT", "LEFT_SHIFT")) {
            return SDL_LEFT_SHIFT;
        }
        if (same(name, "LCONTROL", "LCTRL", "LEFT_CONTROL")) {
            return SDL_LEFT_CTRL;
        }
        if (same(name, "RCONTROL", "RCTRL", "RIGHT_CONTROL")) {
            return SDL_RIGHT_CTRL;
        }
        if (same(name, "LALT", "LEFT_ALT")) {
            return SDL_LEFT_ALT;
        }
        if (same(name, "RALT", "RIGHT_ALT")) {
            return SDL_RIGHT_ALT;
        }
        if (same(name, "SPACE")) {
            return 44;
        }
        if (same(name, "ENTER", "RETURN")) {
            return 40;
        }
        if (same(name, "ESCAPE")) {
            return 41;
        }
        if (same(name, "TAB")) {
            return 43;
        }
        if (same(name, "BACKSPACE", "BACK")) {
            return 42;
        }
        if (same(name, "INSERT")) {
            return 73;
        }
        if (same(name, "DELETE", "DEL")) {
            return 76;
        }
        if (same(name, "RIGHT", "ARROWRIGHT")) {
            return 79;
        }
        if (same(name, "LEFT", "ARROWLEFT")) {
            return 80;
        }
        if (same(name, "DOWN", "ARROWDOWN")) {
            return 81;
        }
        if (same(name, "UP", "ARROWUP")) {
            return 82;
        }
        if (same(name, "PAGEUP", "PRIOR")) {
            return 75;
        }
        if (same(name, "PAGEDOWN", "NEXT")) {
            return 78;
        }
        if (same(name, "HOME")) {
            return 74;
        }
        if (same(name, "END")) {
            return 77;
        }
        return SDL_RIGHT_SHIFT;
    }

    private static int digits(char tens, char ones) {
        if (tens < '0' || tens > '9' || ones < '0' || ones > '9') {
            return -1;
        }
        return (tens - '0') * 10 + (ones - '0');
    }

    private static boolean same(String name, String... candidates) {
        for (String candidate : candidates) {
            if (name.equalsIgnoreCase(candidate)) {
                return true;
            }
        }
        return false;
    }
}
