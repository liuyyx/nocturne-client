package nocturne;

public class OverlayKeyTest {
    private static int checks;

    public static void main(String[] args) {
        OverlayKey fallback = OverlayKey.parse(null);
        check("RSHIFT".equals(fallback.name()), "null fallback name");
        check("RSHIFT".equals(fallback.key()), "null fallback key");
        check(!fallback.ctrl() && !fallback.shift() && !fallback.alt(), "fallback modifiers");
        check(fallback.matches(true, false, false, false), "default matches key");
        check(!fallback.matches(false, false, false, false), "default rejects key up");
        check(fallback.matches(true, false, true, false), "default ignores extra shift");

        check("RSHIFT".equals(OverlayKey.parse("").name()), "empty fallback");
        check("RSHIFT".equals(OverlayKey.parse("   ").name()), "blank fallback");
        check("RSHIFT".equals(OverlayKey.parse("none").name()), "none fallback");
        check("RSHIFT".equals(OverlayKey.parse("Hyper+Q").name()), "invalid modifier fallback");
        check("RSHIFT".equals(OverlayKey.parse("Ctrl").name()), "missing key fallback");
        check("RSHIFT".equals(OverlayKey.parse("Ctrl+").name()), "trailing plus fallback");
        check("RSHIFT".equals(OverlayKey.parse("Q+W").name()), "multiple keys fallback");

        OverlayKey ctrlQ = OverlayKey.parse("Ctrl+Q");
        check("Ctrl+Q".equals(ctrlQ.name()), "ctrl name");
        check("Q".equals(ctrlQ.key()) && ctrlQ.ctrl() && !ctrlQ.shift() && !ctrlQ.alt(),
                "ctrl fields");
        check(ctrlQ.matches(true, true, false, false), "ctrl match");
        check(!ctrlQ.matches(true, false, false, false), "ctrl requires ctrl");
        check(!ctrlQ.matches(false, true, false, false), "ctrl requires key");

        OverlayKey shiftF8 = OverlayKey.parse("Shift+F8");
        check("Shift+F8".equals(shiftF8.name()), "shift name");
        check(shiftF8.matches(true, false, true, false), "shift match");
        check(!shiftF8.matches(true, false, false, false), "shift requires shift");

        OverlayKey all = OverlayKey.parse("Ctrl+Alt+Shift+X");
        check("Ctrl+Alt+Shift+X".equals(all.name()), "all name");
        check(all.matches(true, true, true, true), "all match");
        check(!all.matches(true, true, false, true), "all requires shift");
        check(!all.matches(true, true, true, false), "all requires alt");
        check("Ctrl+Alt+Shift+Q".equals(OverlayKey.parse("Shift+Ctrl+Alt+Q").name()),
                "canonical order");

        System.out.println("OverlayKeyTest passed: " + checks + " checks");
    }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            throw new AssertionError(label);
        }
    }
}
