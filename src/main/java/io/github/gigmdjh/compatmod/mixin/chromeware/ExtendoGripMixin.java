package io.github.gigmdjh.compatmod.mixin.chromeware;

import com.chromeware.body.BodyPart;
import com.chromeware.body.LimbAttachments;
import com.chromeware.body.LimbState;
import com.chromeware.config.ImplantSettings;
import com.chromeware.cyberware.ArmControls;
import com.chromeware.cyberware.ArmImplants;
import com.chromeware.extendo.ExtendoGrip;
import com.chromeware.netrunning.Netrunning;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chromeware: 왼팔에 이식된 익스텐도 그립도 작동하게 한다.
 *
 * <p>원본 {@code active(player, arm)}와 {@code reach(player)}는 RIGHT만 검사한다.
 * 왼팔 쪽도 같은 조건으로 판정하도록 보강한다.
 */
@Pseudo
@Mixin(targets = "com.chromeware.extendo.ExtendoGrip", remap = false)
public abstract class ExtendoGripMixin {

    /** 원본이 RIGHT에서만 true를 주던 {@code active}를 LEFT에도 같은 조건으로 적용 */
    @Inject(method = "active", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatmod$activeLeft(Player player, HumanoidArm arm,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (arm != HumanoidArm.LEFT) {
            return;
        }
        cir.setReturnValue(leftActive(player));
    }

    /** 오른팔이 작동하지 않을 때, 왼팔이 작동하면 같은 도달 거리를 부여 */
    @Inject(method = "reach", at = @At("RETURN"), cancellable = true, remap = false)
    private static void compatmod$reachLeft(Player player, CallbackInfoReturnable<Double> cir) {
        if (cir.getReturnValueD() > 0.0D) {
            return;
        }
        if (leftActive(player) && !ArmControls.anyDeployed(player)) {
            cir.setReturnValue(ImplantSettings.stat("extendo_grip", "reach", 3.0D));
        }
    }

    private static boolean leftActive(Player player) {
        LimbState state = LimbAttachments.get(player);
        return ExtendoGrip.installed(player, HumanoidArm.LEFT)
                && !state.isMissing(BodyPart.BODY)
                && !state.isMissing(ArmImplants.part(HumanoidArm.LEFT))
                && !state.isMissing(ArmImplants.handPart(HumanoidArm.LEFT))
                && (Netrunning.flags(player) & 4) == 0;
    }
}
