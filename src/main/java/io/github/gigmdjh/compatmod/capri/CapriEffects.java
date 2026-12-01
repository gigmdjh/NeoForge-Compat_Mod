package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** 카프리 칩의 분홍색 전기 이펙트와 과부하 */
public final class CapriEffects {
    private static final ResourceKey<DamageType> OVERLOAD = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "capri_overload"));
    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1.0f, 0.25f, 0.72f), 1.4f);

    private CapriEffects() {
    }

    /**
     * Chromeware의 전기 이펙트(쇼트 서킷 번개)를 그대로 쓴다. 색은 {@code CapriHackFxMixin}이 칩을 꽂은 시전자의 이펙트를 분홍으로 바꾼다.
     * @param chain true면 시전자에서 대상으로 이어지는 번개, false면 대상 몸에 감기는 번개
     */
    public static void bolt(net.minecraft.world.entity.Entity from, net.minecraft.world.entity.Entity to, boolean chain) {
        if (!CompatMod.isLoaded("chromeware")) {
            return;
        }
        try {
            int hack = com.chromeware.netrunning.Quickhack.SHORT_CIRCUIT.ordinal();
            var fx = new com.chromeware.netrunning.HackFx.Fx(chain ? com.chromeware.netrunning.HackFx.CHAIN : com.chromeware.netrunning.HackFx.LAND,
                    hack, from.getId(), to.getId(), chain ? 0 : 12);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(from, fx);
        } catch (RuntimeException | LinkageError e) {
            CompatMod.LOGGER.warn("Chromeware electric effect unavailable", e);
        }
    }

    /** 한 점에 분홍 전기 입자 하나를 찍는다. */
    public static void spark(ServerLevel level, Vec3 pos) {
        level.sendParticles(PINK, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        if (level.random.nextInt(4) == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 1, 0.03, 0.03, 0.03, 0.0);
        }
    }

    /** 플레이어 주변에 분홍색 전기 아크를 그린다. */
    public static void arcs(ServerLevel level, Vec3 center, int count) {
        var random = level.random;
        for (int a = 0; a < count; a++) {
            Vec3 pos = center;
            Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian()).normalize();
            for (int s = 0; s < 8; s++) {
                level.sendParticles(PINK, pos.x, pos.y, pos.z, 2, 0.02, 0.02, 0.02, 0.0);
                if (s % 3 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 1, 0.05, 0.05, 0.05, 0.0);
                }
                Vec3 jitter = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(0.35);
                dir = dir.add(jitter).normalize();
                pos = pos.add(dir.scale(0.28));
            }
        }
    }

    /** 칩이 받아들여졌을 때의 가벼운 전기 효과 */
    public static void accepted(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        arcs(level, player.position().add(0, 1.0, 0), 6);
        bolt(player, player, false);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.6f);
    }

    /** 용량이 모자라 신경계가 과부하로 타버린다. 칩은 소모되지 않는다. */
    public static void overload(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        arcs(level, player.position().add(0, 1.0, 0), 18);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.7f, 1.4f);
        var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(OVERLOAD);
        player.hurt(new DamageSource(holder), 1000.0f);
        if (player.isAlive()) {
            player.kill();
        }
    }

    /** 카프리가 짜증나서 주는 가벼운 전기 충격 (죽지는 않는다) */
    public static void shock(ServerPlayer player, float amount) {
        ServerLevel level = player.serverLevel();
        arcs(level, player.position().add(0, 1.0, 0), 8);
        bolt(player, player, false);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.5f, 1.8f);
        var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(OVERLOAD);
        float safe = Math.min(amount, Math.max(0.0f, player.getHealth() - 1.0f));
        if (safe > 0.0f) {
            player.hurt(new DamageSource(holder), safe);
        }
    }
}
