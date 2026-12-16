package nocturne.world;

/** Pure name tag presentation rules: prefix binding, color and font scale. */
public final class NameTagStyle {
    public static final String FIXTURE_PREFIX = "P10:";
    public static final int DEFAULT_COLOR = 0x22FFDD;

    private final int color;
    private final int scalePercent;

    public NameTagStyle(int color, int scalePercent) {
        this.color = color & 0xFFFFFF;
        this.scalePercent = Math.max(50, Math.min(200, scalePercent));
    }

    public static NameTagStyle from(String colorToken, int scalePercent) {
        return new NameTagStyle(parseColor(colorToken), scalePercent);
    }

    public static int parseColor(String token) {
        if (token == null || token.trim().isEmpty()) {
            return DEFAULT_COLOR;
        }
        String value = token.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.startsWith("0x") || value.startsWith("0X")) {
            value = value.substring(2);
        }
        if (!value.matches("[0-9a-fA-F]{6}")) {
            return DEFAULT_COLOR;
        }
        return Integer.parseInt(value, 16);
    }

    public static boolean isFixture(String name) {
        return name != null && name.startsWith(FIXTURE_PREFIX);
    }

    public static String display(String name) {
        if (name == null) {
            return "";
        }
        return isFixture(name) ? name.substring(FIXTURE_PREFIX.length()) : name;
    }

    public int color() {
        return color;
    }

    public int scalePercent() {
        return scalePercent;
    }

    public float factor() {
        return scalePercent / 100f;
    }

    public int fontHeight() {
        return Math.max(1, Math.round(16 * factor()));
    }

    public int labelTop(int baselineY) {
        return baselineY - 12 - fontHeight();
    }
}
