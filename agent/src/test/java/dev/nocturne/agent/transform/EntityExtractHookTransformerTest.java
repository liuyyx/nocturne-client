package dev.nocturne.agent.transform;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import static org.junit.jupiter.api.Assertions.assertSame;

/** 返回捕获必须保留原返回值，并把首个实参（不是 this）与返回 state 交给钩子。 */
class EntityExtractHookTransformerTest {
    private static final String TARGET = "dev/nocturne/agent/transform/EntityExtractSubject";
    private static final String SINK = Sink.class.getName().replace('.', '/');

    public static final class Sink {
        static Object entity;
        static Object state;

        public static void capture(Object entity, Object state) {
            Sink.entity = entity;
            Sink.state = state;
        }
    }

    @Test
    void capturesEntityAndReturnedStateWithoutChangingTheReturn() throws Exception {
        Sink.entity = null;
        Sink.state = null;
        byte[] patched = new EntityExtractHookTransformer(TARGET, "extract",
                "(Ljava/lang/Object;F)Ljava/lang/Object;", SINK, "capture")
                .transform(getClass().getClassLoader(), TARGET, null, null, subject());
        Class<?> type = define(patched);
        Object instance = type.getDeclaredConstructor().newInstance();
        Object entity = new Object();
        Object returned = type.getMethod("extract", Object.class, float.class)
                .invoke(instance, entity, 0.5f);
        assertSame(entity, Sink.entity);
        assertSame(returned, Sink.state);
        assertSame(entity, returned, "测试方法原样返回输入，验证栈上仍保留正确返回值");
    }

    private static byte[] subject() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, TARGET, null, "java/lang/Object", null);
        MethodVisitor init = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC, "extract",
                "(Ljava/lang/Object;F)Ljava/lang/Object;", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static Class<?> define(byte[] bytes) {
        return new ClassLoader(EntityExtractHookTransformerTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass(TARGET.replace('/', '.'), bytes, 0, bytes.length);
            }
        }.define();
    }
}
