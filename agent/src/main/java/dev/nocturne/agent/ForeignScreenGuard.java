package dev.nocturne.agent;

import dev.nocturne.client.game.ForeignScreens;
import dev.nocturne.client.game.GameBridge;
import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.runtime.FrameListener;

import java.util.function.BooleanSupplier;

/**
 * 我们的界面打开时，顶掉"已知外部客户端"用 Minecraft 自己的 screen 机制弹出来的界面。
 *
 * <p>为什么需要它：我们的界面是画在帧上的叠加层，不占用 {@code Minecraft.currentScreen}；
 * 而 FPSMaster Edge 这类客户端把它的 ClickGUI 做成真正的 {@code GuiScreen}
 * （其 {@code ClientSettings.keyBind} 默认同样是右 Shift）。结果是按一次键两边都开：它的面板
 * 是真 screen，会盖在我们上面并吃掉输入，看起来就像"我们的注入没生效"。
 *
 * <p>对照实现：Vape 的界面本身就是 {@code GuiScreen}，一打开就把别人的面板顶掉了——这里用
 * 「每帧在我们界面打开期间检查 currentScreen 并关闭已知外部界面」达到同样效果，代价是要多
 * 看一眼当前 screen 的类名。
 *
 * <p>只在<b>我们界面打开期间</b>生效：玩家单独使用对方客户端时不受影响。任何异常都被吞掉——
 * 这个回调每帧都在跑，绝不能因为它影响游戏。
 */
final class ForeignScreenGuard implements FrameListener {

    /** 读游戏状态与调用 {@code displayGuiScreen} 用的桥。 */
    private final GameBridge bridge;

    /** 我们的界面是否打开（由 UI 侧提供，避免这里再引一套界面状态）。 */
    private final BooleanSupplier guiOpen;

    /** 只记一次"顶替了谁"的日志：每帧都打会把游戏日志刷爆。 */
    private boolean loggedOnce;

    /**
     * 我们改动 {@code inGameHasFocus} **之前**游戏自己的值；null = 我们没改过它。
     *
     * <p>必须是"改前的原值"而不是"我们想要的期望值"：主菜单里游戏的值本来就是 false，
     * 早先按 {@code !guiOpen} 写回 true，等于把游戏强行置成"在游戏中"——此时 {@code player}
     * 为 null，EntityRenderer 一帧后就在 {@code mc.player} 上 NPE（1.8.9/1.12.2 实测崩溃）。
     */
    private Boolean savedFocus;

    /** 是否**由我们**放开了游戏的鼠标抓取（关闭界面时要还回去）。 */
    private boolean mouseReleased;

    /** 「已关闭游戏鼠标处理」是否已提示过（只打一次）。 */
    private boolean loggedInputSuppression;

    /** 是否已由 panic 恢复过：恢复后绝不能再被同一帧的残留分发改写。 */
    private volatile boolean restored;

    /** 「鼠标抓取状态读不到」是否已提示过。 */
    private boolean warnedUnreadableGrab;

    /**
     * @param bridge  游戏桥（必须已可用；未解析时本守护什么都不做）
     * @param guiOpen 返回"我们的界面是否打开"的判定
     */
    ForeignScreenGuard(GameBridge bridge, BooleanSupplier guiOpen) {
        this.bridge = bridge;
        this.guiOpen = guiOpen;
    }

    /**
     * 判断某个界面类是否属于"已知会自己弹 screen 的外部客户端"。
     *
     * @param className 界面的类名（{@code screen.getClass().getName()}），可为 {@code null}
     * @return 命中已知前缀时返回 {@code true}
     */
    static boolean isForeignScreen(String className) {
        return ForeignScreens.isForeign(className);
    }

