package io.github.gigmdjh.compatmod.mixin.chromeware;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Chromeware: 익스텐도 그립(기계팔) 이식을 왼팔에도 허용한다.
 *
 * <p>원본은 두 곳에서 {@code ExtendoGrip.is(stack)}로 익스텐도 그립을 걸러내
 * 왼팔을 막고 오른팔로 고정한다.
 * <ul>
 *   <li>{@code canPlace}: 익스텐도 그립이고 왼팔이면 false</li>
 *   <li>{@code installSide}: 익스텐도 그립이면 무조건 RIGHT</li>
 * </ul>
 * 두 호출이 false를 돌려주게 바꾸면, 일반 임플란트와 같은 규칙
 * (요청한 팔 → 주로 쓰는 팔 → 비어 있는 반대 팔)을 따른다.
 */
@Pseudo
@Mixin(targets = "com.chromeware.cyberware.ArmImplants", remap = false)
public abstract class ArmImplantsMixin {

    @Redirect(
            method = "canPlace",
            at = @At(value = "INVOKE",
                    target = "Lcom/chromeware/extendo/ExtendoGrip;is(Lnet/minecraft/world/item/ItemStack;)Z"),
            remap = false)
    private static boolean compatmod$canPlaceOnLeft(ItemStack stack) {
        return false;
    }

    @Redirect(
            method = "installSide(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/entity/HumanoidArm;",
            at = @At(value = "INVOKE",
                    target = "Lcom/chromeware/extendo/ExtendoGrip;is(Lnet/minecraft/world/item/ItemStack;)Z"),
            remap = false)
    private static boolean compatmod$installSideFree(ItemStack stack) {
        return false;
    }
}
