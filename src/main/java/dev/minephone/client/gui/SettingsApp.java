package dev.minephone.client.gui;

import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SettingsApp extends App {
    @Override
    public String title() {
        return "Settings";
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Settings", "MinePhone");
        int y = 56;
        Ui.card(ctx, 10, y, Ui.W - 20, 54, Theme.CARD, false);
        Ui.text(ctx, tr, "Device", 18, y + 6, Theme.ACCENT2);
        Ui.text(ctx, tr, "MinePhone X1", 18, y + 20, Theme.TEXT);
        Ui.text(ctx, tr, "OS: DRX-Android 1.0", 18, y + 32, Theme.MUTED);
        Ui.text(ctx, tr, "Build: 1.0.0 (Minecraft Fabric)", 18, y + 44, Theme.MUTED);
        y += 62;

        Ui.card(ctx, 10, y, Ui.W - 20, 54, Theme.CARD, false);
        Ui.text(ctx, tr, "Network", 18, y + 6, Theme.ACCENT2);
        Ui.text(ctx, tr, "SIM: " + (ClientState.simActive() ? "ACTIVE" : "INACTIVE/BLOCKED"), 18, y + 20, ClientState.simActive() ? Theme.OK : Theme.DANGER);
        Ui.text(ctx, tr, "Carrier: DRX Virtual Network", 18, y + 32, Theme.MUTED);
        Ui.text(ctx, tr, "Data: in-game multiplayer", 18, y + 44, Theme.MUTED);
        y += 62;

        boolean hover = hit(mx, my, 10, y, Ui.W - 20, 22);
        Ui.button(ctx, tr, "Open Notifications", 10, y, Ui.W - 20, 22, Theme.CARD2, Theme.TEXT, hover);
        y += 28;
        boolean hover2 = hit(mx, my, 10, y, Ui.W - 20, 22);
        Ui.button(ctx, tr, "About MinePhone", 10, y, Ui.W - 20, 22, Theme.CARD2, Theme.TEXT, hover2);
        y += 28;
        boolean hover3 = hit(mx, my, 10, y, Ui.W - 20, 22);
        Ui.button(ctx, tr, "Close Phone", 10, y, Ui.W - 20, 22, Theme.DANGER, Theme.TEXT, hover3);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int y = 56 + 62 + 62;
        if (hit(mx, my, 10, y, Ui.W - 20, 22)) { SoundSynth.click(); phone.push(new NotificationsApp()); return true; }
        y += 28;
        if (hit(mx, my, 10, y, Ui.W - 20, 22)) { SoundSynth.click(); phone.push(new AboutApp()); return true; }
        y += 28;
        if (hit(mx, my, 10, y, Ui.W - 20, 22)) { SoundSynth.back(); phone.onClose(); return true; }
        return false;
    }
}
