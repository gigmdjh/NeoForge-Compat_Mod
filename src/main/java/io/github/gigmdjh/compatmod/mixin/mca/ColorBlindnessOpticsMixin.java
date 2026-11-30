package io.github.gigmdjh.compatmod.mixin.mca;

import com.chromeware.cyberware.KiroshiOptics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCA 색맹 특성과 Chromeware 광학 안구의 상호작용.
 *
 * 광학 안구가 이식되어 있는 동안에만 클라이언트에서 MCA의 color_blind
 * 특성 판정을 무효화한다. 안구를 제거하면 원래 MCA 판정이 다시 적용된다.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.Traits", remap = false)
public abstract class ColorBlindnessOpticsMixin {
    @Inject(
            method = "hasTrait",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 0
    )
    private void compatmod$ignoreColorBlindnessWithOptics(
            String trait,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!"color_blind".equals(trait)) {
            return;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && KiroshiOptics.installed(player) != null) {
            cir.setReturnValue(false);
        }
    }
}
