package io.github.gigmdjh.compatmod.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 클라이언트 전용 성능 옵션.
 *
 * <p>Iris 그림자 패스는 GPU/CPU 부하를 줄일 수 있도록 선택적으로 생략한다.
 * 그림자 효과가 사라지는 시각적 변경이 있으므로 설정에서 다시 켤 수 있다.
 */
public final class CompatClientConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue DISABLE_IRIS_SHADOW_RENDERING;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("NeoForge Compat Mod 클라이언트 성능 옵션").push("performance");

        DISABLE_IRIS_SHADOW_RENDERING = builder
                .comment(
                        "true이면 Iris의 그림자 렌더링 패스를 생략합니다.",
                        "렌더링 부하를 줄일 수 있지만 셰이더 그림자는 표시되지 않습니다.",
                        "그림자를 다시 사용하려면 false로 변경하세요."
                )
                .define("disableIrisShadowRendering", true);

        builder.pop();
        SPEC = builder.build();
    }

    private CompatClientConfig() {
    }

    public static boolean disableIrisShadowRendering() {
        return DISABLE_IRIS_SHADOW_RENDERING.get();
    }
}
