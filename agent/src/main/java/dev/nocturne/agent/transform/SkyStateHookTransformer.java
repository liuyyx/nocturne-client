package dev.nocturne.agent.transform;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;

/**
 * 捕获 {@code SkyRenderer#extractRenderState(..., SkyRenderState)} 的第四个形参，
 * 在方法每个返回点交给 bootstrap 汇消费。
 *
 * <p>返回点不读取局部变量：带 StackMapTable 的方法可能把形参槽裁成 {@code top}。
 * 方法头把 state 压进 bootstrap 的 ThreadLocal，返回点只调用无参消费入口。
 */
public final class SkyStateHookTransformer implements ClassFileTransformer {
    private final String targetClass;
    private final String method;
    private final String descriptor;
    private final String hookOwner;
    private final String beginMethod;
    private final String endMethod;
    private final int stateSlot;

    public SkyStateHookTransformer(String targetClass, String method, String descriptor,
                                  String hookOwner, String beginMethod, String endMethod,
                                  int stateSlot) {
        this.targetClass = targetClass.replace('.', '/');
        this.method = method;
        this.descriptor = descriptor;
        this.hookOwner = hookOwner.replace('.', '/');
        this.beginMethod = beginMethod;
        this.endMethod = endMethod;
        this.stateSlot = stateSlot;
    }

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain, byte[] classfileBuffer) {
        if (!targetClass.equals(className) || TransformGuard.containsHook(classfileBuffer, hookOwner, endMethod)) {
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
                        public void visitCode() {
                            super.visitCode();
                            super.visitVarInsn(Opcodes.ALOAD, stateSlot);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, hookOwner, beginMethod,
                                    "(Ljava/lang/Object;)V", false);
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, hookOwner, endMethod,
                                        "()V", false);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return writer.toByteArray();
        } catch (Throwable t) {
            System.out.println("[nocturne] sky state hook failed on "
                    + targetClass + "." + method + ": " + t);
            return null;
        }
    }
}
