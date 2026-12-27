package nocturne;

/**
 * Pure overlay-key hold state machine shared by Fabric Hosts.
 * 共享 overlay 按键状态机；不依赖 Minecraft，便于离线单测。
 */
final class OverlayController {
    interface Link {
        String overlayKey();

        void overlay(boolean open);

        default void beforeOpen() {
        }

        default void afterClose(boolean grabMouse) {
        }
    }

    interface FocusGuard {
        void beforeOpen();

        void afterClose(boolean grabMouse);
    }

    private final Link link;
    private String token;
    private OverlayKey binding = OverlayKey.defaultKey();
    private boolean open;
    private boolean transferred;
    private boolean previousDown;

    OverlayController(Settings settings) {
        this(settings, null);
    }

    OverlayController(Settings settings, FocusGuard guard) {
        this(settings == null ? null : new Link() {
            @Override
            public String overlayKey() {
                return settings.overlayKey();
            }

            @Override
            public void overlay(boolean open) {
                settings.overlay(open);
            }

            @Override
            public void beforeOpen() {
                if (guard != null) {
                    guard.beforeOpen();
                }
            }

            @Override
            public void afterClose(boolean grabMouse) {
                if (guard != null) {
                    guard.afterClose(grabMouse);
                }
            }
        });
    }

    OverlayController(Link link) {
        this.link = link;
    }

    private void refresh() {
        if (link == null) {
            return;
        }
        String requested = link.overlayKey();
        if (requested == null) {
            requested = "";
        }
        if (!requested.equals(token)) {
            token = requested;
            binding = OverlayKey.parse(requested);
        }
    }

    String key() {
        refresh();
        return binding.key();
    }

    void tick(boolean singleplayer, boolean screenOpen, boolean focused,
            boolean keyDown, boolean ctrlDown, boolean shiftDown, boolean altDown) {
        refresh();
        if (link == null) {
            open = false;
            transferred = false;
            previousDown = false;
            return;
        }
        boolean eligible = singleplayer && !screenOpen;
        boolean down = binding.matches(keyDown, ctrlDown, shiftDown, altDown);
        // 与 Forge Probe 一致：覆盖界面窗口接管焦点时保持 open，焦点返回后关闭。
        // Match Forge Probe: keep open while the overlay window owns focus, close on focus return.
        if (open && !focused) {
            transferred = true;
        }
        if (open && (!eligible || (focused && (!down || transferred)))) {
            open = false;
            transferred = false;
            link.overlay(false);
            link.afterClose(eligible && focused);
        } else if (!open && eligible && focused && down && !previousDown) {
            link.beforeOpen();
            open = true;
            link.overlay(true);
        }
        previousDown = down;
    }
}
