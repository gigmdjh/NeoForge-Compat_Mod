package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.gigmdjh.compatmod.capri.CapriState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 카프리 칩: 인간성 15% 영구 손실(칩을 빼면 돌아옴), 퀵핵으로 인한 인간성 소모 3배, 자연 회복 속도 3배 */
@Pseudo
@Mixin(targets = "com.chromeware.humanity.Humanity", remap = false)
public abstract class CapriHumanityMixin {
    private static final double PERMANENT_LOSS = 15.0;
    private static final int QUICKHACK_FACTOR = 3;
    /** 칩을 꽂는 동안 인간성(스트레인) 자연 회복 속도 배율 */
    private static final double RECOVERY_FACTOR = 3.0;

    @ModifyReturnValue(method = "chrome", at = @At("RETURN"), remap = false)
    private static double compatmod$permanentLoss(double original, Player player) {
        return CapriState.has(player) ? original + PERMANENT_LOSS : original;
    }

    @ModifyReturnValue(method = "strainDecayPerTick", at = @At("RETURN"), remap = false)
    private static double compatmod$fasterRecovery(double original, Player player) {
        return CapriState.has(player) ? original * RECOVERY_FACTOR : original;
    }

    @WrapMethod(method = "quickhack", remap = false)
    private static void compatmod$moreLoss(Player player, int ram, Operation<Void> original) {
        original.call(player, CapriState.has(player) ? ram * QUICKHACK_FACTOR : ram);
    }
}
