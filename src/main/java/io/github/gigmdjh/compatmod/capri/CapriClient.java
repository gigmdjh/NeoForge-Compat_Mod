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
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * 칩 장착자에게만 보이는 카프리 픽셀 이미지.
 * 주변의 몇 지점에 머물다가 가끔 순간이동한다. 호감도가 낮으면 시선을 느낀 뒤 숨는다.
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID, value = Dist.CLIENT)
public final class CapriClient {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "textures/gui/capri_pixel.png");
    private static final float HEIGHT = 1.3f;
    private static final float WIDTH = HEIGHT * 156f / 256f;
    private static final int HIDE_HEARTS_THRESHOLD = 30;
    private static final int LOOK_HIDE_TICKS = 6; // 0.3초
    private static final double VIEW_DOT_THRESHOLD = 0.94;

    private static boolean lookingNow;
    private static Vec3 imagePosition;
    private static long nextTeleportTick;
    private static int lookedAtTicks;
    private static boolean initialized;

    private CapriClient() {
    }

    public static boolean localHasChip() {
        LocalPlayer player = Minecraft.getInstance().player;
        return CapriState.has(player);
    }

    public static boolean hasChipItem(LocalPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(CapriSetup.CAPRI_CHIP.get())) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused() || !CapriState.has(player) || !CompatMod.isLoaded("chromeware")) {
            initialized = false;
            imagePosition = null;
            lookedAtTicks = 0;
            deckWasActive = false;
            return;
        }
        // 사이버덱을 켠 순간에만 분홍 전기 이펙트를 한 번 재생한다 (지속 이펙트는 화면 노이즈를 만든다)
        boolean deckActive = com.chromeware.client.netrunning.Scanner.active();
        if (deckActive && !deckWasActive) {
            CapriEffects.deckOn(player);
        }
        deckWasActive = deckActive;
        // 시선 시간은 프레임이 아니라 틱마다 센다 (LOOK_HIDE_TICKS = 0.3초)
        lookedAtTicks = lookingNow ? lookedAtTicks + 1 : 0;
        if (!initialized || imagePosition == null) {
            teleportNearby(player);
            initialized = true;
        }
        if (mc.level != null && mc.level.getGameTime() >= nextTeleportTick) {
            teleportNearby(player);
        }
    }

    private static boolean deckWasActive;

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
            renderFailed = true;
            CompatMod.LOGGER.error("Capri pixel render failed, disabling it", e);
        }
    }

    private static void teleportNearby(LocalPlayer player) {
        var random = player.getRandom();
        double angle = random.nextDouble() * Math.PI * 2.0;
        double radius = 1.8 + random.nextDouble() * 2.0;
        double yOffset = 0.45 + random.nextDouble() * 1.5;
        imagePosition = player.position().add(Math.cos(angle) * radius, yOffset, Math.sin(angle) * radius);
        long now = player.level().getGameTime();
        nextTeleportTick = now + 60 + random.nextInt(101); // 3–8초 사이
        lookedAtTicks = 0;
    }

    private static void hideFromView(LocalPlayer player, Camera camera) {
        var cameraLook = camera.getLookVector();
        Vec3 look = new Vec3(cameraLook.x(), cameraLook.y(), cameraLook.z()).normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        if (right.lengthSqr() < 1.0e-5) {
            right = new Vec3(1, 0, 0);
        }
        // 카메라가 향하는 방향의 반대편으로 보내 화면 시야 밖에 숨긴다.
        imagePosition = player.position().subtract(look.scale(2.5)).add(right.scale(1.5)).add(0, 1.0, 0);
        nextTeleportTick = player.level().getGameTime() + 30 + player.getRandom().nextInt(61);
        lookedAtTicks = 0;
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !CapriState.has(player) || imagePosition == null) {
            return;
        }

        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        Vec3 toImage = imagePosition.subtract(cameraPos);
        double distanceSqr = toImage.lengthSqr();

        if (CapriState.hearts(player) < HIDE_HEARTS_THRESHOLD && distanceSqr > 1.0e-5) {
            var cameraLook = camera.getLookVector();
            Vec3 look = new Vec3(cameraLook.x(), cameraLook.y(), cameraLook.z()).normalize();
            double facing = look.dot(toImage.normalize());
            lookingNow = facing > VIEW_DOT_THRESHOLD && distanceSqr < 144.0;
            if (lookingNow && lookedAtTicks >= LOOK_HIDE_TICKS) {
                hideFromView(player, camera);
                return;
            }
        } else {
            lookingNow = false;
        }

        double x = imagePosition.x - cameraPos.x;
        double y = imagePosition.y - cameraPos.y;
        double z = imagePosition.z - cameraPos.z;

        mc.getTextureManager().getTexture(TEXTURE).setFilter(false, false);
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