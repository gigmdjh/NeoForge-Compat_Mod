package io.github.gigmdjh.compatmod;

import com.mojang.logging.LogUtils;
import io.github.gigmdjh.compatmod.event.mca.MCACapitalMonarchyCommands;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(CompatMod.MOD_ID)
public class CompatMod {
    public static final String MOD_ID = "compatmod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CompatMod(IEventBus modEventBus) {
        modEventBus.addListener(this::commonSetup);
        io.github.gigmdjh.compatmod.capri.CapriSetup.register(modEventBus);

        // Register this directly on the game event bus so the MCA command is always attached
        // to the same RegisterCommandsEvent dispatcher as MCA Capitals' own commands.
        NeoForge.EVENT_BUS.addListener(MCACapitalMonarchyCommands::onRegisterCommands);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("[{}] 호환성 모드 초기화", MOD_ID);
    }

    /** 다른 모드가 설치되어 있는지 확인 (호환 처리를 켜고 끌 때 사용) */
    public static boolean isLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
