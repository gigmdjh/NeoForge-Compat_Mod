package io.github.gigmdjh.compatmod.mixin.chromeware;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Chromeware 이식 화면: 왼팔 슬롯을 눌렀을 때 익스텐도 그립이 목록에 나오게 한다.
 *
 * <p>{@code stockFor(category)}는 슬롯을 눌렀을 때 나오는 설치 가능 목록을 만든다.
 * 원본은 항목이 해당 분류에 속할 때 {@code ExtendoGrip.is(stack)}가 참이면서
 * 선택한 팔이 LEFT이면 목록에 넣지 않고 사이버 의수 검사로 넘긴다.
 * 이 호출이 항상 false를 돌려주게 하면 팔 방향과 상관없이 목록에 포함된다.
 *
 * <p>화면 전용 클래스라서 {@code compatmod.mixins.json}의 client 목록에 등록한다.
 */
@Pseudo
@Mixin(targets = "com.chromeware.client.cyberware.CyberwareScreen", remap = false)
public abstract class CyberwareScreenMixin {

    @Redirect(
            method = "stockFor",
            at = @At(value = "INVOKE",
                    target = "Lcom/chromeware/extendo/ExtendoGrip;is(Lnet/minecraft/world/item/ItemStack;)Z"),
            remap = false)
    private boolean compatmod$showGripOnLeft(ItemStack stack) {
        return false;
    }
}
