package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 카프리 칩 장착/제거 로직. 칩 우클릭, 사이버덱 탭 클릭, 명령어가 모두 이걸 쓴다. */
public final class CapriActions {
    private CapriActions() {
    }

    /** 인벤토리에서 칩 하나를 찾는다. 없으면 빈 스택. */
    public static ItemStack findChip(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(CapriSetup.CAPRI_CHIP.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * 칩을 꽂는다. 조건이 맞으면 {@code chip}을 하나 소모한다. 용량이 모자라면 카프리에게 몸을 빼앗기고(사이버덱 남발) 칩은 남는다.
     * @return 장착에 성공했으면 true
     */
    public static boolean install(ServerPlayer player, ItemStack chip) {
        if (!CompatMod.isLoaded("chromeware")) {
            player.displayClientMessage(Component.translatable("message.compatmod.capri.no_chromeware"), true);
            return false;
        }
        if (CapriState.has(player)) {
            player.displayClientMessage(Component.translatable("message.compatmod.capri.already"), true);
            return false;
        }
        if (!CapriChromeware.hasDeck(player)) {
            player.displayClientMessage(Component.translatable("message.compatmod.capri.no_deck"), true);
            return false;
        }
        if (com.chromeware.netrunning.Netrunning.state(player).programs().size() >= com.chromeware.netrunning.DeckState.SLOTS) {
            player.displayClientMessage(Component.translatable("message.compatmod.capri.no_slot"), true);
            return false;
        }
        if (!CapriChromeware.enoughCapacity(player)) {
            CapriPossession.start(player);
            return false;
        }
        CapriState.set(player, true);
        if (!player.getAbilities().instabuild) {
            chip.shrink(1);
        }
        CapriEffects.accepted(player);
        player.displayClientMessage(Component.translatable("message.compatmod.capri.installed"), true);
        return true;
    }

    /** 꽂은 칩을 빼서 인벤토리로 돌려준다. */
    public static boolean remove(ServerPlayer player) {
        if (!CapriState.has(player)) {
            player.displayClientMessage(Component.translatable("message.compatmod.capri.not_installed"), true);
            return false;
        }
        CapriState.set(player, false);
        ItemStack chip = new ItemStack(CapriSetup.CAPRI_CHIP.get());
        if (!player.getInventory().add(chip)) {
            player.drop(chip, false);
        }
        player.displayClientMessage(Component.translatable("message.compatmod.capri.removed"), true);
        return true;
    }
}
