package nocturne;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Saves/restores pauseOnFocusLoss and mouse grab around overlay open/close.
 * 共享覆盖界面焦点保护逻辑；版本 Host 只提供字段/鼠标回调。
 */
final class OverlayFocusGuard implements OverlayController.FocusGuard {
    private final BooleanSupplier getPauseOnFocusLoss;
    private final Consumer<Boolean> setPauseOnFocusLoss;
    private final Runnable releaseMouse;
    private final Runnable grabMouse;
    private boolean active;
    private boolean previousPauseOnFocusLoss;

    OverlayFocusGuard(BooleanSupplier getPauseOnFocusLoss,
            Consumer<Boolean> setPauseOnFocusLoss, Runnable releaseMouse, Runnable grabMouse) {
        this.getPauseOnFocusLoss = getPauseOnFocusLoss;
        this.setPauseOnFocusLoss = setPauseOnFocusLoss;
        this.releaseMouse = releaseMouse;
        this.grabMouse = grabMouse;
    }

    @Override
    public void beforeOpen() {
        if (active) {
            return;
        }
        active = true;
        previousPauseOnFocusLoss = getPauseOnFocusLoss.getAsBoolean();
        setPauseOnFocusLoss.accept(false);
        releaseMouse.run();
    }

    @Override
    public void afterClose(boolean grabMouse) {
        if (!active) {
            return;
        }
        active = false;
        setPauseOnFocusLoss.accept(previousPauseOnFocusLoss);
        if (grabMouse) {
            this.grabMouse.run();
        }
    }
}
