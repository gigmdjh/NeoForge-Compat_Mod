package io.github.gigmdjh.compatmod.capri;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * 카프리와의 호감도(0~100)가 높을수록 칩 성능이 올라간다. 호감도 0 이하는 기본 성능, 100이 최대.
 * 모든 배율은 {@link #level(Player)} (0.0 ~ 1.0)에 선형으로 붙는다.
 */
public final class CapriBonus {
    private CapriBonus() {
    }

    /** 호감도를 0.0 ~ 1.0으로 환산 */
    public static double level(Player player) {
        return Math.max(0, Math.min(100, CapriState.hearts(player))) / 100.0;
    }

    /** 내 화면(클라이언트)의 호감도 */
    public static double localLevel() {
        return level(Minecraft.getInstance().player);
    }

    /** 사거리 배율: 4배 -> 최대 8배 */
    public static double rangeFactor(double level) {
        return 4.0 + 4.0 * level;
    }

    /** 업로드 시간 나누는 값: 1/4 -> 최대 1/8 */
    public static double uploadDivisor(double level) {
        return 4.0 + 4.0 * level;
    }

    /** 인간성 자연 회복 배율: 3배 -> 최대 5배 */
    public static double recoveryFactor(double level) {
        return 3.0 + 2.0 * level;
    }

    /** 퀵핵 인간성 소모 배율: 3배 -> 최소 1배 (호감도가 높을수록 부담이 줄어든다) */
    public static double humanityCostFactor(double level) {
        return 3.0 - 2.0 * level;
    }

    /** 칩을 꽂는 동안의 영구 인간성 손실(%): 15 -> 최소 5 */
    public static double permanentLoss(double level) {
        return 15.0 - 10.0 * level;
    }

    /** 근접 반격 고정 피해: 6 -> 최대 12 */
    public static float counterDamage(double level) {
        return (float) (6.0 + 6.0 * level);
    }

    /** 근접 반격 쿨타임(틱): 60 -> 최소 30 */
    public static int counterCooldown(double level) {
        return (int) Math.round(60.0 - 30.0 * level);
    }
}
