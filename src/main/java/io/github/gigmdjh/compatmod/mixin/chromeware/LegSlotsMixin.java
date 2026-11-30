package io.github.gigmdjh.compatmod.mixin.chromeware;

import com.chromeware.cyberware.ImplantCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Increases Chromeware's leg cyberware sockets from one to two.
 * Only the LEGS enum entry is changed; other categories keep their defaults.
 */
@Pseudo
@Mixin(targets = "com.chromeware.cyberware.ImplantCategory", remap = false)
public abstract class LegSlotsMixin {
    @ModifyArg(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/chromeware/cyberware/ImplantCategory;<init>(Ljava/lang/String;IILjava/lang/String;I)V",
                    ordinal = 5
            ),
            index = 4,
            remap = false
    )
    private static int compatmod$twoLegSockets(int sockets) {
        return 2;
    }
}
