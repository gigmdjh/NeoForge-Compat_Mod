package io.github.gigmdjh.compatmod.mixin.cinecreate;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.gigmdjh.compatmod.compat.ChromewareBridge;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Cinematic Interactions: Create (서버): 핸드 크랭크 조작의 허기 소모 면제.
 *
 * <p>원본은 주손에 익스텐도 그립을 들고 있을 때만 크랭크 허기 소모를 건너뛴다.
 * 이식된 익스텐도 그립도 같은 조건으로 인정한다.
 */
@Pseudo
@Mixin(targets = "org.minechestplate.cinecreate.bridge.CrankMenu", remap = false)
public abstract class CrankMenuMixin {

    @ModifyExpressionValue(
            method = "clickMenuButton",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"),
            remap = false)
    private boolean compatmod$implantCountsAsGrip(boolean heldGrip,
                                                  @Local(argsOnly = true) Player player) {
        return heldGrip || ChromewareBridge.activeExtendoArms(player) > 0;
    }
}
