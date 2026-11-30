package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import com.chromeware.netrunning.HackFx;
import com.chromeware.netrunning.Quickhack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.gigmdjh.compatmod.capri.CapriState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 카프리 칩을 꽂은 플레이어가 쓴 퀵핵의 전기/번개 이펙트를 분홍색으로 바꾼다. 클라이언트 전용. */
@Pseudo
@Mixin(targets = "com.chromeware.client.netrunning.HackFxClient", remap = false)
public abstract class CapriHackFxMixin {
    private static final int PINK = 0xFF3FB8;

    @WrapOperation(method = "receive",
            at = @At(value = "INVOKE",
                    target = "Lcom/chromeware/netrunning/HackFx;color(Lcom/chromeware/netrunning/Quickhack;)I"),
            remap = false, require = 0)
    private static int compatmod$pinkColor(Quickhack hack, Operation<Integer> original,
                                           @Local(argsOnly = true) HackFx.Fx fx) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            Entity caster = level.getEntity(fx.from());
            if (caster instanceof Player player && CapriState.has(player)) {
                return PINK;
            }
        }
        return original.call(hack);
    }
}
