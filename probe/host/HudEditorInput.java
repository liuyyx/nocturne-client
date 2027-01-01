package nocturne;

import java.util.HashMap;
import java.util.Map;
import nocturne.hud.HudLayout;
import nocturne.hud.KeybindHud;

/**
 * Shared pure-Java HUD editor input state machine (GLFW key codes, no Minecraft deps).
 * Hosts only adapt native key/mouse/focus state, cursor conversion inputs and persistence.
 * 共享纯 Java HUD 编辑器输入状态机；版本宿主只适配原生键鼠、焦点与坐标输入。
 */
final class HudEditorInput {
    static final int KEY_ESCAPE = 256;
    static final int KEY_G = 71;
    static final int KEY_R = 82;
    static final int KEY_S = 83;
    static final int KEY_LEFT_BRACKET = 91;
    static final int KEY_RIGHT_BRACKET = 93;
    static final int KEY_RIGHT = 262;
    static final int KEY_LEFT = 263;
    static final int KEY_DOWN = 264;
    static final int KEY_UP = 265;
    static final int KEY_F7 = 296;
    static final int KEY_F8 = 297;
    static final int KEY_F9 = 298;
    static final int KEY_LEFT_CONTROL = 341;
    static final int KEY_RIGHT_CONTROL = 345;
    static final int DEFAULT_EDITOR_KEY = KEY_F7;
    static final int NUDGE = 4;
    static final int RESIZE_HANDLE = 8;

    private static final int DRAG_NONE = 0;
    private static final int DRAG_MOVE = 1;
    private static final int DRAG_RESIZE = 2;

    private final HudPresenter presenter;
    private final HudCapabilities.KeyState keys;
    private final Runnable toggleLanguage;
    private final Map<Integer, Boolean> keyPrev = new HashMap<Integer, Boolean>();
    private boolean mouseWasDown;
    private int dragMode;
    private int dragStartMx;
    private int dragStartMy;
    private int dragStartX;
    private int dragStartY;
    private int dragStartW;
    private int dragStartH;
    private String editorKeyToken;
    private int editorKeyCode = DEFAULT_EDITOR_KEY;
    private String editorKeyLabel = "F7";

    HudEditorInput(HudPresenter presenter, HudCapabilities.KeyState keys) {
        this(presenter, keys, null);
    }

    HudEditorInput(HudPresenter presenter, HudCapabilities.KeyState keys,
            Runnable toggleLanguage) {
        if (presenter == null || keys == null) {
            throw new IllegalArgumentException("presenter/keys");
        }
        this.presenter = presenter;
        this.keys = keys;
        this.toggleLanguage = toggleLanguage;
        refreshEditorKey();
    }

    int editorKeyCode() {
        return editorKeyCode;
    }

    String editorKeyLabel() {
        return editorKeyLabel;
    }

    /** Resolves a keybind token to a GLFW key code; invalid/none uses fallback. */
    static int keyCodeFor(String token, int fallback) {
        String name = KeybindHud.lwjglKeyName(token);
        if (name.isEmpty() || "NONE".equals(name)) {
            return fallback;
        }
        int code = OverlayKeyCodes.glfwKeyStrict(name);
        return code < 0 ? fallback : code;
    }

    /** Converts raw window cursor coordinates to logical HUD coordinates and clamps. */
    static int[] windowCursor(double rawX, double rawY, int windowWidth, int windowHeight,
            int scaledWidth, int scaledHeight) {
        return new int[] {
            logicalCursor(rawX, windowWidth, scaledWidth),
            logicalCursor(rawY, windowHeight, scaledHeight)
        };
    }

    /** Converts one raw window cursor axis to logical HUD coordinates and clamps. */
    static int logicalCursor(double raw, int windowSize, int logicalSize) {
        if (windowSize <= 0 || logicalSize <= 0) {
            return 0;
        }
        double scaled = raw * logicalSize / windowSize;
        if (!(scaled >= 0d)) {
            return 0;
        }
        int value = (int) Math.floor(scaled);
        return value >= logicalSize ? logicalSize - 1 : value;
    }

    void refreshEditorKey() {
        String key = presenter.keyFor("editor", "F7");
        if (key == null || key.trim().isEmpty()) {
            key = "F7";
        }
        if (key.equals(editorKeyToken)) {
            return;
        }
        editorKeyToken = key;
        int code = keyCodeFor(key, -1);
        if (code < 0) {
            editorKeyCode = DEFAULT_EDITOR_KEY;
            editorKeyLabel = "F7";
            presenter.setEditorKeyLabel(editorKeyLabel);
            System.out.println("[Nocturne] hud editor key invalid=" + key + " fallback=F7");
            return;
        }
        editorKeyCode = code;
        editorKeyLabel = key;
        presenter.setEditorKeyLabel(editorKeyLabel);
        System.out.println("[Nocturne] hud editor key=" + key + " code=" + code);
    }

