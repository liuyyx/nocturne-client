package dev.nocturne.agent.transform;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** 投影矩阵返回回调：必须拿到 this、返回对象，并且返回值原样保留。 */
class ProjectionMatrixHookTransformerTest {
    private static final String TARGET = "dev/nocturne/agent/transform/ProjectionSubject";
    private static final String SINK = Sink.class.getName().replace('.', '/');

    public static final class Sink {
        static Object projection;
        static Object matrix;
        static int calls;

        public static void aspect(Object projection, Object matrix) {
            Sink.projection = projection;
            Sink.matrix = matrix;
            Sink.calls++;
        }
    }

    @Test
    void passesProjectionAndReturnedMatrix() throws Exception {
        Sink.calls = 0;
        byte[] patched = new ProjectionMatrixHookTransformer(TARGET, "getMatrix",
                "()Ljava/lang/Object;", SINK, "aspect")
                .transform(getClass().getClassLoader(), TARGET, null, null, subject());
        Class<?> type = define(patched);
        Object instance = type.getDeclaredConstructor().newInstance();
        Object matrix = new Object();
        type.getField("matrix").set(instance, matrix);

        Object returned = type.getMethod("getMatrix").invoke(instance);

        assertSame(matrix, returned);
        assertSame(instance, Sink.projection);
        assertSame(matrix, Sink.matrix);
        assertEquals(1, Sink.calls);
    }

    private static byte[] subject() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, TARGET, null, "java/lang/Object", null);
        writer.visitField(Opcodes.ACC_PUBLIC, "matrix", "Ljava/lang/Object;", null, null).visitEnd();
        MethodVisitor init = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC, "getMatrix",
                "()Ljava/lang/Object;", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitFieldInsn(Opcodes.GETFIELD, TARGET, "matrix", "Ljava/lang/Object;");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static Class<?> define(byte[] bytes) {
        return new ClassLoader(ProjectionMatrixHookTransformerTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass(TARGET.replace('/', '.'), bytes, 0, bytes.length);
            }
        }.define();
    }
}
