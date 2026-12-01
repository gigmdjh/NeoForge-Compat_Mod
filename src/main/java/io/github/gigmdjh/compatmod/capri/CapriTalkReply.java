package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 카프리의 대답: 번역 키, 호감도 변화량, 현재 호감도 */
public record CapriTalkReply(String key, int delta, int hearts) implements CustomPacketPayload {
    public static final Type<CapriTalkReply> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "capri_talk_reply"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CapriTalkReply> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CapriTalkReply::key,
            ByteBufCodecs.VAR_INT, CapriTalkReply::delta,
            ByteBufCodecs.VAR_INT, CapriTalkReply::hearts,
            CapriTalkReply::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CapriTalkReply packet, IPayloadContext context) {
        context.enqueueWork(() -> CapriChatScreen.receive(packet));
    }
}
