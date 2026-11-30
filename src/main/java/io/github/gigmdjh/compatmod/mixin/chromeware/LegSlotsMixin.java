package io.github.gigmdjh.compatmod.mixin.chromeware;

import com.chromeware.cyberware.ImplantCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Increases Chromeware's leg cyberware sockets to two.
 * The sockets() override is needed because Chromeware reads the category's
 * configurable socket count at runtime, which can supersede the enum default.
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
    private static int compatmod$twoLegSocketsDefault(int sockets) {
        return 2;
    }

    @Inject(method = "sockets", at = @At("RETURN"), cancellable = true, remap = false)
    private void compatmod$twoLegSockets(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == ImplantCategory.LEGS) {
            cir.setReturnValue(2);
        }
    }
}
