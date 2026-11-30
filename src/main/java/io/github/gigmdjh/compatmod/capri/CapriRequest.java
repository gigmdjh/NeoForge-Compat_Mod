package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 사이버덱 탭에서 칩을 꽂거나(install = true) 뺄(false) 때 클라이언트가 서버로 보내는 요청 */
public record CapriRequest(boolean install) implements CustomPacketPayload {
    public static final Type<CapriRequest> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "capri_request"));
    public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, CapriRequest> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, CapriRequest::install, CapriRequest::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CapriRequest packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (packet.install()) {
                ItemStack chip = CapriActions.findChip(player);
                if (chip.isEmpty()) {
                    return;
                }
                CapriActions.install(player, chip);
            } else {
                CapriActions.remove(player);
            }
        });
    }
}
