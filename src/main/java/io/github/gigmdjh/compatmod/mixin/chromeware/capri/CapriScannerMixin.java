package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import io.github.gigmdjh.compatmod.capri.CapriBonus;
import io.github.gigmdjh.compatmod.capri.CapriClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** 카프리 칩: 스캐너가 대상을 잡는 사거리를 4배(32 -> 128칸)로 넓힌다. 클라이언트 전용. */
@Pseudo
@Mixin(targets = "com.chromeware.client.netrunning.Scanner", remap = false)
public abstract class CapriScannerMixin {
    @ModifyConstant(method = {"aim", "aimDevice"}, constant = @Constant(doubleValue = 32.0), remap = false, require = 0)
    private static double compatmod$range(double original) {
        return CapriClient.localHasChip() ? original * CapriBonus.rangeFactor(CapriBonus.localLevel()) : original;
    }

    @ModifyConstant(method = "aimDevice", constant = @Constant(doubleValue = 1024.0), remap = false, require = 0)
    private static double compatmod$rangeSquared(double original) {
        return CapriClient.localHasChip() ? original * Math.pow(CapriBonus.rangeFactor(CapriBonus.localLevel()), 2) : original;
    }
}