    @Override
    public void onFrame() {
        if (restored) {
            // panic 已还原过输入状态：清空分发器时同一帧的旧快照仍会跑完，
            // 这里必须立刻退场，否则会把 inGameHasFocus 再写回 false（永久锁视角）。
            return;
        }
        try {
            boolean open = guiOpen.getAsBoolean();
            // 先做"接管鼠标"这件事，且必须**在早退之前**：关闭界面时同样要把它恢复回去，
            // 否则关掉 GUI 后游戏再也收不到鼠标（视角转不动、点不了东西）。
            applyGameInputSuppression(open);
            if (!open) {
                return;
            }
            // 只在**游戏内**顶替外部界面。主菜单/加载界面也是外部客户端自己的 screen，
            // 但在那里把它关掉会让 MC 无界面可渲染（没有世界 → 直接白屏），
            // 而玩家的诉求只是"开了我们的界面时别看到对方的 ClickGUI"——那发生在游戏内。
            if (!bridge.inWorld()) {
                return;
            }
            Object minecraft = bridge.minecraft();
            if (minecraft == null) {
                return;
            }
            Object screen = nativeScreen(minecraft);
            if (screen == null) {
                return;
            }
            Class<?> screenClass = screen.getClass();
            if (!isForeignScreen(screenClass.getName())) {
                return;
            }
            if (!closeScreen(minecraft)) {
                return;
            }
            if (!loggedOnce) {
                loggedOnce = true;
                System.out.println("[nocturne] suppressed foreign screen while our GUI is open: "
                        + screenClass.getName());
            }
        } catch (Throwable ignored) {
            // 每帧回调：这里的任何问题都不该影响游戏。
        }
    }

    /**
     * 我们的界面打开期间让**游戏**停止处理鼠标。
     *
     * <p>不这样做的话，拖动滑块 / 点按钮的同时视角也在转，而且**点不中**：游戏抓着鼠标时
     * （SDL 相对模式 / GLFW 的 cursor disabled）系统光标被锁在窗口中心，指针查询拿不到真实位置，
     * 我们的界面于是算不出鼠标在哪。26.3 实测就是这个症状。
     *
     * <p>两条路，按版本各走一条：
     * <ul>
     *   <li>现代（1.14.4+）：{@code MouseHandler.releaseMouse()} / {@code grabMouse()}。
     *       <b>必须走游戏自己的 API</b>——只把 SDL/GLFW 的抓取状态改掉是没用的：游戏的
     *       {@code mouseGrabbed} 仍为 true，它每帧/每次窗口状态变化都会再把抓取设回来
     *       （26.3 实测：我们自己放开后又立刻被游戏抓回去，于是视角照转）。</li>
     *   <li>1.8.9：写 {@code Minecraft.inGameHasFocus}（那时没有 MouseHandler）。</li>
     * </ul>
     *
     * <p>每帧复查是必要的：玩家切出再切回来时游戏会自己重新抓取，只放开一次不够。放开过才还原，
     * 否则「在主菜单（游戏本来就没抓）打开我们的界面再关掉」会把光标锁死。
     *
     * @param guiOpen 我们的界面是否打开
     */
    private void applyGameInputSuppression(boolean guiOpen) {
        Object handler = mouseHandler();
        Object grabbed = handler == null ? null
                : bridge.callMapped(handler, ClassType.MOUSE_HANDLER, "isMouseGrabbed");
        boolean faceAvailable = grabbed instanceof Boolean;
        boolean value = faceAvailable && ((Boolean) grabbed).booleanValue();
        boolean nativeScreen = hasNativeScreen();
        if (!faceAvailable && handler != null && guiOpen) {
            if (!warnedUnreadableGrab) {
                warnedUnreadableGrab = true;
                System.out.println("[nocturne] WARNING: MouseHandler.isMouseGrabbed unreadable;"
                        + " falling back to unconditional releaseMouse while our GUI is open");
            }
        }
        MouseAction action = decideMouseAction(guiOpen, handler != null, faceAvailable, value,
                mouseReleased, nativeScreen);
        if (action == MouseAction.RELEASE) {
            bridge.callMapped(handler, ClassType.MOUSE_HANDLER, "releaseMouse");
            mouseReleased = true;
            if (!loggedInputSuppression) {
                loggedInputSuppression = true;
                System.out.println("[nocturne] game mouse released while our GUI is open"
                        + " (MouseHandler.releaseMouse)");
            }
        } else if (!faceAvailable && handler != null && guiOpen) {
            // 读不到抓取状态：releaseMouse 本身幂等，每次界面打开期间重申一次是安全的。
            // 游戏在窗口重新激活时可能自行抓回，不能用 !mouseReleased 把重申限制为一次。
            bridge.callMapped(handler, ClassType.MOUSE_HANDLER, "releaseMouse");
            mouseReleased = true;
        } else if (action == MouseAction.GRAB) {
            bridge.callMapped(handler, ClassType.MOUSE_HANDLER, "grabMouse");
            mouseReleased = false;
        }
        applyLegacyFocusFlag(guiOpen);
    }

