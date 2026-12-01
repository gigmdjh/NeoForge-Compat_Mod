package io.github.gigmdjh.compatmod.capri;

import com.chromeware.client.cyberware.PonderUi;
import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** 카프리와 대화하는 화면. Chromeware의 PonderUi(패널, 제목, 텍스트 버튼)로 그려서 크롬웨어 화면과 같은 모양이다. */
public class CapriChatScreen extends Screen {
    private static final ResourceLocation PORTRAIT =
            ResourceLocation.fromNamespaceAndPath(CompatMod.MOD_ID, "textures/gui/capri_pixel.png");
    private static final int PINK = 0xFFFF40B8;
    private static final int W = 300;
    private static final int H = 176;

    private final PonderUi ui = new PonderUi();
    private final int[][] bounds = new int[CapriTalk.ACTIONS.size() + 1][];
    private Component line;
    private int lastDelta;

    public CapriChatScreen() {
        super(Component.translatable("screen.compatmod.capri.chat_title"));
        int h = CapriState.hearts(Minecraft.getInstance().player);
        this.line = Component.translatable(h >= 50 ? "capri.talk.greet.high" : h >= 10 ? "capri.talk.greet.mid" : "capri.talk.greet.low");
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && CapriState.has(mc.player)) {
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
    public void tick() {
        ui.tick();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        ui.frame(partialTick);
        g.pose().pushPose();
        ui.rise(g);

        int left = (this.width - W) / 2;
        int top = (this.height - H) / 2;
        ui.panel(g, left, top, W, H);
        ui.title(g, this.font, this.title, left + 10, top + 8);

        g.blit(PORTRAIT, left + 12, top + 28, 70, 115, 0, 0, 156, 256, 156, 256);

        int hearts = CapriState.hearts(this.minecraft.player);
        int full = Math.max(0, Math.min(10, hearts / 10));
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            bar.append(i < full ? "♥" : "♡");
        }
        String delta = lastDelta == 0 ? "" : (lastDelta > 0 ? "  +" : "  ") + lastDelta;
        ui.text(g, this.font, bar + delta, left + 94, top + 30, lastDelta < 0 ? 0xFFFF5555 : PINK);

        List<FormattedCharSequence> lines = this.font.split(FormattedText.of(line.getString()), W - 106);
        int y = top + 48;
        for (FormattedCharSequence seq : lines) {
            g.drawString(this.font, seq, left + 94, y, PonderUi.TEXT, false);
            y += 11;
        }

        int bx = left + 10;
        int by = top + H - 24;
        int i = 0;
        for (String action : CapriTalk.ACTIONS) {
            Component label = Component.translatable("screen.compatmod.capri.action." + action);
            int[] b = ui.textButton(g, this.font, "capri_" + action, label, bx, by, mouseX, mouseY, false, false);
            bounds[i++] = b;
            bx = b[2] + 6;
        }
        int[] close = ui.textButton(g, this.font, "capri_close", Component.translatable("gui.done"),
                left + W - 10 - (this.font.width(Component.translatable("gui.done")) + 8), by, mouseX, mouseY, false, false);
        bounds[i] = close;
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < bounds.length; i++) {
                int[] b = bounds[i];
                if (b != null && mx >= b[0] && mx <= b[2] && my >= b[1] && my <= b[3]) {
                    if (i < CapriTalk.ACTIONS.size()) {
                        ui.press("capri_" + CapriTalk.ACTIONS.get(i));
                        PacketDistributor.sendToServer(new CapriTalkRequest(CapriTalk.ACTIONS.get(i)));
                    } else {
                        onClose();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
