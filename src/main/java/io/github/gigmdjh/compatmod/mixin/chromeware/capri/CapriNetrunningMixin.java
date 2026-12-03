package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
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

/** 카프리 칩: 사이버덱 RAM 무제한, 업로드 속도 대폭 감소(시간 1/4), 서버 쪽 사거리 4배(32 -> 128칸) */
@Pseudo
@Mixin(targets = "com.chromeware.netrunning.Netrunning", remap = false)
public abstract class CapriNetrunningMixin {
    private static final int UNLIMITED = 100_000;
    /** 클라이언트 화면은 RAM 칸을 최대치만큼 그리므로, 무제한 값을 그대로 넘기면 화면이 멈춘다. 표시용으로 작은 값만 준다. */
    private static final int CLIENT_DISPLAY = 60;

    private static boolean compatmod$client(Player player) {
        return player.level().isClientSide();
    }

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

    @ModifyReturnValue(method = "maximum", at = @At("RETURN"), remap = false)
    private static int compatmod$maxRam(int original, Player player) {
        return CapriState.has(player) ? (compatmod$client(player) ? CLIENT_DISPLAY : UNLIMITED) : original;
    }

    @ModifyReturnValue(method = "available", at = @At("RETURN"), remap = false)
    private static double compatmod$availableRam(double original, Player player) {
        return CapriState.has(player) ? (double) (compatmod$client(player) ? CLIENT_DISPLAY : UNLIMITED) : original;
    }

    /** RAM을 쓰지 않고 항상 성공한다. */
    @Inject(method = "spend", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatmod$freeSpend(Player player, double amount, CallbackInfoReturnable<Boolean> cir) {
        if (CapriState.has(player)) {
            cir.setReturnValue(true);
        }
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

    /**
     * 퀵핵의 인간성 소모를 대상의 강함에 비례시킨다: 대상 최대 체력 20이 1배 (0.25배 ~ 5배).
     * Netrunning.cast 안에서 Humanity.quickhack을 부르는 곳이 대상(인자 1번)을 알고 있다.
     */
    @WrapOperation(method = "cast",
            at = @At(value = "INVOKE",
                    target = "Lcom/chromeware/humanity/Humanity;quickhack(Lnet/minecraft/world/entity/player/Player;I)V"),
            remap = false, require = 0)
    private static void compatmod$strengthLoss(Player player, int ram, Operation<Void> original,
                                               @Local(argsOnly = true, index = 1) net.minecraft.world.entity.Entity target) {
        if (CapriState.has(player) && target instanceof net.minecraft.world.entity.LivingEntity living) {
            double factor = Math.max(0.25, Math.min(5.0, living.getMaxHealth() / 20.0));
            ram = (int) Math.round(ram * factor);
        }
        original.call(player, ram);
    }
}
