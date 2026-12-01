package io.github.gigmdjh.compatmod.capri;

import com.chromeware.netrunning.Netrunning;
import com.chromeware.netrunning.Quickhack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import io.github.gigmdjh.compatmod.CompatMod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 용량이 모자란 채로 칩을 꽂으면 죽는 대신 카프리가 몸을 장악한다.
 * 장악 중에는 플레이어 의지와 상관없이 주변 대상(다른 플레이어 포함)에게 퀵핵이 무작위로 남발된다 (RAM/업로드 무시). 30초가 지나면 과부하로 사망한다.
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID)
public final class CapriPossession {
    /** 장악 지속 시간 (틱). 20틱 = 1초 */
    public static final int DURATION_TICKS = 600;
    /** 퀵핵 발사 간격 (틱) */
    public static final int FIRE_INTERVAL = 10;
    /** 대상 탐색 반경 */
    public static final double RADIUS = 16.0;

    private static final Map<UUID, Integer> ACTIVE = new HashMap<>();

    private CapriPossession() {
    }

    public static boolean isPossessed(Player player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static void start(ServerPlayer player) {
        if (isPossessed(player)) {
            return;
        }
        ACTIVE.put(player.getUUID(), DURATION_TICKS);
        ServerLevel level = player.serverLevel();
        CapriEffects.arcs(level, player.position().add(0, 1.0, 0), 18);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.7f, 1.6f);
        player.displayClientMessage(Component.translatable("message.compatmod.capri.possessed"), false);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Integer left = ACTIVE.get(player.getUUID());
        if (left == null) {
            return;
        }
        if (!player.isAlive()) {
            ACTIVE.remove(player.getUUID());
            return;
        }
        ServerLevel level = player.serverLevel();
        if (left % 4 == 0) {
            CapriEffects.arcs(level, player.position().add(0, 1.0, 0), 2);
        }
        if (left % FIRE_INTERVAL == 0) {
            fire(player, level);
        }
        if (left <= 1) {
            ACTIVE.remove(player.getUUID());
            CapriEffects.overload(player);
        } else {
            ACTIVE.put(player.getUUID(), left - 1);
        }
    }

    private static void fire(ServerPlayer player, ServerLevel level) {
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(player.blockPosition()).inflate(RADIUS),
                x -> x != player && x.isAlive() && !x.isSpectator()
                        && !(x instanceof Player p && p.getAbilities().invulnerable))) {
            targets.add(e);
        }
        if (targets.isEmpty()) {
            return;
        }
        LivingEntity target = targets.get(level.random.nextInt(targets.size()));

        List<Quickhack> pool = new ArrayList<>();
        for (String id : Netrunning.state(player).programs()) {
            Quickhack hack = Quickhack.byId(id);
            if (hack != null && !hack.device() && Netrunning.applicable(target, hack)) {
                pool.add(hack);
            }
        }
        if (pool.isEmpty()) {
            for (Quickhack hack : Quickhack.values()) {
                if (!hack.device() && Netrunning.applicable(target, hack)) {
                    pool.add(hack);
                }
            }
        }
        if (pool.isEmpty()) {
            return;
        }
        Quickhack hack = pool.get(level.random.nextInt(pool.size()));
        try {
            Netrunning.apply(player, target, hack);
        } catch (RuntimeException ignored) {
            // 일부 퀵핵은 특정 대상에서 실패할 수 있다. 다음 발사로 넘어간다.
        }
        CapriEffects.arcs(level, target.position().add(0, target.getBbHeight() * 0.5, 0), 3);
        CapriEffects.bolt(player, target, true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }
}
