package io.github.gigmdjh.compatmod.capri;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 카프리 칩.
 * <p>사이버덱이 이식되어 있어야 하고, 최대 사이버웨어 용량이 200 이상이면 칩이 소모되며 장착된다.
 * 용량이 모자라면 전기 과부하로 사망하고 칩은 소모되지 않는다. 다시 빼려면 사이버덱 탭 또는 {@code /capri remove}.
 */
public class CapriChip extends Item {
    public CapriChip(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.success(stack);
        }
        return CapriActions.install(server, stack)
                ? InteractionResultHolder.sidedSuccess(stack, false)
                : InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.requirement", CapriChromeware.REQUIRED_CAPACITY));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.warning"));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.humanity"));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.ram"));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.upload"));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.range"));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.bond"));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.slot"));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.remove"));
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.talk"));
    }
}
