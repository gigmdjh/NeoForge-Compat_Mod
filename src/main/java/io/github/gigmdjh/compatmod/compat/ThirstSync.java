package io.github.gigmdjh.compatmod.compat;

import com.chromeware.cyberware.ImplantEffects;
import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 허기에 관여하는 Chromeware 사이버웨어가 Legendary Survival Overhaul 목마름에도 똑같이 관여하게 한다.
 * <ul>
 *   <li>소모 배율: 밀도 골수, 클러치 패딩, 아이소메트릭 안정기, 유니버설 부스터, 제타테크 광폭화 등
 *       ({@code ImplantEffects.allExhaustion})을 목마름의 자연 소모에도 곱한다.</li>
 *   <li>행동 비용: 점프, 펀치, 사마귀 칼날, 모노와이어, 총 발사로 드는 허기 소모를 목마름에도 부과한다.</li>
 *   <li>회복: 허기를 회복하는 효과(아드레날린 부스터, 피드백 회로 등)가 수분도 같은 비율로 회복한다.</li>
 * </ul>
 * 서버에서만 동작한다.
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID)
public final class ThirstSync {
    /** 플레이어별로 우리가 마지막에 본 목마름 소모량 */
    private static final Map<UUID, Float> LAST = new HashMap<>();
    /** 회복 비율의 소수점 누적 */
    private static final Map<UUID, Float> HYDRATION_FRACTION = new HashMap<>();
    private static Boolean available;

    private ThirstSync() {
    }

    private static boolean available() {
        if (available == null) {
            ModList mods = ModList.get();
            available = mods != null && mods.isLoaded("chromeware") && mods.isLoaded("legendarysurvivaloverhaul");
        }
        return available;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!available() || !(event.getEntity() instanceof ServerPlayer player) || !ThirstBridge.usable(player)) {
            return;
        }
        float multiplier;
        float current;
        try {
            multiplier = ImplantEffects.allExhaustion(player, 1.0f);
            current = ThirstBridge.getExhaustion(player);
        } catch (Throwable t) {
            return;
        }
        Float previous = LAST.get(player.getUUID());
        if (previous != null && multiplier != 1.0f) {
            float delta = current - previous;
            // 4를 넘으면 임계값 소모(-4)가 섞인 틱이라 건너뛴다
            if (delta > 0f && delta <= 4.0f) {
                current = previous + delta * multiplier;
                ThirstBridge.setExhaustion(player, current);
            }
        }
        LAST.put(player.getUUID(), current);
    }

    /** Chromeware가 {@code causeFoodExhaustion(amount)}를 부른 뒤 목마름에도 같은 비용을 부과한다. */
    public static void mirrorCost(Player player, float amount) {
        if (!available() || amount <= 0f || !ThirstBridge.usable(player)) {
            return;
        }
        try {
            float scaled = ImplantEffects.allExhaustion(player, amount);
            float current = ThirstBridge.getExhaustion(player);
            ThirstBridge.setExhaustion(player, current + scaled);
            LAST.put(player.getUUID(), current + scaled); // 틱 감시에서 다시 배율이 곱해지지 않게 기준값을 올려둔다
        } catch (Throwable ignored) {
        }
    }

    /** Chromeware {@code restoreHunger(player, fraction)} 뒤에 수분을 같은 비율로 회복한다. */
    public static void mirrorRestore(Player player, float fraction) {
        if (!available() || fraction <= 0f || !ThirstBridge.usable(player)) {
            return;
        }
        UUID id = player.getUUID();
        float amount = HYDRATION_FRACTION.getOrDefault(id, 0f) + 20.0f * fraction;
        int whole = (int) amount;
        HYDRATION_FRACTION.put(id, amount - whole);
        if (whole > 0) {
            ThirstBridge.addHydration(player, whole);
        }
        float current = ThirstBridge.getExhaustion(player);
        float reduced = Math.max(0f, current - 4.0f * fraction);
        ThirstBridge.setExhaustion(player, reduced);
        LAST.put(id, reduced);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        LAST.remove(id);
        HYDRATION_FRACTION.remove(id);
    }
}
