package io.github.gigmdjh.compatmod.compat;

import com.chromeware.extendo.ExtendoGrip;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * Chromeware 클래스를 직접 참조하는 헬퍼.
 * Chromeware가 설치된 경우에만 호출되도록 믹스인 플러그인이 보장한다.
 */
public final class ChromewareBridge {
    private ChromewareBridge() {
    }

    /** 이식되어 작동 중인 익스텐도 그립 팔의 개수 (0~2) */
    public static int activeExtendoArms(Player player) {
        int count = 0;
        if (ExtendoGrip.active(player, HumanoidArm.RIGHT)) {
            count++;
        }
        if (ExtendoGrip.active(player, HumanoidArm.LEFT)) {
            count++;
        }
        return count;
    }
}
