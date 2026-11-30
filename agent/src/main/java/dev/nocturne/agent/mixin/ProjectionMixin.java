package dev.nocturne.agent.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** 空壳 mixin：真正改写由 {@link NocturneMixinPlugin#postApply} 完成。 */
@Mixin(targets = "net.minecraft.client.renderer.Projection")
public final class ProjectionMixin {
    private ProjectionMixin() {
    }
}
