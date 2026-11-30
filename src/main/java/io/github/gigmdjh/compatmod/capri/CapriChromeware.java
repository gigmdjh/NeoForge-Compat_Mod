package io.github.gigmdjh.compatmod.capri;

import com.chromeware.cyberware.CyberwareCapacity;
import com.chromeware.netrunning.Netrunning;
import net.minecraft.server.level.ServerPlayer;

/** 칩을 꽂을 수 있는지 판단하는 Chromeware 의존 코드. Chromeware가 있을 때만 호출된다. */
public final class CapriChromeware {
    /** 칩이 요구하는 최대 사이버웨어 용량 */
    public static final int REQUIRED_CAPACITY = 170;

    private CapriChromeware() {
    }

    public static boolean hasDeck(ServerPlayer player) {
        return Netrunning.installed(player);
    }

    public static boolean enoughCapacity(ServerPlayer player) {
        return CyberwareCapacity.limit(player) >= REQUIRED_CAPACITY;
    }
}
