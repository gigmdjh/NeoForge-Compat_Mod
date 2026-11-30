package io.github.gigmdjh.compatmod.capri;

import com.mojang.serialization.Codec;
import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/** 카프리 칩을 꽂고 있는지 저장하는 플레이어 데이터. 클라이언트에도 동기화하고, 죽어도 유지한다. */
public final class CapriState {
    public static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CompatMod.MOD_ID);

    public static final Supplier<AttachmentType<Boolean>> INSTALLED = TYPES.register("capri_installed",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL)
                    .sync(ByteBufCodecs.BOOL)
                    .copyOnDeath()
                    .build());

    private CapriState() {
    }

    public static boolean has(Player player) {
        return player != null && player.getData(INSTALLED);
    }

    public static void set(Player player, boolean value) {
        player.setData(INSTALLED, value);
    }
}
