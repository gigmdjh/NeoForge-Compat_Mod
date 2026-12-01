package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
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
        modBus.addListener(CapriSetup::onPayloads);
    }

    private static void onPayloads(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(CapriRequest.TYPE, CapriRequest.CODEC, CapriRequest::handle);
        registrar.playToServer(CapriTalkRequest.TYPE, CapriTalkRequest.CODEC, CapriTalkRequest::handle);
        registrar.playToClient(CapriTalkReply.TYPE, CapriTalkReply.CODEC, CapriTalkReply::handle);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) {
            event.accept(CAPRI_CHIP.get());
        }
    }

}
