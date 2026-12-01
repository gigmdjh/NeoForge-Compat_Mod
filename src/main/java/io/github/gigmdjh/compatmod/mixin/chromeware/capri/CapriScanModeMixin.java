package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import io.github.gigmdjh.compatmod.capri.CapriBonus;
import io.github.gigmdjh.compatmod.capri.CapriClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** 카프리 칩: 스캔 모드 조준 사거리를 4배로 넓힌다. 클라이언트 전용. */
@Pseudo
@Mixin(targets = "com.chromeware.client.netrunning.ScanMode", remap = false)
public abstract class CapriScanModeMixin {
    @ModifyConstant(method = "aim", constant = @Constant(doubleValue = 32.0), remap = false, require = 0)
    private static double compatmod$range(double original) {
        return CapriClient.localHasChip() ? original * CapriBonus.rangeFactor(CapriBonus.localLevel()) : original;
    }
}
