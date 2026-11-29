package io.github.gigmdjh.compatmod.mixin.iris;

import io.github.gigmdjh.compatmod.config.CompatClientConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iris의 그림자 렌더링 패스를 설정에 따라 생략한다.
 *
 * <p>대상 모드가 없으면 CompatMixinPlugin이 이 믹스인을 적용하지 않는다.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowRenderer", remap = false)
public abstract class IrisShadowMixin {

    @Inject(
            method = "renderShadows",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void compatmod$skipShadowPassWhenConfigured(CallbackInfo ci) {
        if (CompatClientConfig.disableIrisShadowRendering()) {
            ci.cancel();
        }
    }
}
