package nocturne.mixin;

import net.minecraft.class_329;
import nocturne.Host;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.15 Fabric API 尚无 HUD 渲染事件,在 InGameHud.render 返回时调用探针。
// 1.15 Fabric API has no HUD render event; invoke the probe at InGameHud.render return.
@Mixin(class_329.class)
public abstract class HudMixin {
    @Inject(method = "method_1753", at = @At("RETURN"))
    private void nocturneHud(float partial, CallbackInfo info) {
        Host.onHud(partial);
    }
}
