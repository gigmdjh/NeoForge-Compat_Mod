package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import com.chromeware.client.cyberware.PonderUi;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.gigmdjh.compatmod.capri.CapriClient;
import io.github.gigmdjh.compatmod.capri.CapriRequest;
import io.github.gigmdjh.compatmod.capri.CapriSetup;
import io.github.gigmdjh.compatmod.capri.CapriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * 사이버덱 탭에 카프리 칩을 샤드로 보여준다.
 * <ul>
 *   <li>인벤토리에 칩이 있으면 오른쪽 샤드 열 맨 아래에 칩이 나오고, 누르면 장착한다.</li>
 *   <li>장착 중이면 왼쪽 프로그램 열 맨 아래에 칩이 나오고, 누르면 뺀다.</li>
 * </ul>
 * 줄 위치는 Chromeware 목록(8줄, 줄 간격 23) 바로 아래 한 줄이다.
 * 화면 모양을 직접 확인하지 못해서 위치({@link #ROW_Y})는 필요하면 조정해야 한다.
 */
@Pseudo
@Mixin(targets = "com.chromeware.client.netrunning.DeckPage", remap = false)
public abstract class CapriDeckPageMixin {
    private static final int LEFT = 30;
    private static final int RIGHT = 227;
    private static final int ROW_Y = 42 + 8 * 23;
    private static final int WIDTH = 170;
    private static final int HEIGHT = 16;

    private static boolean compatmod$hit(double mx, double my, int x) {
        return mx >= x - 2 && mx <= x + WIDTH + 2 && my >= ROW_Y - 2 && my <= ROW_Y + 18;
    }

    /** 0 = 표시 없음, 1 = 인벤토리 칩(꽂기), 2 = 장착 중(빼기) */
    private static int compatmod$mode(LocalPlayer player) {
        if (CapriState.has(player)) {
            return 2;
        }
        return CapriClient.hasChipItem(player) ? 1 : 0;
    }

    @ModifyReturnValue(method = "draw", at = @At("RETURN"), remap = false)
    private static List<Component> compatmod$drawCapri(List<Component> original, GuiGraphics graphics, Font font,
                                                       PonderUi ui, double mx, double my) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return original;
        }
        int mode = compatmod$mode(player);
        if (mode == 0) {
            return original;
        }
        int x = mode == 2 ? LEFT : RIGHT;
        boolean hover = compatmod$hit(mx, my, x);
        int border = hover ? 0xFFFF7AD0 : 0xFFD0409A;
        graphics.fill(x - 1, ROW_Y - 1, x + WIDTH + 1, ROW_Y + HEIGHT + 1, border);
        graphics.fill(x, ROW_Y, x + WIDTH, ROW_Y + HEIGHT, 0xE01A0A14);
        graphics.renderItem(new ItemStack(CapriSetup.CAPRI_CHIP.get()), x + 1, ROW_Y);
        graphics.drawString(font, Component.translatable("item.compatmod.capri_chip"), x + 22, ROW_Y + 4, 0xFFFF8AD8, false);
        Component tag = Component.translatable(mode == 2 ? "screen.compatmod.capri.installed" : "screen.compatmod.capri.insert");
        graphics.drawString(font, tag, x + WIDTH - 4 - font.width(tag), ROW_Y + 4, 0xFFE8E8E8, false);
        if (!hover) {
            return original;
        }
        List<Component> tooltip = new ArrayList<>(original);
        tooltip.add(Component.translatable("item.compatmod.capri_chip"));
        tooltip.add(Component.translatable(mode == 2 ? "screen.compatmod.capri.hint_remove" : "screen.compatmod.capri.hint_insert"));
        return tooltip;
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatmod$clickCapri(PonderUi ui, double mx, double my, CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        int mode = compatmod$mode(player);
        if (mode != 0 && compatmod$hit(mx, my, mode == 2 ? LEFT : RIGHT)) {
            PacketDistributor.sendToServer(new CapriRequest(mode == 1));
            cir.setReturnValue(true);
        }
    }
}
