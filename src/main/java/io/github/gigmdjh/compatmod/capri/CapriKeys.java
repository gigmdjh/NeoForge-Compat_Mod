package io.github.gigmdjh.compatmod.capri;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** 카프리 대화창을 여는 키 (기본 \ 키, 설정에서 변경 가능) */
@EventBusSubscriber(modid = CompatMod.MOD_ID, value = Dist.CLIENT)
public final class CapriKeys {
    public static final KeyMapping TALK = new KeyMapping("key.compatmod.capri_talk",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_BACKSLASH, "key.categories.compatmod");

    private CapriKeys() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterKeyMappingsEvent event) {
        event.register(TALK);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        while (TALK.consumeClick()) {
            CapriChatScreen.open();
        }
    }
}
