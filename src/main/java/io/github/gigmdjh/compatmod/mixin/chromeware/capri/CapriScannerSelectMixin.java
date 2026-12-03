package io.github.gigmdjh.compatmod.mixin.chromeware.capri;

import com.chromeware.netrunning.Quickhack;
import io.github.gigmdjh.compatmod.capri.CapriChatScreen;
import io.github.gigmdjh.compatmod.capri.CapriClient;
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

    @Shadow
    private static native void sound(net.minecraft.sounds.SoundEvent event, float pitch, float volume);

    /** Chromeware가 프로그램을 스크롤할 때 내는 소리와 같다 (Create의 SCROLL_VALUE, 목록 끝으로 갈수록 음이 높아진다). */
    private static void compatmod$scrollSound(int index, int count) {
        try {
            float pitch = 1.15f + 0.35f * index / Math.max(1, count - 1);
            sound(com.simibubi.create.AllSoundEvents.SCROLL_VALUE.getMainEvent(), pitch, 0.25f);
        } catch (RuntimeException | LinkageError ignored) {
        }
    }

    @Inject(method = "scroll", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatmod$scroll(InputEvent.MouseScrollingEvent event, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || mc.screen != null || mc.player == null || event.getScrollDeltaY() == 0) {
            return;
        }
        if (!CapriState.has(mc.player)) {
            CapriClient.scannerSelected = false;
            return;
        }
        int dir = -(int) Math.signum(event.getScrollDeltaY()); // 휠을 내리면 +1 (원래 동작과 같다)
        int n = programs().size();
        if (CapriClient.scannerSelected) {
            event.setCanceled(true);
            if (dir < 0) {
                CapriClient.scannerSelected = false;
                compatmod$scrollSound(Math.max(0, n - 1), n + 1);
            }
            ci.cancel();
        } else if (dir > 0 && (n == 0 || selectedIndex() == n - 1)) {
            event.setCanceled(true);
            CapriClient.scannerSelected = true;
            compatmod$scrollSound(n, n + 1);
            ci.cancel();
        }
    }

    /** 카프리 샤드가 선택된 채로 좌클릭하면 퀵핵 업로드 대신 대화창을 연다. */
    @Inject(method = "upload", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatmod$talk(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (CapriClient.scannerSelected && CapriState.has(mc.player)) {
            CapriChatScreen.open();
            ci.cancel();
        }
    }

    @Inject(method = {"toggle", "close"}, at = @At("HEAD"), remap = false)
    private static void compatmod$reset(CallbackInfo ci) {
        CapriClient.scannerSelected = false;
    }
}
