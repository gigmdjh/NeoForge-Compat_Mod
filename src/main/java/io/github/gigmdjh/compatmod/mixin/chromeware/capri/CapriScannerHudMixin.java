package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import com.chromeware.client.hud.HudElement;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.gigmdjh.compatmod.capri.CapriSetup;
import io.github.gigmdjh.compatmod.capri.CapriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 스캐너 HUD의 퀵핵 목록 바로 아래에 카프리 샤드 한 줄을 덧그린다. */
@Pseudo
@Mixin(targets = "com.chromeware.client.netrunning.ScannerHud", remap = false)
public abstract class CapriScannerHudMixin {
    @ModifyReturnValue(method = "programs", at = @At("RETURN"), remap = false)
    private static HudElement.Box compatmod$capriRow(HudElement.Box box, GuiGraphics graphics, float partial, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (preview || box == null || mc.player == null || !CapriState.has(mc.player)) {
            return box;
        }
        boolean selected = CapriScannerSelectMixin.compatmod$capriSelected;
        int x = box.x0();
        int y = box.y1() + 3;
        int w = Math.max(90, box.x1() - box.x0());
        graphics.fill(x - 1, y - 1, x + w + 1, y + 19, selected ? 0xFFFF7AD0 : 0xFFD0409A);
        graphics.fill(x, y, x + w, y + 18, 0xE01A0A14);
        graphics.renderItem(new ItemStack(CapriSetup.CAPRI_CHIP.get()), x + 1, y + 1);
        graphics.drawString(mc.font, Component.translatable("item.compatmod.capri_chip"), x + 22, y + 5,
                selected ? 0xFFFFFFFF : 0xFFFF8AD8, false);
        return box;
    }
}