    /**
     * Advances editor input; eligible means in-world, ready and no screen open.
     */
    void tick(boolean eligible, int mouseX, int mouseY) {
        refreshEditorKey();
        if (!eligible || !keys.focused()) {
            keyPrev.clear();
            dragMode = DRAG_NONE;
            mouseWasDown = keys.mouseDown(HudCapabilities.KeyState.MOUSE_LEFT);
            return;
        }
        if (pressed(editorKeyCode)) {
            if (!presenter.editing()) {
                presenter.beginEdit();
                dragMode = DRAG_NONE;
                System.out.println("[Nocturne] hud editor open");
            } else {
                presenter.saveLayout();
                presenter.commitEdit();
                dragMode = DRAG_NONE;
                System.out.println("[Nocturne] hud editor saved");
            }
        }
        if (toggleLanguage != null && pressed(KEY_F9)) {
            toggleLanguage.run();
        }
        if (!presenter.editing()) {
            dragMode = DRAG_NONE;
            mouseWasDown = keys.mouseDown(HudCapabilities.KeyState.MOUSE_LEFT);
            return;
        }
        if (pressed(KEY_ESCAPE)) {
            cancel();
            return;
        }
        if (pressed(KEY_R)) {
            presenter.resetLayout();
            System.out.println("[Nocturne] hud layout reset");
        }
        if (pressed(KEY_G)) {
            presenter.toggleSelected();
            System.out.println("[Nocturne] hud toggle " + presenter.selected()
                    + "=" + presenter.selectedEnabled());
        }
        if (pressed(KEY_LEFT_BRACKET)) {
            presenter.lowerSelected();
        }
        if (pressed(KEY_RIGHT_BRACKET)) {
            presenter.raiseSelected();
        }
        if (pressed(KEY_UP)) {
            presenter.nudgeSelected(0, -NUDGE);
        }
        if (pressed(KEY_DOWN)) {
            presenter.nudgeSelected(0, NUDGE);
        }
        if (pressed(KEY_LEFT)) {
            presenter.nudgeSelected(-NUDGE, 0);
        }
        if (pressed(KEY_RIGHT)) {
            presenter.nudgeSelected(NUDGE, 0);
        }
        boolean ctrl = keys.keyDown(KEY_LEFT_CONTROL) || keys.keyDown(KEY_RIGHT_CONTROL);
        boolean savePressed = pressed(KEY_S);
        if (ctrl && savePressed) {
            presenter.saveLayout();
        }
        handleMouse(mouseX, mouseY);
    }

    private boolean pressed(int key) {
        boolean down = keys.keyDown(key);
        Boolean was = keyPrev.put(key, down);
        return down && !Boolean.TRUE.equals(was);
    }

    /** Cancels editing once; returns true when an active edit was cancelled. */
    boolean cancel() {
        if (!presenter.editing()) {
            return false;
        }
        presenter.cancelEdit();
        dragMode = DRAG_NONE;
        mouseWasDown = keys.mouseDown(HudCapabilities.KeyState.MOUSE_LEFT);
        System.out.println("[Nocturne] hud editor cancelled");
        return true;
    }

    /** Processes one mouse sample immediately; also driven by host cursor/button events. */
    void mouse(boolean down, int mouseX, int mouseY) {
        if (down && !mouseWasDown) {
            HudLayout.Item hit = presenter.hit(mouseX, mouseY);
            if (hit != null) {
                presenter.setSelected(hit.id);
                presenter.raiseItem(hit.id);
                dragStartMx = mouseX;
                dragStartMy = mouseY;
                if (mouseX >= hit.x + hit.w - RESIZE_HANDLE
                        && mouseY >= hit.y + hit.h - RESIZE_HANDLE) {
                    dragMode = DRAG_RESIZE;
                    dragStartW = hit.w;
                    dragStartH = hit.h;
                } else {
                    dragMode = DRAG_MOVE;
                    dragStartX = hit.x;
                    dragStartY = hit.y;
                }
            } else {
                dragMode = DRAG_NONE;
            }
        } else if (down && dragMode != DRAG_NONE && presenter.selected() != null) {
            int dx = mouseX - dragStartMx;
            int dy = mouseY - dragStartMy;
            if (dragMode == DRAG_MOVE) {
                presenter.moveItem(presenter.selected(), dragStartX + dx, dragStartY + dy);
            } else {
                presenter.resizeItem(presenter.selected(), dragStartW + dx, dragStartH + dy);
            }
        } else if (!down) {
            dragMode = DRAG_NONE;
        }
        mouseWasDown = down;
    }

    private void handleMouse(int mouseX, int mouseY) {
        mouse(keys.mouseDown(HudCapabilities.KeyState.MOUSE_LEFT), mouseX, mouseY);
    }
}
