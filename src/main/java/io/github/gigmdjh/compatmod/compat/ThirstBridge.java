package io.github.gigmdjh.compatmod.compat;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.world.entity.player.Player;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Legendary Survival Overhaul 목마름 API를 리플렉션으로만 호출한다. 모드가 없거나 버전이 달라도 안전하게 건너뛴다. */
public final class ThirstBridge {
    private static boolean tried;
    private static boolean ok;
    private static MethodHandle getAttachment; // (Player) -> ThirstAttachment
    private static MethodHandle getExhaustion; // (ThirstAttachment) -> float
    private static MethodHandle setExhaustion; // (ThirstAttachment, float) -> void
    private static MethodHandle setDirty;      // (ThirstAttachment) -> void, 없을 수 있음
    private static MethodHandle takeDrink;     // (Player, int, float) -> void
    private static MethodHandle isActive;      // (Player) -> boolean

    private ThirstBridge() {
    }

    private static synchronized boolean init() {
        if (tried) {
            return ok;
        }
        tried = true;
        try {
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            Class<?> util = Class.forName("sfiomn.legendarysurvivaloverhaul.util.AttachmentUtil");
            Class<?> att = Class.forName("sfiomn.legendarysurvivaloverhaul.common.attachments.thirst.ThirstAttachment");
            Class<?> api = Class.forName("sfiomn.legendarysurvivaloverhaul.api.thirst.ThirstUtil");
            getAttachment = l.findStatic(util, "getThirstAttachment", MethodType.methodType(att, Player.class));
            getExhaustion = l.findVirtual(att, "getThirstExhaustion", MethodType.methodType(float.class));
            setExhaustion = l.findVirtual(att, "setThirstExhaustion", MethodType.methodType(void.class, float.class));
            takeDrink = l.findStatic(api, "takeDrink",
                    MethodType.methodType(void.class, Player.class, int.class, float.class));
            isActive = l.findStatic(api, "isThirstActive", MethodType.methodType(boolean.class, Player.class));
            try {
                setDirty = l.findVirtual(att, "setDirty", MethodType.methodType(void.class));
            } catch (ReflectiveOperationException ignored) {
                setDirty = null;
            }
            ok = true;
            CompatMod.LOGGER.info("[{}] Legendary Survival Overhaul 목마름 연동 활성화", CompatMod.MOD_ID);
        } catch (ReflectiveOperationException | LinkageError e) {
            CompatMod.LOGGER.warn("[{}] 목마름 연동을 건너뜁니다 (버전이 다를 수 있음): {}", CompatMod.MOD_ID, e.toString());
        }
        return ok;
    }

    /** 목마름 시스템이 켜져 있고 연동 가능한 플레이어인지 */
    public static boolean usable(Player player) {
        if (player == null || player.level().isClientSide || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (!init()) {
            return false;
        }
        try {
            return (boolean) isActive.invoke(player);
        } catch (Throwable t) {
            return false;
        }
    }

    public static float getExhaustion(Player player) {
        try {
            Object att = getAttachment.invoke(player);
            return (float) getExhaustion.invoke(att);
        } catch (Throwable t) {
            return 0f;
        }
    }

    public static void setExhaustion(Player player, float value) {
        try {
            Object att = getAttachment.invoke(player);
            setExhaustion.invoke(att, Math.max(0f, value));
            if (setDirty != null) {
                setDirty.invoke(att);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void addHydration(Player player, int amount) {
        try {
            takeDrink.invoke(player, amount, 0f);
        } catch (Throwable ignored) {
        }
    }
}
