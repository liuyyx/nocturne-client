package dev.nocturne.agent.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** 空壳 mixin：真正改写由 {@link NocturneMixinPlugin#postApply} 完成。 */
@Mixin(targets = "net.minecraft.client.renderer.SkyRenderer")
public final class SkyRendererMixin {
    private SkyRendererMixin() {
    }
}