    /** 一帧里对游戏鼠标抓取要做的事。 */
    enum MouseAction {
        /** 什么都不做。 */
        NONE,
        /** 放开鼠标（我们的界面需要用系统光标）。 */
        RELEASE,
        /** 把鼠标还给游戏。 */
        GRAB
    }

    /**
     * 决定这一帧要对游戏鼠标抓取做什么（把判定与副作用分开，便于钉契约）。
     *
     * @param guiOpen       我们的界面是否打开
     * @param faceAvailable 该版本的鼠标面是否可用（现代才有 MouseHandler）
     * @param grabbed       游戏当前是否抓着鼠标
     * @param suppressed    之前是否**由我们**放开过
     * @return 本帧要执行的动作
     */
    static MouseAction decideMouseAction(boolean guiOpen, boolean faceAvailable, boolean grabbed,
                                         boolean suppressed) {
        return decideMouseAction(guiOpen, faceAvailable, grabbed, suppressed, false);
    }

    /**
     * 决定这一帧要对游戏鼠标抓取做什么。
     *
     * @param guiOpen       我们的界面是否打开
     * @param faceAvailable 该版本的鼠标面是否可用（现代才有 MouseHandler）
     * @param grabbed       游戏当前是否抓着鼠标
     * @param suppressed    之前是否由我们放开过
     * @param nativeScreen  当前是否显示原生 Screen（此时绝不能抓取，否则光标锁进菜单）
     * @return 本帧要执行的动作
     */
    static MouseAction decideMouseAction(boolean guiOpen, boolean faceAvailable, boolean grabbed,
                                         boolean suppressed, boolean nativeScreen) {
        return decideMouseAction(guiOpen, faceAvailable, faceAvailable, grabbed, suppressed,
                nativeScreen);
    }

    /**
     * @param handlerAvailable 是否存在 MouseHandler；与抓取状态是否可读分开判定
     */
    static MouseAction decideMouseAction(boolean guiOpen, boolean handlerAvailable,
                                         boolean faceAvailable, boolean grabbed,
                                         boolean suppressed, boolean nativeScreen) {
        if (!faceAvailable) {
            // 状态不可读不代表 handler 不存在：我们已经 release 过，就必须在关闭 GUI 后抓回。
            return !guiOpen && handlerAvailable && suppressed && !nativeScreen
                    ? MouseAction.GRAB : MouseAction.NONE;
        }
        if (guiOpen) {
            // 每帧复查：游戏会在窗口重新激活等时机再把鼠标抓回去。
            return grabbed ? MouseAction.RELEASE : MouseAction.NONE;
        }
        if (nativeScreen) {
            // 原生界面（暂停菜单/背包/聊天）需要可见光标；等它关闭后的下一帧再抓回。
            return MouseAction.NONE;
        }
        return suppressed ? MouseAction.GRAB : MouseAction.NONE;
    }

    /** 取鼠标处理器；该版本没有（1.13 及更早）或读不到时返回 {@code null}。 */
    private Object mouseHandler() {
        Object minecraft = bridge.minecraft();
        return minecraft == null ? null
                : bridge.readField(minecraft, ClassType.MINECRAFT, "mouseHandler");
    }

