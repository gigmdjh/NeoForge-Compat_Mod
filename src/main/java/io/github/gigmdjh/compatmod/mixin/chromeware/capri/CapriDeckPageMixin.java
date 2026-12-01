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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * 사이버덱 탭에 카프리 칩을 다른 샤드처럼 보여준다.
 * <ul>
 *   <li>인벤토리에 칩이 있으면 오른쪽 샤드 목록의 맨 끝 항목으로 나온다. 마우스 휠로 스크롤해서 고르고, 좌클릭하면 장착한다.</li>
 *   <li>장착 중이면 왼쪽 프로그램 목록 맨 끝(프로그램 바로 다음 줄)에 나오고, 좌클릭하면 빼고, Shift+좌클릭하면 카프리와 대화창이 열린다.</li>
 * </ul>
 * 목록은 Chromeware가 그리므로, 스크롤 한계만 한 칸 늘리고 칩 줄은 우리가 위에 덧그린다.
 * 줄 시작 y=42, 줄 간격 23, 보이는 줄 8개는 Chromeware 값과 같다.
 */
@Pseudo
@Mixin(targets = "com.chromeware.client.netrunning.DeckPage", remap = false)
public abstract class CapriDeckPageMixin {
    private static final int LEFT = 30;
    private static final int RIGHT = 227;
    private static final int TOP = 42;
    private static final int ROW = 23;
    private static final int ROWS = 8;
    private static final int WIDTH = 170;
    private static final int HEIGHT = 16;

    @Shadow
    private static int scroll;

    @Shadow
    private static native List<?> shards(Player player);

    /** 0 = 표시 없음, 1 = 인벤토리 칩(꽂기), 2 = 장착 중(빼기) */
    private static int compatmod$mode(LocalPlayer player) {
        if (CapriState.has(player)) {
            return 2;
        }
        return CapriClient.hasChipItem(player) ? 1 : 0;
    }

    /** 칩 줄이 놓일 화면상 줄 번호 (0~7). 스크롤로 안 보이면 -1 */
    private static int compatmod$row(LocalPlayer player, int mode) {
        if (mode == 1) {
            int r = shards(player).size() - scroll;
            return r >= 0 && r < ROWS ? r : -1;
        }
        int programs = com.chromeware.netrunning.Netrunning.state(player).programs().size();
        return Math.min(programs, ROWS);
    }

    private static boolean compatmod$hit(double mx, double my, int x, int row) {
        int y = TOP + row * ROW;
        return mx >= x - 2 && mx <= x + WIDTH + 2 && my >= y - 3 && my <= y + HEIGHT + 3;
    }

    /** 스크롤 한계를 한 칸 늘려서 칩 줄까지 내려갈 수 있게 한다 */
    private static int compatmod$extend(int max) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && compatmod$mode(player) == 1 ? max + 1 : max;
    }

    @ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Ljava/lang/Math;clamp(JII)I"), index = 2, remap = false, require = 0)
    private static int compatmod$drawMax(int max) {
        return compatmod$extend(max);
    }

    @ModifyArg(method = "scroll", at = @At(value = "INVOKE", target = "Ljava/lang/Math;clamp(JII)I"), index = 2, remap = false, require = 0)
    private static int compatmod$scrollMax(int max) {
        return compatmod$extend(max);
    }

    @ModifyArg(method = "click", at = @At(value = "INVOKE", target = "Ljava/lang/Math;clamp(JII)I"), index = 2, remap = false, require = 0)
    private static int compatmod$clickMax(int max) {
        return compatmod$extend(max);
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
        int row = compatmod$row(player, mode);
        if (row < 0) {
            return original;
        }
        int x = mode == 2 ? LEFT : RIGHT;
        int y = TOP + row * ROW;
        boolean hover = compatmod$hit(mx, my, x, row);
        int border = hover ? 0xFFFF7AD0 : 0xFFD0409A;
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, border);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xE01A0A14);
        graphics.renderItem(new ItemStack(CapriSetup.CAPRI_CHIP.get()), x + 1, y);
        graphics.drawString(font, Component.translatable("item.compatmod.capri_chip"), x + 22, y + 4, 0xFFFF8AD8, false);
        Component tag = Component.translatable(mode == 2 ? "screen.compatmod.capri.installed" : "screen.compatmod.capri.insert");
        graphics.drawString(font, tag, x + WIDTH - 4 - font.width(tag), y + 4, 0xFFE8E8E8, false);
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
        if (mode == 0) {
            return;
        }
        int row = compatmod$row(player, mode);
        if (row >= 0 && compatmod$hit(mx, my, mode == 2 ? LEFT : RIGHT, row)) {
            if (mode == 2 && net.minecraft.client.gui.screens.Screen.hasShiftDown()) {
                io.github.gigmdjh.compatmod.capri.CapriChatScreen.open();
            } else {
                PacketDistributor.sendToServer(new CapriRequest(mode == 1));
            }
            cir.setReturnValue(true);
        }
    }
}
