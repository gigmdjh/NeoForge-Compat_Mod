package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.chromeware.netrunning.Quickhack;
import io.github.gigmdjh.compatmod.capri.CapriBonus;
import io.github.gigmdjh.compatmod.capri.CapriState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 카프리 칩: 사이버덱 RAM 넉넉(상대가 강할수록 소모 증가), 업로드 속도 대폭 감소(시간 1/4), 서버 쪽 사거리 4배(32 -> 128칸) */
@Pseudo
@Mixin(targets = "com.chromeware.netrunning.Netrunning", remap = false)
public abstract class CapriNetrunningMixin {
    /** 클라이언트 화면은 RAM 칸을 최대치만큼 그리므로 너무 큰 값은 줄 수 없다. */
    private static final int CAPRI_RAM = 60;

    /** 칩이 프로그램 슬롯 하나를 차지하므로, 칩을 꽂은 동안은 프로그램을 슬롯-1개까지만 설치할 수 있다. */
    @Inject(method = "installProgram", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatmod$chipTakesSlot(Player player, net.minecraft.world.item.ItemStack stack,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (CapriState.has(player)
                && com.chromeware.netrunning.Netrunning.state(player).programs().size() >= com.chromeware.netrunning.DeckState.SLOTS - 1) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.compatmod.capri.no_slot"), true);
            cir.setReturnValue(false);
        }
    }

    /** 카프리 칩의 RAM 용량. 평소보다 넉넉하지만 무제한은 아니다 (소모량은 상대가 강할수록 커진다). */
    @ModifyReturnValue(method = "maximum", at = @At("RETURN"), remap = false)
    private static int compatmod$maxRam(int original, Player player) {
        return CapriState.has(player) ? Math.max(original, CAPRI_RAM) : original;
    }

    /**
     * 퀵핵 RAM 소모량을 대상의 강함(최대 체력)에 비례해 키운다. 1.0배(약한 대상) ~ 4배.
     * 플레이어/대상은 cast의 인자(정적 메서드 0, 1번)에서 받는다.
     */
    @ModifyExpressionValue(method = "cast",
            at = @At(value = "INVOKE",
                    target = "Lcom/chromeware/netrunning/Netrunning;cost(ILnet/minecraft/world/entity/Entity;Lcom/chromeware/netrunning/Quickhack;)I"),
            remap = false, require = 0)
    private static int compatmod$strengthCost(int original,
                                              @Local(argsOnly = true, index = 0) Player player,
                                              @Local(argsOnly = true, index = 1) net.minecraft.world.entity.Entity target) {
        if (!CapriState.has(player) || !(target instanceof net.minecraft.world.entity.LivingEntity living)) {
            return original;
        }
        double factor = Math.min(4.0, 1.0 + living.getMaxHealth() / 40.0);
        return (int) Math.ceil(original * factor);
    }

    @ModifyReturnValue(method = "uploadTicks", at = @At("RETURN"), remap = false)
    private static int compatmod$fastUpload(int original, Player player, Quickhack hack) {
        return CapriState.has(player) ? Math.max(1, (int) (original / CapriBonus.uploadDivisor(CapriBonus.level(player)))) : original;
    }

    /** 서버의 사거리 검사(거리 제곱 1024 = 32칸)를 128칸(16384)으로 넓힌다. */
    @ModifyExpressionValue(method = "targetAllowed",
            at = @At(value = "CONSTANT", args = "doubleValue=1024.0"), remap = false)
    private static double compatmod$range(double original, @Local(argsOnly = true) Player player) {
        if (!CapriState.has(player)) {
            return original;
        }
        double f = CapriBonus.rangeFactor(CapriBonus.level(player));
        return original * f * f;
    }
}
