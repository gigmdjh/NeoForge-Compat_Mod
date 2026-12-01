package io.github.gigmdjh.compatmod.capri;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * 칩을 꽂은 본인에게만 보이는, 주변을 맴도는 카프리 픽셀 이미지.
 * 다른 플레이어에게는 그리지 않는다(내 화면에서 내 데이터만 확인).
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID, value = Dist.CLIENT)
public final class CapriClient {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "textures/gui/capri_pixel.png");
    private static final float HEIGHT = 1.3f;
    private static final float WIDTH = HEIGHT * 156f / 256f;

    private CapriClient() {
    }

    /** 내 화면의 내 캐릭터가 칩을 꽂고 있는지 (사거리 등 클라이언트 판정에 사용) */
    public static boolean localHasChip() {
        LocalPlayer player = Minecraft.getInstance().player;
        return CapriState.has(player);
    }

    /** 내 인벤토리에 카프리 칩 아이템이 있는지 (사이버덱 탭의 샤드 목록 표시용) */
    public static boolean hasChipItem(LocalPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(CapriSetup.CAPRI_CHIP.get())) {
                return true;
            }
        }
        return false;
    }

    /** 사이버덱이 켜져 있는 동안 칩을 꽂은 내 주변에 분홍 전기 */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused() || !CapriState.has(player) || !CompatMod.isLoaded("chromeware")) {
            return;
        }
        if (CapriDeckFx.deckActive()) {
            CapriDeckFx.spawn(mc, player);
        }
    }

    /** 스캐너 퀵핵 목록에서 카프리 샤드가 선택된 상태 (스캐너/HUD 믹스인이 공유) */
    public static boolean scannerSelected;

    private static boolean renderFailed;

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (renderFailed) {
            return;
        }
        try {
            render(event);
        } catch (RuntimeException e) {
            renderFailed = true; // 한 번 실패하면 끄고 게임은 계속 돌아간다
            CompatMod.LOGGER.error("Capri pixel render failed, disabling it", e);
        }
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !CapriState.has(player)) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Camera camera = event.getCamera();
        double time = mc.level.getGameTime() + partial;
        double angle = time * 0.045;
        double radius = 1.7;
        double x = Mth.lerp(partial, player.xo, player.getX()) + Math.cos(angle) * radius - camera.getPosition().x;
        double y = Mth.lerp(partial, player.yo, player.getY()) + 0.9 + Math.sin(time * 0.08) * 0.12 - camera.getPosition().y;
        double z = Mth.lerp(partial, player.zo, player.getZ()) + Math.sin(angle) * radius - camera.getPosition().z;

        mc.getTextureManager().getTexture(TEXTURE).setFilter(false, false); // 픽셀 그대로
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        stack.translate(x, y, z);
        stack.mulPose(camera.rotation());
        Matrix4f m = stack.last().pose();

        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);

        var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float half = WIDTH / 2f;
        buffer.addVertex(m, -half, 0f, 0f).setUv(0f, 1f).setColor(1f, 1f, 1f, 0.92f);
        buffer.addVertex(m, half, 0f, 0f).setUv(1f, 1f).setColor(1f, 1f, 1f, 0.92f);
        buffer.addVertex(m, half, HEIGHT, 0f).setUv(1f, 0f).setColor(1f, 1f, 1f, 0.92f);
        buffer.addVertex(m, -half, HEIGHT, 0f).setUv(0f, 0f).setColor(1f, 1f, 1f, 0.92f);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        stack.popPose();
    }
}
