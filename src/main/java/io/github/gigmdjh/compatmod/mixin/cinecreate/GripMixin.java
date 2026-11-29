package io.github.gigmdjh.compatmod.mixin.cinecreate;

import io.github.gigmdjh.compatmod.compat.ChromewareBridge;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cinematic Interactions: Create: 이식된 익스텐도 그립을 손에 든 것과 같게 취급한다.
 *
 * <p>{@code Grip.held(player)}는 주손/보조손에 든 익스텐도 그립 수(0~2)를 돌려주고,
 * 기계식 조합기(3x3 초과 벽), 멀리 있는 기계 조작, 도달 거리 판정이 모두 이 값을 쓴다.
 * 이식된 팔 수를 더해 최대 2로 맞춘다.
 */
@Pseudo
@Mixin(targets = "org.minechestplate.cinecreate.client.scene.Grip", remap = false)
public abstract class GripMixin {

    @Inject(method = "held(Lnet/minecraft/world/entity/player/Player;)I",
            at = @At("RETURN"), cancellable = true, remap = false)
    private static void compatmod$countImplants(Player player, CallbackInfoReturnable<Integer> cir) {
        if (player == null) {
            return;
        }
        int implants = ChromewareBridge.activeExtendoArms(player);
        if (implants > 0) {
            cir.setReturnValue(Math.min(2, cir.getReturnValueI() + implants));
        }
    }
}
