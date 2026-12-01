package io.github.gigmdjh.compatmod.capri;

import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** 카프리와 대화하는 MCA 스타일 상호작용 화면: 왼쪽 초상화, 오른쪽 말풍선, 아래 행동 버튼 */
public class CapriChatScreen extends Screen {
    private static final ResourceLocation PORTRAIT =
            ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "textures/gui/capri_pixel.png");
    private static final int PINK = 0xFFFF40B8;

    private Component line;
    private int lastDelta;

    public CapriChatScreen() {
        super(Component.translatable("screen.compatmod.capri.chat_title"));
        int h = CapriState.hearts(Minecraft.getInstance().player);
        this.line = Component.translatable(h >= 50 ? "capri.talk.greet.high" : h >= 10 ? "capri.talk.greet.mid" : "capri.talk.greet.low");
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && CapriState.has(mc.player) && mc.screen == null) {
            mc.setScreen(new CapriChatScreen());
        }
    }

    public static void receive(CapriTalkReply reply) {
        if (Minecraft.getInstance().screen instanceof CapriChatScreen screen) {
            screen.line = Component.translatable(reply.key());
            screen.lastDelta = reply.delta();
        }
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        int y = this.height / 2 + 60;
        int i = 0;
        for (String action : CapriTalk.ACTIONS) {
            this.addRenderableWidget(Button.builder(Component.translatable("screen.compatmod.capri.action." + action),
                            b -> PacketDistributor.sendToServer(new CapriTalkRequest(action)))
                    .bounds(left + i * 61, y, 58, 20).build());
            i++;
        }
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(this.width / 2 - 50, y + 24, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int top = this.height / 2 - 90;
        g.fill(cx - 154, top - 4, cx + 154, this.height / 2 + 84, 0xB0100010);
        g.renderOutline(cx - 154, top - 4, 308, this.height / 2 + 88 - top, PINK);
        g.blit(PORTRAIT, cx - 140, top + 4, 78, 128, 0, 0, 156, 256, 156, 256);
        g.drawString(this.font, this.title, cx - 50, top + 4, PINK);

        int hearts = CapriState.hearts(this.minecraft.player);
        StringBuilder bar = new StringBuilder();
        int full = Math.max(0, Math.min(10, hearts / 10));
        for (int i = 0; i < 10; i++) {
            bar.append(i < full ? "\u2665" : "\u2661");
        }
        String delta = lastDelta == 0 ? "" : (lastDelta > 0 ? " +" : " ") + lastDelta;
        g.drawString(this.font, bar + delta, cx - 50, top + 18, lastDelta < 0 ? 0xFFFF5555 : PINK);

        g.drawWordWrap(this.font, this.line, cx - 50, top + 36, 190, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
