package io.github.gigmdjh.compatmod.client;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;

/**
 * Let It Walk로 조종하는 동안 Chromeware의 다음 키를 막는다.
 * <ul>
 *   <li>팔 하드웨어 펼치기/접기(R): Let It Walk 잡기(R)와 같은 키</li>
 *   <li>사이버웨어 메뉴(B): Let It Walk 상승(B)과 같은 키</li>
 * </ul>
 *
 * <p>운영체제(X)는 일부러 막지 않는다. 조종 중에도 사용할 수 있어야 한다.
 *
 * <p>Chromeware는 {@code ClientTickEvent.Post}에서 키를 읽으므로, 같은 틱의 {@code Pre}에서
 * 조종 중일 때 클릭을 비우고 눌림 상태를 해제하면 Chromeware는 키를 못 받는다.
 * 두 모드 모두 리플렉션으로만 접근해서, 어느 쪽이 없거나 버전이 달라도 아무 일도 하지 않는다.
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID, value = Dist.CLIENT)
public final class PilotKeyGuard {
    private static final String CHROMEWARE = "chromeware";
    private static final String LET_IT_WALK = "let_it_walk";

    private static boolean resolved;
    private static MethodHandle pilotActive; // () -> boolean
    private static KeyMapping monowire;      // Chromeware: 팔 하드웨어 (R)
    private static KeyMapping cyberwareMenu; // Chromeware: 사이버웨어 메뉴 (B)

    private PilotKeyGuard() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        if (!resolved) {
            resolve();
        }
        if (pilotActive == null || (monowire == null && cyberwareMenu == null)) {
            return;
        }
        boolean piloting;
        try {
            piloting = (boolean) pilotActive.invokeExact();
        } catch (Throwable t) {
            CompatMod.LOGGER.warn("[{}] Let It Walk 조종 상태를 읽지 못해 키 보호를 끕니다", CompatMod.MOD_ID, t);
            pilotActive = null;
            return;
        }
        if (piloting) {
            swallow(monowire);
            swallow(cyberwareMenu);
        }
    }

    private static void swallow(KeyMapping key) {
        if (key == null) {
            return;
        }
        while (key.consumeClick()) {
            // 쌓인 클릭을 모두 비운다
        }
        key.setDown(false);
    }

    /** 두 모드의 클래스와 키 설정을 찾는다. 키가 아직 등록 전이면 다음 틱에 다시 시도한다. */
    private static void resolve() {
        ModList mods = ModList.get();
        if (mods == null) {
            return;
        }
        if (!mods.isLoaded(CHROMEWARE) || !mods.isLoaded(LET_IT_WALK)) {
            resolved = true;
            return;
        }
        try {
            if (pilotActive == null) {
                Class<?> pilot = Class.forName("dev.letitwalk.client.PilotInput");
                pilotActive = MethodHandles.publicLookup()
                        .findStatic(pilot, "isActive", MethodType.methodType(boolean.class));
            }
            if (monowire == null) {
                monowire = staticKey("com.chromeware.client.monowire.MonowireClient", "TOGGLE");
            }
            if (cyberwareMenu == null) {
                cyberwareMenu = staticKey("com.chromeware.client.cyberware.CyberwareMenuClient", "OPEN");
            }
            if (monowire != null && cyberwareMenu != null) {
                resolved = true;
                CompatMod.LOGGER.info("[{}] Let It Walk 조종 중 Chromeware R/B 키 보호 활성화", CompatMod.MOD_ID);
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            CompatMod.LOGGER.warn("[{}] Let It Walk/Chromeware 키 보호를 건너뜁니다 (버전이 다를 수 있음): {}",
                    CompatMod.MOD_ID, e.toString());
            resolved = true;
        }
    }

    private static KeyMapping staticKey(String className, String fieldName) throws ReflectiveOperationException {
        Field field = Class.forName(className).getDeclaredField(fieldName);
        field.setAccessible(true);
        Object value = field.get(null);
        return value instanceof KeyMapping key ? key : null;
    }
}
