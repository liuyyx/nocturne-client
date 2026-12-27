package nocturne;

public class OverlayControllerTest {
    private static int checks;

    public static void main(String[] args) {
        defaultKeyHoldsAndWritesOnlyTransitions();
        rebindAndChord();
        focusTransferKeepsOpenUntilReturn();
        focusLossReleaseThenReturnCloses();
        ineligibleClosesAndRequiresRelease();
        jitterScenarioNoOpenClosedOscillation();
        focusGuardCallbacksAndRestore();
        focusGuardRepeatedTicksAndNoGrab();
        invalidKeyFallsBackToRightShift();
        nullSettingsDoNotWrite();
        keyCodeMapping();
        System.out.println("OverlayControllerTest passed: " + checks + " checks");
    }

    private static void defaultKeyHoldsAndWritesOnlyTransitions() {
        FakeLink link = new FakeLink("RSHIFT");
        OverlayController controller = new OverlayController(link);
        check("RSHIFT".equals(controller.key()), "default key");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "default opens on press");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 1, "held key does not rewrite");
        controller.tick(true, false, true, false, false, false, false);
        check(link.writes == 2 && !link.lastOpen, "release closes");
        controller.tick(true, false, true, false, false, false, false);
        check(link.writes == 2, "released key does not rewrite");
    }

    private static void rebindAndChord() {
        FakeLink link = new FakeLink("Q");
        OverlayController controller = new OverlayController(link);
        check("Q".equals(controller.key()), "rebind key");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "rebound key opens");

        FakeLink chordLink = new FakeLink("Ctrl+Shift+Q");
        OverlayController chord = new OverlayController(chordLink);
        check("Q".equals(chord.key()), "chord base key");
        chord.tick(true, false, true, true, false, true, false);
        check(chordLink.writes == 0, "chord requires ctrl");
        chord.tick(true, false, true, true, true, true, false);
        check(chordLink.writes == 1 && chordLink.lastOpen, "chord opens with modifiers");
        chord.tick(true, false, true, true, true, false, false);
        check(chordLink.writes == 2 && !chordLink.lastOpen, "chord closes on missing modifier");
    }

    private static void focusTransferKeepsOpenUntilReturn() {
        FakeLink link = new FakeLink("RSHIFT");
        OverlayController controller = new OverlayController(link);
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "opened before focus transfer");
        controller.tick(true, false, false, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "focus loss keeps overlay open");
        controller.tick(true, false, false, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "continued focus loss does not rewrite");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 2 && !link.lastOpen, "focus return closes transferred overlay");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 2 && !link.lastOpen, "held key does not reopen after transfer close");
        controller.tick(true, false, true, false, false, false, false);
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 3 && link.lastOpen, "release then press reopens after transfer");
    }

    private static void focusLossReleaseThenReturnCloses() {
        FakeLink link = new FakeLink("RSHIFT");
        OverlayController controller = new OverlayController(link);
        controller.tick(true, false, true, true, false, false, false);
        controller.tick(true, false, false, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "focus loss keeps open while held");
        controller.tick(true, false, false, false, false, false, false);
        check(link.writes == 1 && link.lastOpen, "release while unfocused keeps open");
        controller.tick(true, false, true, false, false, false, false);
        check(link.writes == 2 && !link.lastOpen, "focus return closes after release");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 3 && link.lastOpen, "press after focus return opens");
    }

    private static void ineligibleClosesAndRequiresRelease() {
        FakeLink link = new FakeLink("RSHIFT");
        OverlayController controller = new OverlayController(link);
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "opened before screen open");
        controller.tick(true, true, true, true, false, false, false);
        check(link.writes == 2 && !link.lastOpen, "screen open closes");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 2 && !link.lastOpen, "screen close does not reopen while held");
        controller.tick(true, false, true, false, false, false, false);
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 3 && link.lastOpen, "release then press reopens after screen");
        controller.tick(false, false, true, true, false, false, false);
        check(link.writes == 4 && !link.lastOpen, "leave world closes");
        controller.tick(true, false, true, false, false, false, false);
        controller.tick(false, false, false, true, false, false, false);
        check(link.writes == 4 && !link.lastOpen, "unfocused press while outside world does not open");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 4 && !link.lastOpen, "held key does not open on focus return");
        controller.tick(true, false, true, false, false, false, false);
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 5 && link.lastOpen, "release then press opens after leave");
        controller.tick(true, false, false, true, false, false, false);
        check(link.writes == 5 && link.lastOpen, "focus loss keeps open before screen");
        controller.tick(true, true, false, true, false, false, false);
        check(link.writes == 6 && !link.lastOpen, "screen open while unfocused closes");
        controller.tick(true, false, true, false, false, false, false);
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 7 && link.lastOpen, "transferred reset allows later reopen");
    }

    private static void jitterScenarioNoOpenClosedOscillation() {
        FakeLink link = new FakeLink("RSHIFT");
        OverlayController controller = new OverlayController(link);
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "jitter starts open");
        controller.tick(true, false, false, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "jitter focus loss keeps open");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 2 && !link.lastOpen, "jitter focus return closes once");
        for (int i = 0; i < 4; i++) {
            controller.tick(true, false, false, true, false, false, false);
            check(link.writes == 2 && !link.lastOpen, "jitter focus false stays closed while held");
            controller.tick(true, false, true, true, false, false, false);
            check(link.writes == 2 && !link.lastOpen, "jitter focus true stays closed while held");
        }
        controller.tick(true, false, true, false, false, false, false);
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 3 && link.lastOpen, "jitter reopen after release");
    }

    private static void focusGuardCallbacksAndRestore() {
        FakeLink link = new FakeLink("RSHIFT");
        OverlayController controller = new OverlayController(link);
        controller.tick(true, false, true, true, false, false, false);
        check(link.beforeOpenCalls == 1 && link.writes == 1 && link.afterCloseCalls == 0,
                "open calls guard before overlay open");
        controller.tick(true, false, true, true, false, false, false);
        check(link.beforeOpenCalls == 1 && link.writes == 1,
                "repeated open tick does not repeat guard");
        controller.tick(true, false, false, true, false, false, false);
        check(link.afterCloseCalls == 0 && link.beforeOpenCalls == 1,
                "focus loss keeps guard active");
        controller.tick(true, false, true, true, false, false, false);
        check(link.afterCloseCalls == 1 && link.lastGrab && link.writes == 2,
                "focus return restores and grabs");
        controller.tick(true, false, true, false, false, false, false);
        controller.tick(true, false, true, true, false, false, false);
        check(link.beforeOpenCalls == 2 && link.writes == 3, "reopen calls guard again");
        controller.tick(true, true, true, true, false, false, false);
        check(link.afterCloseCalls == 2 && !link.lastGrab && link.writes == 4,
                "screen open restores without grab");
        controller.tick(true, false, true, false, false, false, false);
        controller.tick(true, false, true, true, false, false, false);
        controller.tick(false, false, true, true, false, false, false);
        check(link.afterCloseCalls == 3 && !link.lastGrab && link.writes == 6,
                "leave world restores without grab");
    }

    private static void focusGuardRepeatedTicksAndNoGrab() {
        FakePause pause = new FakePause(true);
        int[] calls = new int[2];
        OverlayFocusGuard guard = new OverlayFocusGuard(
                () -> pause.value,
                value -> {
                    pause.sets++;
                    pause.value = value;
                },
                () -> calls[0]++,
                () -> calls[1]++);
        guard.beforeOpen();
        check(!pause.value && pause.sets == 1 && calls[0] == 1 && calls[1] == 0,
                "guard saves pause and releases mouse");
        guard.beforeOpen();
        check(pause.sets == 1 && calls[0] == 1, "duplicate beforeOpen ignored");
        guard.afterClose(true);
        check(pause.value && pause.sets == 2 && calls[1] == 1,
                "guard restores pause and grabs");
        guard.afterClose(true);
        check(pause.sets == 2 && calls[1] == 1, "duplicate afterClose ignored");
        guard.beforeOpen();
        guard.afterClose(false);
        check(pause.value && calls[0] == 2 && calls[1] == 1,
                "close without grab skips grab");
    }

    private static void invalidKeyFallsBackToRightShift() {
        FakeLink link = new FakeLink("Hyper+Q");
        OverlayController controller = new OverlayController(link);
        check("RSHIFT".equals(controller.key()), "invalid token fallback key");
        controller.tick(true, false, true, true, false, false, false);
        check(link.writes == 1 && link.lastOpen, "invalid token uses RSHIFT");
    }

    private static void nullSettingsDoNotWrite() {
        OverlayController controller = new OverlayController((Settings) null);
        controller.tick(true, false, true, true, false, false, false);
        check("RSHIFT".equals(controller.key()), "null settings default key");
    }

    private static void keyCodeMapping() {
        check(OverlayKeyCodes.glfwKey("RSHIFT") == OverlayKeyCodes.GLFW_RIGHT_SHIFT, "glfw RSHIFT");
        check(OverlayKeyCodes.glfwKey("q") == 81, "glfw Q");
        check(OverlayKeyCodes.glfwKey("F8") == 297, "glfw F8");
        check(OverlayKeyCodes.glfwKey("Unknown") == OverlayKeyCodes.GLFW_RIGHT_SHIFT, "glfw fallback");
        check(OverlayKeyCodes.sdlScancode("RSHIFT") == OverlayKeyCodes.SDL_RIGHT_SHIFT, "sdl RSHIFT");
        check(OverlayKeyCodes.sdlScancode("q") == 20, "sdl Q");
        check(OverlayKeyCodes.sdlScancode("F8") == 65, "sdl F8");
        check(OverlayKeyCodes.sdlScancode("Unknown") == OverlayKeyCodes.SDL_RIGHT_SHIFT, "sdl fallback");
    }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            throw new AssertionError(label);
        }
    }

    private static final class FakeLink implements OverlayController.Link {
        private String key;
        private int writes;
        private boolean lastOpen;
        private int beforeOpenCalls;
        private int afterCloseCalls;
        private boolean lastGrab;

        FakeLink(String key) {
            this.key = key;
        }

        @Override
        public String overlayKey() {
            return key;
        }

        @Override
        public void overlay(boolean open) {
            writes++;
            lastOpen = open;
        }

        @Override
        public void beforeOpen() {
            beforeOpenCalls++;
        }

        @Override
        public void afterClose(boolean grabMouse) {
            afterCloseCalls++;
            lastGrab = grabMouse;
        }
    }

    private static final class FakePause {
        private boolean value;
        private int sets;

        FakePause(boolean value) {
            this.value = value;
        }
    }
}
