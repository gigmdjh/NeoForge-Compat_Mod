package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 대화창에서 고른 행동(talk/joke/story/flirt/hug)을 서버로 보낸다 */
public record CapriTalkRequest(String action) implements CustomPacketPayload {
    public static final Type<CapriTalkRequest> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "capri_talk_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CapriTalkRequest> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, CapriTalkRequest::action, CapriTalkRequest::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CapriTalkRequest packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                CapriTalk.handle(player, packet.action());
            }
        });
    }
}
