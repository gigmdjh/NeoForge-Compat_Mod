package io.github.gigmdjh.compatmod.capri;

import com.chromeware.client.netrunning.Scanner;
import com.chromeware.netrunning.HackFx;
import com.chromeware.netrunning.Quickhack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

/** 사이버덱 스캔 모드에서 Chromeware의 분홍색 전기 이펙트를 재사용한다. */
final class CapriDeckFx {
    private CapriDeckFx() {
    }

    static boolean deckActive() {
        return Scanner.active();
    }

    /** Chromeware의 전기 렌더러에 로컬 이펙트를 전달한다. 바닐라 파티클은 별도로 생성하지 않는다. */
    static void spawn(Minecraft mc, LocalPlayer player) {
        ClientLevel level = mc.level;
        if (level == null || level.random.nextFloat() > 0.5f) {
            return;
        }

        try {
            HackFx.receiver.accept(new HackFx.Fx(
                    HackFx.LAND,
                    Quickhack.SHORT_CIRCUIT.ordinal(),
                    player.getId(),
                    player.getId(),
                    12));
        } catch (RuntimeException | LinkageError ignored) {
            // Chromeware의 이펙트 렌더러가 준비되지 않은 경우 시각 효과만 생략한다.
        }
    }
}
