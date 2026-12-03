package io.github.gigmdjh.compatmod.mixin.chromeware;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Chromeware: 생물을 죽였을 때의 인간성 감소는 친화적 생물(동물, 주민 등)에만 적용하고,
 * 적대적 몹(Enemy, 또는 플레이어를 노리는 몹)을 죽였을 때는 감소하지 않게 한다.
 * Humanity.died의 마지막 strain 호출(KILL_PERSON / KILL_CREATURE)만 대상이다.
 * 앞의 세 호출(애완동물 사망 등)은 건드리지 않는다.
 */
@Pseudo
@Mixin(targets = "com.chromeware.humanity.Humanity", remap = false)
public abstract class HostileKillHumanityMixin {
    @WrapOperation(method = "died",
            at = @At(value = "INVOKE",
                    target = "Lcom/chromeware/humanity/Humanity;strain(Lnet/minecraft/world/entity/player/Player;D)V",
                    ordinal = 3),
            remap = false, require = 0)
    private static void compatmod$noLossForHostile(Player killer, double amount, Operation<Void> original,
                                                   @Local(argsOnly = true) LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        boolean hostile = victim instanceof Enemy
                || (victim instanceof Mob mob && mob.getTarget() instanceof Player);
        if (!hostile) {
            original.call(killer, amount);
        }
    }
}
