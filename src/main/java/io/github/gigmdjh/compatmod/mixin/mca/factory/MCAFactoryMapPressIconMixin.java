package io.github.gigmdjh.compatmod.mixin.mca.factory;

import com.mojang.blaze3d.vertex.PoseStack;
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

/** MCA Blueprint 지도에서 공장 건물을 Create 압착기 아이템으로 표시한다. */
@Pseudo
@Mixin(targets = "net.conczin.mca.client.gui.BlueprintScreen", remap = false)
public abstract class MCAFactoryMapPressIconMixin {
    private static final int FACTORY_ICON_U = -20;
    private static final int FACTORY_ICON_V = -60;

    @Inject(
            method = "drawBuildingIcon",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void compatmod$renderFactoryAsPress(
            GuiGraphics graphics,
            ResourceLocation texture,
            int x,
            int y,
            int u,
            int v,
            CallbackInfo ci
    ) {
        if (u != FACTORY_ICON_U || v != FACTORY_ICON_V) {
            return;
        }

        ItemStack press = compatmod$pressStack();
        if (press.isEmpty()) {
            return;
        }

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x - 6.6D, y - 6.6D, 0.0D);
        pose.scale(0.66F, 0.66F, 0.66F);
        graphics.renderItem(press, 2, 2);
        pose.popPose();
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