    /**
     * 1.8.9 那条路：写 {@code Minecraft.inGameHasFocus}。
     *
     * <p>现代版本没有这个字段（26.3 的表里是 {@code absent}），写失败就静默跳过——那条路由
     * {@link #applyGameInputSuppression} 的 MouseHandler 分支负责。
     *
     * @param guiOpen 我们的界面是否打开
     */
    private void applyLegacyFocusFlag(boolean guiOpen) {
        Object minecraft = bridge.minecraft();
        if (minecraft == null) {
            return;
        }
        boolean suppress = guiOpen && bridge.inWorld();
        if (suppress) {
            if (savedFocus == null) {
                Object current = bridge.readField(minecraft, ClassType.MINECRAFT, "inGameHasFocus");
                if (!(current instanceof Boolean)) {
                    return;   // 该版本没有这个字段：交给 MouseHandler 那条路
                }
                savedFocus = (Boolean) current;
            }
            if (!Boolean.TRUE.equals(savedFocus)) {
                return;       // 游戏本来就没在处理输入，不需要压制
            }
            if (bridge.writeField(minecraft, ClassType.MINECRAFT, "inGameHasFocus", false)
                    && !loggedInputSuppression) {
                loggedInputSuppression = true;
                System.out.println("[nocturne] game mouse handling suppressed while our GUI is open"
                        + " (Minecraft.inGameHasFocus=false)");
            }
            return;
        }
        // 只在"确实由我们压过"时才恢复，而且恢复到**改前的原值**：
        // 主菜单（原本就是 false）绝不能因此被置成 true。
        if (savedFocus != null) {
            if (hasNativeScreen()) {
                // 原生暂停/背包界面仍需要可见光标；保留原值，待它关闭后再恢复。
                return;
            }
            bridge.writeField(minecraft, ClassType.MINECRAFT, "inGameHasFocus",
                    savedFocus.booleanValue());
            savedFocus = null;
        }
    }

    /**
     * 自销毁（panic）时的恢复：把游戏鼠标抓取与 1.8.9 的 {@code inGameHasFocus} 还原。
     *
     * <p><b>为什么必须由外部主动调</b>：本守护是每帧监听器，而 panic 会清空帧分发器——之后
     * {@link #onFrame()} 再也不会被驱动，我们改过的外部状态（放开鼠标抓取、{@code inGameHasFocus=false}）
     * 就永久留在那儿：1.8.9–1.12 表现为鼠标视角永久失效。注册点是
     * {@code NocturneRuntime.addShutdown}，由 panic 在清空分发器前调用。
     *
     * <p>只还原<b>由我们</b>改过的项（各标志记账），不碰游戏自己设置的抓取状态。
     * 异常一律吞掉：这是尽力而为的清理路径，不能把异常抛回 panic 的调用方。
     */
    public void restore() {
        if (restored) {
            return;
        }
        restored = true;
        try {
            if (mouseReleased) {
                Object handler = mouseHandler();
                Object minecraft = bridge.minecraft();
                boolean nativeScreen = minecraft != null && (hasNativeScreen());
                if (handler != null && !nativeScreen) {
                    bridge.callMapped(handler, ClassType.MOUSE_HANDLER, "grabMouse");
                    mouseReleased = false;
                }
                // handler 为 null（1.8.9 没有 MouseHandler）或原生界面开着：保留标志，
                // 但不能清掉——那会让"由我们放开过"这件事丢失。
            }
            if (savedFocus != null) {
                Object minecraft = bridge.minecraft();
                if (minecraft != null) {
                    bridge.writeField(minecraft, ClassType.MINECRAFT, "inGameHasFocus",
                            savedFocus.booleanValue());
                }
                savedFocus = null;
            }
        } catch (Throwable failure) {
            // 尽力而为：恢复失败也不该影响 panic 的其余步骤；但要留一条痕迹，
            // 否则真机“panic 后视角失效”完全查不到原因。
            if (restoreFailureLogged.compareAndSet(false, true)) {
                System.out.println("[nocturne] foreign screen guard restore failed: " + failure);
            }
        }
    }

