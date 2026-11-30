package io.github.gigmdjh.compatmod.capri;

import com.mojang.brigadier.Command;
import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 카프리 칩 아이템, 데이터, 명령어 등록 */
public final class CapriSetup {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CompatMod.MOD_ID);
    public static final DeferredItem<Item> CAPRI_CHIP = ITEMS.register("capri_chip",
            () -> new CapriChip(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private CapriSetup() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        CapriState.TYPES.register(modBus);
        modBus.addListener(CapriSetup::onCreativeTab);
        NeoForge.EVENT_BUS.addListener(CapriSetup::onCommands);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) {
            event.accept(CAPRI_CHIP.get());
        }
    }

    /** {@code /capri remove}: 꽂은 칩을 빼서 인벤토리로 돌려받는다. */
    private static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("capri")
                .then(Commands.literal("remove").executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    if (!CapriState.has(player)) {
                        ctx.getSource().sendFailure(Component.translatable("message.compatmod.capri.not_installed"));
                        return 0;
                    }
                    CapriState.set(player, false);
                    ItemStack chip = new ItemStack(CAPRI_CHIP.get());
                    if (!player.getInventory().add(chip)) {
                        player.drop(chip, false);
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable("message.compatmod.capri.removed"), false);
                    return Command.SINGLE_SUCCESS;
                })));
    }
}
