package io.github.gigmdjh.compatmod.mixin.mca;

import com.chromeware.cyberware.KiroshiOptics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.lang.reflect.Method;

/**
 * MCA 색맹 특성과 Chromeware 광학 안구의 상호작용.
 *
 * 광학 안구가 이식되어 있는 동안에만 클라이언트에서 MCA의 color_blind 특성 판정을 무효화한다.
 * 안구를 제거하면 원래 MCA 판정이 다시 적용된다.
 * hasTrait(Trait), hasTrait(String)은 모두 hasTrait(VillagerLike, Trait)로 모이므로 그 메서드 하나만 건드린다.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.Traits", remap = false)
public abstract class ColorBlindnessOpticsMixin {
    private static Method compatmod$getId;

    @Inject(
            method = "hasTrait(Lnet/conczin/mca/entity/VillagerLike;Lnet/conczin/mca/entity/ai/Traits$Trait;)Z",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 0
    )
    private void compatmod$ignoreColorBlindnessWithOptics(
            @Coerce Object villager,
            @Coerce Object trait,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (trait == null || !compatmod$isColorBlind(trait)) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && KiroshiOptics.installed(player) != null) {
            cir.setReturnValue(false);
        }
    }

    private static boolean compatmod$isColorBlind(Object trait) {
        try {
            if (compatmod$getId == null) {
                compatmod$getId = trait.getClass().getMethod("getId");
            }
            return String.valueOf(compatmod$getId.invoke(trait)).endsWith("color_blind");
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}
