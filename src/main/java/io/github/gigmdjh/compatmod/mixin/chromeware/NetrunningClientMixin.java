package io.github.gigmdjh.compatmod.mixin.chromeware;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Chromeware 스캔 시야 최적화.
 *
 * <p>{@code ScanVision.render}는 매 프레임 월드의 모든 엔티티에 대해
 * {@code NetrunningClient.highlighted(entity)}를 부르고, 이 안에서 엔티티마다
 * {@code Netrunning.usable(player)}를 다시 계산한다. 이 값은 같은 플레이어에 대해서는
 * 엔티티와 무관하므로(spark 프로파일에서 렌더 스레드의 약 1.6%), 같은 틱 안에서는
 * 결과를 재사용한다. 틱이 바뀌거나 플레이어가 바뀌면 다시 계산하므로 동작은 같다.
 *
 * <p>화면 렌더링 전용이라 client 목록에 등록한다.
 */
@Pseudo
@Mixin(targets = "com.chromeware.client.netrunning.NetrunningClient", remap = false)
public abstract class NetrunningClientMixin {
    private static Player compatmod$cachedPlayer;
    private static int compatmod$cachedTick = Integer.MIN_VALUE;
    private static boolean compatmod$cachedUsable;

    @Redirect(
            method = "highlighted",
            at = @At(value = "INVOKE",
                    target = "Lcom/chromeware/netrunning/Netrunning;usable(Lnet/minecraft/world/entity/player/Player;)Z"),
            remap = false)
    private static boolean compatmod$cacheUsable(Player player) {
        if (player != compatmod$cachedPlayer || player.tickCount != compatmod$cachedTick) {
            compatmod$cachedUsable = com.chromeware.netrunning.Netrunning.usable(player);
            compatmod$cachedPlayer = player;
            compatmod$cachedTick = player.tickCount;
        }
        return compatmod$cachedUsable;
    }
}
