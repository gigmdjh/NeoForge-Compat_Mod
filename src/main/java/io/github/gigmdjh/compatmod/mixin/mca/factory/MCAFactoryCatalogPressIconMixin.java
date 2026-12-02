package io.github.gigmdjh.compatmod.mixin.mca.factory;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** MCA Blueprint 카탈로그의 공장 항목도 Create 압착기 아이템으로 표시한다. */
@Pseudo
@Mixin(targets = "net.conczin.mca.client.gui.widget.LegacyImageButton", remap = false)
public abstract class MCAFactoryCatalogPressIconMixin {
    private static final int FACTORY_ICON_U = -20;
    private static final int FACTORY_ICON_V = -40;

    @Inject(
            method = "renderTexture",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void compatmod$renderFactoryCatalogAsPress(
            GuiGraphics graphics,
            ResourceLocation texture,
            int x,
            int y,
            int uOffset,
            int vOffset,
            int textureDifference,
            int width,
            int height,
            int textureWidth,
            int textureHeight,
            CallbackInfo ci
    ) {
        if (uOffset != FACTORY_ICON_U || vOffset != FACTORY_ICON_V) {
            return;
        }

        ItemStack press = compatmod$pressStack();
        if (press.isEmpty()) {
            return;
        }

        graphics.renderItem(press, x + 2, y + 2);
        ci.cancel();
    }

    private static ItemStack compatmod$pressStack() {
        if (!ModList.get().isLoaded("create")) {
            return ItemStack.EMPTY;
        }

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("create", "mechanical_press");
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
