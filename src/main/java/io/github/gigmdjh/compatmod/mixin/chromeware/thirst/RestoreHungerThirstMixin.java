package io.github.gigmdjh.compatmod.mixin.chromeware.thirst;

import io.github.gigmdjh.compatmod.compat.ThirstSync;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chromeware의 허기 회복 효과가 수분도 같은 비율로 회복하게 한다. */
@Pseudo
@Mixin(targets = "com.chromeware.cyberware.ImplantEffects", remap = false)
public abstract class RestoreHungerThirstMixin {
    @Inject(method = "restoreHunger", at = @At("TAIL"), remap = false, require = 0)
    private static void compatmod$restoreThirst(Player player, float fraction, CallbackInfo ci) {
        ThirstSync.mirrorRestore(player, fraction);
    }
}
