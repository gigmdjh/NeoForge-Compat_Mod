package io.github.gigmdjh.compatmod.mixin.iris;

import com.chromeware.cyberware.ImplantEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iris 셰이더 + Chromeware 광학 안구 야간 시야.
 *
 * <p>Chromeware는 바닐라 라이트맵(LightTexture)만 고쳐서 야간 시야를 만든다.
 * 그런데 Iris 셰이더 팩은 자체 조명을 계산하고 야간 시야를 {@code nightVision} 유니폼
 * (= 실제 야간 시야 포션 효과)으로만 받아서, 이식으로 켠 야간 시야가 화면에 반영되지 않는다.
 * 그래서 Chromeware 야간 시야가 켜져 있으면 이 유니폼 값을 1로 올려준다.
 *
 * <p>메서드 이름은 Iris 소스 기억 기준이라 {@code require = 0}으로 두었다.
 * 없으면 아무 일도 하지 않고 넘어간다. 클라이언트 전용.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CommonUniforms", remap = false)
public abstract class IrisNightVisionMixin {

    @Inject(method = "getNightVision", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void compatmod$chromewareNightVision(CallbackInfoReturnable<Float> cir) {
        if (cir.getReturnValueF() >= 1.0F) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && ImplantEffects.nightVision(player)) {
            cir.setReturnValue(1.0F);
        }
    }
}
