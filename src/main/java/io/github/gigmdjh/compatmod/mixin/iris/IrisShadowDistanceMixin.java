package io.github.gigmdjh.compatmod.mixin.iris;

import io.github.gigmdjh.compatmod.config.CompatClientConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iris가 실제 사용할 그림자 거리에 상한을 적용한다.
 * 거리를 줄여도 가까운 그림자는 유지하며, 원래 값이 0이면 그대로 둔다.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.gui.option.IrisVideoSettings", remap = false)
public abstract class IrisShadowDistanceMixin {

    @Inject(
            method = "getOverriddenShadowDistance(I)I",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private static void compatmod$capShadowDistance(
            int baseDistance,
            CallbackInfoReturnable<Integer> cir
    ) {
        int configuredCap = CompatClientConfig.maxIrisShadowDistanceChunks();
        int currentDistance = cir.getReturnValueI();

        if (currentDistance > configuredCap) {
            cir.setReturnValue(configuredCap);
        }
    }
}
