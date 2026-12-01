package io.github.gigmdjh.compatmod.capri;

import com.chromeware.client.netrunning.Scanner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** 사이버덱을 켜는 동안(스캔 모드) 칩을 꽂은 플레이어 주변에 분홍 전기를 일으킨다. Chromeware가 있을 때만 호출된다. */
final class CapriDeckFx {
    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1.0f, 0.25f, 0.72f), 1.1f);

    private CapriDeckFx() {
    }

    static boolean deckActive() {
        return Scanner.active();
    }

    /** 몸 주변 원통 위의 한 점에서 시작하는 짧은 지그재그 아크를 그린다. */
    static void spawn(Minecraft mc, LocalPlayer player) {
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        RandomSource random = level.random;
        if (random.nextFloat() > 0.5f) {
            return;
        }
        double angle = random.nextDouble() * Math.PI * 2.0;
        double radius = 0.55 + random.nextDouble() * 0.35;
        Vec3 pos = player.position().add(Math.cos(angle) * radius, 0.15 + random.nextDouble() * 1.7, Math.sin(angle) * radius);
        Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.8, random.nextGaussian()).normalize();
        for (int i = 0; i < 5; i++) {
            level.addParticle(PINK, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0);
            if (i == 2 && random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0);
            }
            dir = dir.add(random.nextGaussian() * 0.45, random.nextGaussian() * 0.45, random.nextGaussian() * 0.45).normalize();
            pos = pos.add(dir.scale(0.16));
        }
    }
}
