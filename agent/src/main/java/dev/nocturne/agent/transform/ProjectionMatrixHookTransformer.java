package dev.nocturne.agent.transform;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;

/**
 * 在返回对象的末尾调用回调，把 {@code this} 与返回值一起交给钩子。
 *
 * <p>26.x 的 {@code Projection#getMatrix(Matrix4f)} 每次返回前都会把内部缓存矩阵复制到形参，
 * 因此在返回点只改副本不会污染下一次调用；关闭功能后下一次返回自然恢复原始投影。
 */
public final class ProjectionMatrixHookTransformer implements ClassFileTransformer {
    private static final String HOOK_DESCRIPTOR =
            "(Ljava/lang/Object;Ljava/lang/Object;)V";

    private final String targetClass;
    private final String method;
    private final String descriptor;
    private final String hookOwner;
    private final String hookMethod;

    public ProjectionMatrixHookTransformer(String targetClass, String method, String descriptor,
                                           String hookOwner, String hookMethod) {
        if (Type.getReturnType(descriptor).getSort() != Type.OBJECT) {
            throw new IllegalArgumentException("target must return an object");
        }
        this.targetClass = targetClass.replace('.', '/');
        this.method = method;
        this.descriptor = descriptor;
        this.hookOwner = hookOwner.replace('.', '/');
        this.hookMethod = hookMethod;
    }

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain, byte[] classfileBuffer) {
        if (!targetClass.equals(className)
                || TransformGuard.containsHook(classfileBuffer, hookOwner, hookMethod)) {
            return null;
        }
        try {
            ClassReader reader = new ClassReader(classfileBuffer);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc,
                                                 String signature, String[] exceptions) {
                    MethodVisitor delegate = super.visitMethod(access, name, desc, signature, exceptions);
                    if (!method.equals(name) || !descriptor.equals(desc)
                            || (access & Opcodes.ACC_STATIC) != 0) {
                        return delegate;
                    }
                    return new MethodVisitor(Opcodes.ASM9, delegate) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.ARETURN) {
                                // 栈顶是返回对象：DUP 后把 this 放到对象下面，
                                // 调完 (this, matrix) 仍保留原对象供 ARETURN。
                                super.visitInsn(Opcodes.DUP);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, hookOwner, hookMethod,
                                        HOOK_DESCRIPTOR, false);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return writer.toByteArray();
        } catch (Throwable t) {
            System.out.println("[nocturne] projection hook failed on "
                    + targetClass + "." + method + ": " + t);
            return null;
        }
    }
}
