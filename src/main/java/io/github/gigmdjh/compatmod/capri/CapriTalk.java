package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 카프리와의 대화. MCA 대화와 같은 방식이다:
 * 상호작용마다 결과 후보(baseChance + 호감도 조건)를 가중치로 뽑고, 성공하면 호감도가 오르고 실패하면 내려간다.
 * 같은 행동을 반복하면 피로가 쌓여 실패 확률이 올라가고, 시간이 지나면 풀린다.
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID)
public final class CapriTalk {
    public static final List<String> ACTIONS = List.of("talk", "joke", "story", "flirt", "hug");
    /** 피로가 1 줄어드는 시간 (틱) */
    private static final long FATIGUE_DECAY = 1200;

    private record Fatigue(int level, long time) {
    }

    private record Result(String outcome, int weight, int delta) {
    }

    private static final Map<UUID, Map<String, Fatigue>> FATIGUE = new HashMap<>();

    private CapriTalk() {
    }

    private static List<Result> results(String action, int hearts, int fatigue) {
        List<Result> r = new ArrayList<>();
        int bad = 1 + fatigue * 2;
        switch (action) {
            case "talk" -> {
                r.add(new Result("ok", 6, 2));
                r.add(new Result("fail", bad, -1));
            }
            case "joke" -> {
                r.add(new Result("ok", 4, 3));
                r.add(new Result("fail", 2 + fatigue * 2, -2));
            }
            case "story" -> {
                r.add(new Result("ok", 5, 3));
                r.add(new Result("fail", bad, -1));
            }
            case "flirt" -> {
                r.add(new Result("ok", 1 + Math.max(0, Math.min(30, hearts / 3)), 5));
                r.add(new Result("fail", 3 + fatigue * 2, -3));
                if (hearts <= 0) {
                    r.add(new Result("slap", 4, -5));
                }
            }
            case "hug" -> {
                r.add(new Result("ok", hearts >= 20 ? 8 : 1, 4));
                r.add(new Result("fail", 4 + fatigue * 2, -3));
            }
            default -> {
            }
        }
        return r;
    }

    public static void handle(ServerPlayer player, String action) {
        if (!CapriState.has(player) || !ACTIONS.contains(action)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Map<String, Fatigue> mine = FATIGUE.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        Fatigue old = mine.get(action);
        int fatigue = old == null ? 0 : (int) Math.max(0, old.level() - (now - old.time()) / FATIGUE_DECAY);

        int hearts = CapriState.hearts(player);
        List<Result> pool = results(action, hearts, fatigue);
        int total = pool.stream().mapToInt(Result::weight).sum();
        int roll = level.random.nextInt(Math.max(1, total));
        Result pick = pool.get(pool.size() - 1);
        for (Result res : pool) {
            roll -= res.weight();
            if (roll < 0) {
                pick = res;
                break;
            }
        }
        mine.put(action, new Fatigue(fatigue + 1, now));

        int newHearts = Math.max(-50, Math.min(100, hearts + pick.delta()));
        CapriState.setHearts(player, newHearts);

        var pos = player.position().add(0, player.getBbHeight() + 0.3, 0);
        if (pick.delta() > 0) {
            level.sendParticles(ParticleTypes.HEART, pos.x, pos.y, pos.z, 5, 0.4, 0.2, 0.4, 0.0);
        } else {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, pos.x, pos.y, pos.z, 3, 0.4, 0.2, 0.4, 0.0);
        }
        CapriEffects.arcs(level, player.position().add(0, 1.0, 0), 2);
        if (pick.outcome().equals("slap")) {
            CapriEffects.shock(player, 2.0f);
        }

        String key = "capri.talk." + action + "." + pick.outcome() + "." + (1 + level.random.nextInt(2));
        PacketDistributor.sendToPlayer(player, new CapriTalkReply(key, pick.delta(), newHearts));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FATIGUE.remove(event.getEntity().getUUID());
    }
}
