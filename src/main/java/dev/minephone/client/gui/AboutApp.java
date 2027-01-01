package dev.minephone.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class AboutApp extends App {
    @Override
    public String title() {
        return "About";
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "About", "v1.0.0");
        Ui.center(ctx, tr, "MinePhone", Ui.W / 2, 60, Theme.TEXT);
        Ui.center(ctx, tr, "In-game smartphone ecosystem", Ui.W / 2, 76, Theme.MUTED);
        Ui.wrapText(ctx, tr, "Camera, Gallery, SIM Manager, DRX Money bank, Marketplace, MineGram, MineTube, Contacts, Messages, Calls, Flappy Bird and Settings. Works on Fabric 1.20.1 servers and PojavLauncher.", 20, 100, Ui.W - 40, Theme.MUTED, 6);
        Ui.center(ctx, tr, "Voice calls use an optional external", Ui.W / 2, 180, Theme.WARN);
        Ui.center(ctx, tr, "WebRTC room (Jitsi Meet) for audio.", Ui.W / 2, 194, Theme.WARN);
    }
}
