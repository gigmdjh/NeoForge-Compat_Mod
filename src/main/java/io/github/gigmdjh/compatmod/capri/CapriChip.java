package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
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
 * <p>사이버덱이 이식되어 있어야 하고, 최대 사이버웨어 용량이 170 이상이면 칩이 소모되며 장착된다.
 * 용량이 모자라면 전기 과부하로 사망하고 칩은 소모되지 않는다. 다시 빼려면 {@code /capri remove}.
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
        if (!CompatMod.isLoaded("chromeware")) {
            server.displayClientMessage(Component.translatable("message.compatmod.capri.no_chromeware"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (CapriState.has(server)) {
            server.displayClientMessage(Component.translatable("message.compatmod.capri.already"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!CapriChromeware.hasDeck(server)) {
            server.displayClientMessage(Component.translatable("message.compatmod.capri.no_deck"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!CapriChromeware.enoughCapacity(server)) {
            CapriEffects.overload(server);
            return InteractionResultHolder.fail(stack);
        }
        CapriState.set(server, true);
        if (!server.getAbilities().instabuild) {
            stack.shrink(1);
        }
        CapriEffects.accepted(server);
        server.displayClientMessage(Component.translatable("message.compatmod.capri.installed"), true);
        return InteractionResultHolder.sidedSuccess(stack, false);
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
        tooltip.add(Component.translatable("tooltip.compatmod.capri_chip.remove"));
    }
}
