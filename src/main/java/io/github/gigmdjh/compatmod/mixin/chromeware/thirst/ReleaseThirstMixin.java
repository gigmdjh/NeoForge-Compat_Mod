package io.github.gigmdjh.compatmod.mixin.chromeware.thirst;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.gigmdjh.compatmod.compat.ThirstSync;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 모노와이어 해제 사용 시 드는 허기 소모를 목마름에도 부과한다. */
@Pseudo
@Mixin(targets = "com.chromeware.monowire.MonowireCombat", remap = false)
public abstract class ReleaseThirstMixin {
    @WrapOperation(method = "release",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"),
            remap = false, require = 0)
    private static void compatmod$mirrorThirst(Player player, float amount, Operation<Void> original) {
        original.call(player, amount);
        ThirstSync.mirrorCost(player, amount);
    }
}
