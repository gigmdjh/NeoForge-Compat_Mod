package io.github.gigmdjh.compatmod.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 클라이언트 전용 성능 옵션.
 *
 * <p>Iris 그림자 렌더링 거리에 상한을 적용해 먼 거리의 그림자 작업량을 제한한다.
 * 그림자 자체를 끄지 않고 주변의 그림자는 유지한다.
 */
public final class CompatClientConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.IntValue MAX_IRIS_SHADOW_DISTANCE_CHUNKS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("NeoForge Compat Mod 클라이언트 성능 옵션").push("performance");

        MAX_IRIS_SHADOW_DISTANCE_CHUNKS = builder
                .comment(
                        "Iris 그림자 렌더링 거리의 최대값(청크 단위)입니다.",
                        "기본값 16은 먼 거리의 그림자 처리 비용을 줄이면서 가까운 그림자를 유지합니다.",
                        "0으로 설정하면 그림자 렌더링이 비활성화될 수 있습니다.",
                        "더 긴 그림자가 필요하면 값을 높이거나 32로 설정하세요."
                )
                .defineInRange("maxIrisShadowDistanceChunks", 16, 0, 128);

        builder.pop();
        SPEC = builder.build();
    }

    private CompatClientConfig() {
    }

    public static int maxIrisShadowDistanceChunks() {
        return MAX_IRIS_SHADOW_DISTANCE_CHUNKS.get();
    }
}
