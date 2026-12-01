package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import com.chromeware.netrunning.Quickhack;
import io.github.gigmdjh.compatmod.capri.CapriChatScreen;
import io.github.gigmdjh.compatmod.capri.CapriState;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * X로 사이버덱(스캐너)을 켰을 때 퀵핵 목록 맨 끝에 카프리 샤드를 넣는다.
 * 휠로 맨 끝까지 내려 카프리 샤드를 고르고 좌클릭하면 카프리와 대화창이 열린다. 칩을 꽂았을 때만 나온다.
 */
@Pseudo
@Mixin(targets = "com.chromeware.client.netrunning.Scanner", remap = false)
public abstract class CapriScannerSelectMixin {
    @Shadow
    private static boolean active;

    @Shadow
    public static native List<Quickhack> programs();

    @Shadow
    public static native int selectedIndex();

    /** 카프리 샤드가 선택된 상태인지 (HUD 쪽 믹스인도 읽는다) */
    public static boolean compatmod$capriSelected;

    @Inject(method = "scroll", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatmod$scroll(InputEvent.MouseScrollingEvent event, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || mc.screen != null || mc.player == null || event.getScrollDeltaY() == 0) {
            return;
        }
        if (!CapriState.has(mc.player)) {
            compatmod$capriSelected = false;
            return;
        }
        int dir = -(int) Math.signum(event.getScrollDeltaY()); // 휠을 내리면 +1 (원래 동작과 같다)
        int n = programs().size();
        if (compatmod$capriSelected) {
            event.setCanceled(true);
            if (dir < 0) {
                compatmod$capriSelected = false;
            }
            ci.cancel();
        } else if (dir > 0 && (n == 0 || selectedIndex() == n - 1)) {
            event.setCanceled(true);
            compatmod$capriSelected = true;
            ci.cancel();
        }
    }

    /** 카프리 샤드가 선택된 채로 좌클릭하면 퀵핵 업로드 대신 대화창을 연다. */
    @Inject(method = "upload", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatmod$talk(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (compatmod$capriSelected && CapriState.has(mc.player)) {
            CapriChatScreen.open();
            ci.cancel();
        }
    }

    @Inject(method = {"toggle", "close"}, at = @At("HEAD"), remap = false)
    private static void compatmod$reset(CallbackInfo ci) {
        compatmod$capriSelected = false;
    }
}
