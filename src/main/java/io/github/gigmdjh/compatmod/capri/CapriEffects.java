package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;

/** 카프리 칩의 전기 이펙트와 과부하 */
public final class CapriEffects {
    private static final ResourceKey<DamageType> OVERLOAD = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "capri_overload"));

    private CapriEffects() {
    }

    /**
     * Chromeware의 쇼트 서킷 전기 이펙트를 사용한다.
     * CapriHackFxMixin이 카프리 칩 장착자의 이펙트 색만 분홍색으로 바꾼다.
     */
    public static void bolt(net.minecraft.world.entity.Entity from, net.minecraft.world.entity.Entity to, boolean chain) {
        if (!CompatMod.isLoaded("chromeware")) {
            return;
        }
        try {
            int hack = com.chromeware.netrunning.Quickhack.SHORT_CIRCUIT.ordinal();
            var fx = new com.chromeware.netrunning.HackFx.Fx(
                    chain ? com.chromeware.netrunning.HackFx.CHAIN : com.chromeware.netrunning.HackFx.LAND,
                    hack, from.getId(), to.getId(), chain ? 0 : 12);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(from, fx);
        } catch (RuntimeException | LinkageError e) {
            CompatMod.LOGGER.warn("Chromeware electric effect unavailable", e);
        }
    }

    /** 사이버덱을 켤 때 로컬에서 한 번만 재생하는 전기 이펙트 */
    public static void deckOn(net.minecraft.world.entity.player.Player player) {
        try {
            com.chromeware.netrunning.HackFx.receiver.accept(new com.chromeware.netrunning.HackFx.Fx(
                    com.chromeware.netrunning.HackFx.LAND,
                    com.chromeware.netrunning.Quickhack.SHORT_CIRCUIT.ordinal(),
                    player.getId(), player.getId(), 12));
        } catch (RuntimeException | LinkageError ignored) {
        }
    }

    /** 대화할 때 카프리 주변에 짧은 전기 아크 입자를 표시한다. */
    public static void arcs(ServerLevel level, Vec3 center, int count) {
        int particles = Math.max(1, Math.min(count, 8));
        for (int i = 0; i < particles; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double radius = 0.25 + level.random.nextDouble() * 0.45;
            double x = center.x + Math.cos(angle) * radius;
            double y = center.y + level.random.nextDouble() * 0.8 - 0.3;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 1, 0.02, 0.03, 0.02, 0.01);
        }
    }

    /** 칩이 받아들여졌을 때의 전기 효과 */
    public static void accepted(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        bolt(player, player, false);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.6f);
    }

    /** 용량이 모자라 신경계가 과부하로 타버린다. 칩은 소모되지 않는다. */
    public static void overload(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        bolt(player, player, false);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.7f, 1.4f);
        var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(OVERLOAD);
        player.hurt(new DamageSource(holder), 1000.0f);
        if (player.isAlive()) {
            player.kill();
        }
    }

    /** 카프리가 주는 가벼운 전기 충격 (죽지는 않는다) */
    public static void shock(ServerPlayer player, float amount) {
        ServerLevel level = player.serverLevel();
        bolt(player, player, false);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.5f, 1.8f);
        var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(OVERLOAD);
        float safe = Math.min(amount, Math.max(0.0f, player.getHealth() - 1.0f));
        if (safe > 0.0f) {
            player.hurt(new DamageSource(holder), safe);
        }
    }
}