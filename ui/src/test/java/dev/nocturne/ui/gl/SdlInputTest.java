package dev.nocturne.ui.gl;

import dev.nocturne.client.input.KeyMap;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.function.IntSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SdlInputTest {
    @Test
    void pointerUsesKeyboardFocusWhenMouseFocusIsUnavailable() throws Exception {
        InputSource input = source();

        assertEquals(80, input.mouseX(), 0.001);
        assertEquals(90, input.mouseY(), 0.001);
        assertFalse(input.mouseDown(0));
        assertTrue(input.mouseDown(1));
        assertFalse(input.mouseDown(2));
    }

    @Test
    void keyboardStateDistinguishesRightShiftFromLeftShift() throws Exception {
        InputSource input = source();

        assertTrue(input.keyDown(KeyMap.VK_RIGHT_SHIFT));
        assertFalse(input.keyDown(KeyMap.VK_LEFT_SHIFT));
    }

    private static SdlInput source() throws ReflectiveOperationException {
        // 局部绑定测试方法，不在测试类路径上伪造 org.lwjgl.sdl，避免影响其他后端探测。
        Constructor<SdlInput> constructor = SdlInput.class.getDeclaredConstructor(
                IntSupplier.class, IntSupplier.class, Method.class, Method.class,
                Method.class, Method.class, Method.class, Method.class,
                Method.class, Method.class, Method.class, Method.class);
        constructor.setAccessible(true);
        return constructor.newInstance((IntSupplier) () -> 800, (IntSupplier) () -> 600,
                method("mouseState", FloatBuffer.class, FloatBuffer.class), method("keyboardState"),
                method("mouseFocus"), method("keyboardFocus"),
                method("windowSize", long.class, IntBuffer.class, IntBuffer.class), null,
                null, null, null, null);
    }

    private static Method method(String name, Class<?>... parameters) throws NoSuchMethodException {
        Method method = SdlInputTest.class.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    private static int mouseState(FloatBuffer x, FloatBuffer y) {
        x.put(0, 40);
        y.put(0, 30);
        return 4; // SDL 右键位，不是通用输入中的按钮索引。
    }

    private static ByteBuffer keyboardState() {
        ByteBuffer keys = ByteBuffer.allocate(230);
        keys.put(229, (byte) 1); // SDL_SCANCODE_RSHIFT。
        return keys;
    }

    private static long mouseFocus() {
        return 0;
    }

    private static long keyboardFocus() {
        return 71;
    }

    private static boolean windowSize(long window, IntBuffer width, IntBuffer height) {
        if (window != 71) return false;
        width.put(0, 400);
        height.put(0, 200);
        return true;
    }
}