    /** 恢复失败是否已记录（只打一次）。 */
    private final java.util.concurrent.atomic.AtomicBoolean restoreFailureLogged =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /** @return 当前是否显示原生 Screen（映射读不到时按形状兜底）。 */
    private boolean hasNativeScreen() {
        try {
            Object minecraft = bridge.minecraft();
            return minecraft != null && nativeScreen(minecraft) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 字段 → Gui.screen() → 形状兜底；26.x 的屏幕挂在 Gui 上。 */
    Object nativeScreen(Object minecraft) {
        Object screen = bridge.readField(minecraft, ClassType.MINECRAFT, "currentScreen");
        if (screen == null) {
            screen = bridge.readField(minecraft, ClassType.MINECRAFT, "screen");
        }
        if (screen == null) {
            screen = readGuiScreen(minecraft);
        }
        return screen != null ? screen : readScreenByShape(minecraft);
    }

    /** 26.3 的 Minecraft 没有 currentScreen/screen，改从 Gui.screen() 读取。 */
    private Object readGuiScreen(Object minecraft) {
        try {
            if (bridge.mapping() == null || bridge.mapping().isMemberAbsent(ClassType.HUD, "screen")) {
                return null;
            }
            Object gui = bridge.readField(minecraft, ClassType.MINECRAFT, "gui");
            return gui == null ? null : bridge.callMapped(gui, ClassType.HUD, "screen");
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * 按形状读当前 screen：非 static、类型名以 {@code Screen} 结尾的字段（1.8.9 的
     * {@code GuiScreen}、26.x 的 {@code Screen} 都命中）。
     */
    private static Object readScreenByShape(Object minecraft) {
        for (java.lang.reflect.Field field : minecraft.getClass().getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers())
                    || !field.getType().getSimpleName().endsWith("Screen")) {
                continue;
            }
            try {
                field.setAccessible(true);
                return field.get(minecraft);
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    /**
     * 关闭当前 screen。
     *
     * <p>形参匹配不用类名后缀：vanilla/Fabric 下形参是 {@code axu}/{@code class_437}，
     * {@code endsWith("Screen")} 永不命中。改为「单参 void 且形参类型能接住当前 screen 实例」，
     * 与各命名空间无关；26.x 的 {@code setScreen} 在 {@code Gui} 上，再对 {@code minecraft.gui}
     * 试一次同一规则。
     */
    private boolean closeScreen(Object minecraft) {
        Object screen = nativeScreen(minecraft);
        if (invokeClose(minecraft, screen)) {
            return true;
        }
        try {
            if (bridge.mapping() != null && !bridge.mapping().isMemberAbsent(ClassType.HUD, "setScreen")) {
                Object gui = bridge.readField(minecraft, ClassType.MINECRAFT, "gui");
                return gui != null && invokeClose(gui, screen);
            }
        } catch (Throwable ignored) {
            // 映射缺失时按无法关闭处理，不把异常带进帧回调。
        }
        return false;
    }

    /** 在 owner 上找 {@code (Screen 超类型)V} 并传入 null；找不到/调用失败返回 false。 */
    static boolean invokeClose(Object owner, Object screen) {
        Class<?> screenType = screen == null ? null : screen.getClass();
        for (java.lang.reflect.Method method : owner.getClass().getMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (parameters.length != 1 || method.getReturnType() != void.class) {
                continue;
            }
            boolean compatible = screenType != null
                    ? parameters[0].isAssignableFrom(screenType)
                    : parameters[0].getSimpleName().endsWith("Screen");
            if (!compatible) {
                continue;
            }
            try {
                method.setAccessible(true);
                method.invoke(owner, new Object[]{null});
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }
}
