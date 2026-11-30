package dev.nocturne.agent.transform;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** 天空状态必须在方法返回点以头部捕获的 state 消费。 */
class SkyStateHookTransformerTest {
    private static final String TARGET = "dev/nocturne/agent/transform/SkySubject";
    private static final String SINK = Sink.class.getName().replace('.', '/');

    public static final class Sink {
        static Object captured;
        static int ends;

        public static void begin(Object state) { captured = state; }
        public static void end() { ends++; }
    }

    @Test
    void passesFourthArgumentToEndCallback() throws Exception {
        Sink.captured = null;
        Sink.ends = 0;
        String descriptor = "(Ljava/lang/Object;FLjava/lang/Object;Ljava/lang/Object;)V";
        byte[] patched = new SkyStateHookTransformer(TARGET, "extract", descriptor,
                SINK, "begin", "end", 4)
                .transform(getClass().getClassLoader(), TARGET, null, null, subject(descriptor));
        Class<?> type = define(patched);
        Object instance = type.getDeclaredConstructor().newInstance();
        Object state = new Object();
        type.getMethod("extract", Object.class, float.class, Object.class, Object.class)
                .invoke(instance, new Object(), 0f, new Object(), state);

        assertSame(state, Sink.captured);
        assertEquals(1, Sink.ends);
    }

    private static byte[] subject(String descriptor) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, TARGET, null, "java/lang/Object", null);
        MethodVisitor init = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC, "extract", descriptor, null, null);
        method.visitCode();
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static Class<?> define(byte[] bytes) {
        return new ClassLoader(SkyStateHookTransformerTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass(TARGET.replace('/', '.'), bytes, 0, bytes.length);
            }
        }.define();
    }
}
