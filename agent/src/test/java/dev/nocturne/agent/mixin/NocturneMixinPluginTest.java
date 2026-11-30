package dev.nocturne.agent.mixin;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HUD 后置钩子的字节码边界回归。 */
class NocturneMixinPluginTest {

    @Test
    void projectionMixinScalesEveryReturnMatrix() {
        NocturneMixinPlugin.configure(null, null, null, null, null);
        ClassNode node = new ClassNode();
        node.name = "net/minecraft/client/renderer/Projection";
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getMatrix",
                "(Lorg/joml/Matrix4f;)Lorg/joml/Matrix4f;", null, null);
        method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 1;
        method.maxLocals = 2;
        node.methods.add(method);

        new NocturneMixinPlugin().postApply(node.name, node,
                "dev.nocturne.agent.mixin.ProjectionMixin", null);

        assertTrue(hasInvoke(method, "aspectProjection"));
        assertTrue(method.maxStack >= 3);
    }

    @Test
    void lightmapMixinCancelsBeforeOriginalRender() {
        NocturneMixinPlugin.configure(null, null, null, null, null);
        ClassNode node = new ClassNode();
        node.name = "net/minecraft/client/renderer/Lightmap";
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "render",
                "(Lnet/minecraft/client/renderer/state/LightmapRenderState;)V", null, null);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 0;
        method.maxLocals = 2;
        node.methods.add(method);

        new NocturneMixinPlugin().postApply(node.name, node,
                "dev.nocturne.agent.mixin.LightmapMixin", null);

        assertTrue(hasInvoke(method, "filterLightmap"));
        assertTrue(method.instructions.getFirst().getOpcode() == Opcodes.ALOAD);
        assertTrue(method.maxStack >= 2);
    }

    @Test
    void skyMixinCapturesStateAndConsumesOnReturn() {
        NocturneMixinPlugin.configure(null, null, null, null, null);
        ClassNode node = new ClassNode();
        node.name = "net/minecraft/client/renderer/SkyRenderer";
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "extractRenderState",
                "(Lnet/minecraft/client/multiplayer/ClientLevel;F"
                        + "Lnet/minecraft/client/Camera;"
                        + "Lnet/minecraft/client/renderer/state/level/SkyRenderState;)V",
                null, null);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 0;
        method.maxLocals = 5;
        node.methods.add(method);

        new NocturneMixinPlugin().postApply(node.name, node,
                "dev.nocturne.agent.mixin.SkyRendererMixin", null);

        assertTrue(hasInvoke(method, "skyStateBegin"));
        assertTrue(hasInvoke(method, "skyStateEnd"));
        assertTrue(method.maxStack >= 1);
    }

    private static boolean hasInvoke(MethodNode method, String name) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode && name.equals(((MethodInsnNode) insn).name)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void agentShapeOnlyAppliesScreenMixin() {
        NocturneMixinPlugin.configure("net/minecraft/client/gui/screens/Screen",
                "render", "()V", null, null);
        NocturneMixinPlugin plugin = new NocturneMixinPlugin();
        String prefix = "dev.nocturne.agent.mixin.";

        assertTrue(plugin.shouldApplyMixin("Screen", prefix + "ScreenRenderMixin"));
        assertFalse(plugin.shouldApplyMixin("Hud", prefix + "HudRenderMixin"));
        assertFalse(plugin.shouldApplyMixin("Mouse", prefix + "MouseInputMixin"));
        assertFalse(plugin.shouldApplyMixin("Keyboard", prefix + "KeyboardInputMixin"));

        NocturneMixinPlugin.configure(null, null, null, null, null);
        assertTrue(plugin.shouldApplyMixin("Screen", prefix + "ScreenRenderMixin"));
        assertTrue(plugin.shouldApplyMixin("Hud", prefix + "HudRenderMixin"));
        assertTrue(plugin.shouldApplyMixin("Mouse", prefix + "MouseInputMixin"));
        assertTrue(plugin.shouldApplyMixin("Keyboard", prefix + "KeyboardInputMixin"));
    }

    @Test
    void agentInputPostApplyDoesNotPatchMethods() {
        NocturneMixinPlugin.configure("net/minecraft/client/gui/screens/Screen",
                "render", "()V", null, null);
        ClassNode node = new ClassNode();
        node.name = "net/minecraft/client/MouseHandler";
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "onPress", "()V", null, null);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(method);

        new NocturneMixinPlugin().postApply(node.name, node,
                "dev.nocturne.agent.mixin.MouseInputMixin", null);

        assertEquals(1, method.instructions.size());
        assertEquals(Opcodes.RETURN, method.instructions.getFirst().getOpcode());
        NocturneMixinPlugin.configure(null, null, null, null, null);
    }

    @Test
    void hudHookRunsAfterDepthClearWithoutCallerLocalSlot() {
        NocturneMixinPlugin.configure(null, null, null, null, null);
        ClassNode node = new ClassNode();
        node.name = "net/minecraft/class_757";
        MethodNode render = new MethodNode(Opcodes.ACC_PUBLIC, "method_3192",
                "(Lnet/minecraft/class_9779;Z)V", null, null);
        render.instructions.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/class_332"));
        render.instructions.add(new VarInsnNode(Opcodes.ASTORE, 11));
        render.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/mojang/blaze3d/systems/RenderSystem", "clear", "(IZ)V", false));
        render.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(render);

        new NocturneMixinPlugin().postApply(node.name, node,
                "dev.nocturne.agent.mixin.HudRenderMixin", null);

        AbstractInsnNode clear = null;
        for (AbstractInsnNode instruction : render.instructions) {
            if (instruction instanceof MethodInsnNode
                    && "clear".equals(((MethodInsnNode) instruction).name)) {
                clear = instruction;
                break;
            }
        }
        assertNotNull(clear, "precondition: depth clear exists");
        assertTrue(clear.getNext() instanceof MethodInsnNode,
                "deferred hook must start immediately after depth clear");
        MethodInsnNode hook = (MethodInsnNode) clear.getNext();
        assertEquals("dev/nocturne/agent/GuiDrawHook", hook.owner);
        assertEquals("onHudDrawDeferred", hook.name);
        assertEquals("()V", hook.desc, "caller local slots may be rewritten by other mixins");
        assertEquals(Opcodes.RETURN, hook.getNext().getOpcode());
    }

    @Test
    void hudCaptureUsesStableGuiRenderParameter() {
        NocturneMixinPlugin.configure(null, null, null, null, null);
        ClassNode node = new ClassNode();
        node.name = "net/minecraft/class_329";
        MethodNode render = new MethodNode(Opcodes.ACC_PUBLIC, "method_1753",
                "(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V", null, null);
        render.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(render);

        new NocturneMixinPlugin().postApply(node.name, node,
                "dev.nocturne.agent.mixin.HudRenderMixin", null);

        VarInsnNode graphics = (VarInsnNode) render.instructions.getFirst();
        assertEquals(Opcodes.ALOAD, graphics.getOpcode());
        assertEquals(1, graphics.var);
        MethodInsnNode hook = (MethodInsnNode) graphics.getNext();
        assertEquals("onHudDrawCapture", hook.name);
        assertEquals("(Ljava/lang/Object;)V", hook.desc);
        assertEquals(Opcodes.RETURN, hook.getNext().getOpcode());
    }
}
