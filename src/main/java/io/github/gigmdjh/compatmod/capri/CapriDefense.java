package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 카프리 칩 방어.
 * <ul>
 *   <li>플레이어를 향해 날아오는 투사체는 2블록 앞에서 분홍 전기 이펙트와 함께 멈추고 떨어진다.
 *       (가속하는 화염구 계열은 멈춰도 계속 날아가므로 그 자리에서 사라진다)</li>
 *   <li>근접 공격을 받으면 그 공격은 무시되고, 공격자는 분홍 전기와 함께 방어 무시 고정 피해를 입는다.
 *       발동 후 3초 쿨타임 동안에는 평소처럼 피해를 받는다.</li>
 * </ul>
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID)
public final class CapriDefense {
    /** 투사체를 막는 거리(블록) */
    private static final double STOP_RADIUS = 2.0;
    /** 근접 반격의 고정 피해량 (체력 10 = 하트 5칸) */
    private static final float COUNTER_DAMAGE = 10.0f;
    /** 근접 반격 쿨타임(틱, 3초) */
    private static final int COOLDOWN_TICKS = 60;
    private static final String STOPPED_TAG = "compatmod_capri_stopped";

    private static final ResourceKey<DamageType> OVERLOAD = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "capri_overload"));
    private static final Map<UUID, Long> LAST_COUNTER = new HashMap<>();

    private CapriDefense() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CapriState.has(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position().add(0, player.getBbHeight() * 0.5, 0);
        var area = player.getBoundingBox().inflate(STOP_RADIUS + 6.0);
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, area)) {
            if (projectile.getOwner() == player || projectile.getTags().contains(STOPPED_TAG)) {
                continue;
            }
            Vec3 velocity = projectile.getDeltaMovement();
            Vec3 position = projectile.position();
            Vec3 toPlayer = center.subtract(position);
            if (velocity.lengthSqr() < 1.0e-6 || velocity.dot(toPlayer) <= 0.0) {
                continue; // 멈춰 있거나 플레이어 반대쪽으로 날아간다
            }
            double t = entryParameter(position, velocity, center, STOP_RADIUS);
            if (t < 0.0) {
                continue;
            }
            stop(level, projectile, position.add(velocity.scale(t)));
        }
    }

    /** 이번 틱 이동({@code position + velocity * t, 0..1}) 중 반지름 {@code radius} 구에 처음 들어가는 t. 안 들어가면 -1. */
    private static double entryParameter(Vec3 position, Vec3 velocity, Vec3 center, double radius) {
        Vec3 d = position.subtract(center);
        double c = d.lengthSqr() - radius * radius;
        if (c <= 0.0) {
            return 0.0;
        }
        double a = velocity.lengthSqr();
        double b = 2.0 * d.dot(velocity);
        double disc = b * b - 4.0 * a * c;
        if (disc < 0.0) {
            return -1.0;
        }
        double t = (-b - Math.sqrt(disc)) / (2.0 * a);
        return t >= 0.0 && t <= 1.0 ? t : -1.0;
    }

    private static void stop(ServerLevel level, Projectile projectile, Vec3 at) {
        CapriEffects.arcs(level, at, 4);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.35f, 1.8f);
        if (projectile instanceof AbstractHurtingProjectile) {
            projectile.discard(); // 스스로 가속하는 투사체는 멈춰도 다시 날아간다
            return;
        }
        projectile.addTag(STOPPED_TAG);
        projectile.setPos(at.x, at.y, at.z);
        projectile.setDeltaMovement(Vec3.ZERO);
        projectile.setNoGravity(false);
        projectile.hurtMarked = true;
    }

    /** 이미 멈추지 못하고 맞은 경우(너무 빠르거나 가까이서 생성)의 안전장치 */
    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof ServerPlayer player) || !CapriState.has(player)) {
            return;
        }
        Projectile projectile = event.getProjectile();
        if (projectile.getOwner() == player) {
            return;
        }
        event.setCanceled(true);
        if (projectile.level() instanceof ServerLevel level) {
            stop(level, projectile, projectile.position());
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CapriState.has(player)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker == player || !isMelee(source)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Long last = LAST_COUNTER.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) {
            return; // 쿨타임 중에는 평소처럼 맞는다
        }
        LAST_COUNTER.put(player.getUUID(), now);
        event.setCanceled(true); // 공격 무시

        Vec3 from = player.position().add(0, player.getBbHeight() * 0.6, 0);
        Vec3 to = attacker.position().add(0, attacker.getBbHeight() * 0.5, 0);
        arcBetween(level, from, to);
        CapriEffects.arcs(level, to, 5);
        level.playSound(null, attacker.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.5f, 1.7f);
        var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(OVERLOAD);
        attacker.hurt(new DamageSource(holder, player), COUNTER_DAMAGE);
    }

    private static boolean isMelee(DamageSource source) {
        return source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.PLAYER_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.is(DamageTypes.STING);
    }

    /** 두 점 사이를 분홍 입자로 이은 지그재그 번개 */
    private static void arcBetween(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        int steps = Math.max(4, (int) (delta.length() * 3));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(delta.scale(i / (double) steps))
                    .add(level.random.nextGaussian() * 0.12, level.random.nextGaussian() * 0.12, level.random.nextGaussian() * 0.12);
            CapriEffects.spark(level, p);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_COUNTER.remove(event.getEntity().getUUID());
    }
}
