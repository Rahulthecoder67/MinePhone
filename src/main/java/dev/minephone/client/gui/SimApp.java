package dev.minephone.client.gui;

import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SimApp extends App {
    private int refreshTimer = 0;

    @Override
    public String title() {
        return "SIM Manager";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        JsonObject o = new JsonObject();
        MinePhoneClient.send("sim_info", o);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "SIM Manager", "DRX Network");
        JsonObject sim = ClientState.sim;
        boolean exists = sim != null && sim.has("exists") && sim.get("exists").getAsBoolean();
        Ui.card(ctx, 12, 58, Ui.W - 24, 86, Theme.CARD, false);
        if (!exists) {
            Ui.center(ctx, tr, "No SIM registered", Ui.W / 2, 86, Theme.MUTED);
            Ui.center(ctx, tr, "Reopen the phone to register", Ui.W / 2, 100, Theme.MUTED);
            return;
        }
        String status = sim.get("status").getAsString();
        boolean active = "ACTIVE".equals(status);
        // SIM card visual
        Ui.rect(ctx, 22, 68, 28, 22, 0xFFE2E8F0);
        Ui.rect(ctx, 42, 68, 8, 8, 0xFF94A3B8);
        Ui.rect(ctx, 32, 76, 12, 8, active ? Theme.OK : Theme.DANGER);
        Ui.text(ctx, tr, "Virtual SIM", 58, 68, Theme.MUTED);
        Ui.text(ctx, tr, "DRX-Mobile (Virtual)", 58, 80, Theme.TEXT);

        int y = 110;
        row(ctx, tr, "SIM ID", sim.get("simId").getAsString(), y); y += 18;
        row(ctx, tr, "Player", sim.get("name").getAsString(), y); y += 18;
        row(ctx, tr, "UUID", sim.get("uuid").getAsString().substring(0, 18) + "..", y); y += 18;
        row(ctx, tr, "Activated", Ui.date(sim.get("activatedAt").getAsLong()), y); y += 18;
        row(ctx, tr, "Status", status, y, active ? Theme.OK : Theme.DANGER); y += 26;

        Ui.card(ctx, 12, 156, Ui.W - 24, 70, Theme.SURFACE, false);
        Ui.text(ctx, tr, "Rules", 20, 164, Theme.ACCENT2);
        Ui.text(ctx, tr, "- One SIM per player UUID", 20, 178, Theme.MUTED);
        Ui.text(ctx, tr, "- No real carrier or SIM required", 20, 190, Theme.MUTED);
        Ui.text(ctx, tr, "- Blocked SIM cannot use DRX Bank", 20, 202, Theme.MUTED);

        if (!active) {
            Ui.card(ctx, 12, 240, Ui.W - 24, 40, Theme.alpha(Theme.DANGER, 0x40), false);
            Ui.center(ctx, tr, "SIM BLOCKED - contact an admin", Ui.W / 2, 256, Theme.DANGER);
        }

        Ui.button(ctx, tr, "Refresh", 12, 300, Ui.W - 24, 22, Theme.ACCENT, Theme.TEXT, hit(mx, my, 12, 300, Ui.W - 24, 22));
    }

    private void row(GuiGraphicsExtractor ctx, Font tr, String k, String v, int y) {
        row(ctx, tr, k, v, y, Theme.TEXT);
    }

    private void row(GuiGraphicsExtractor ctx, Font tr, String k, String v, int y, int vc) {
        Ui.text(ctx, tr, k, 18, y, Theme.MUTED);
        Ui.right(ctx, tr, v, Ui.W - 18, y, vc);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hit(mx, my, 12, 300, Ui.W - 24, 22)) {
            SoundSynth.click();
            MinePhoneClient.send("sim_info", new JsonObject());
            return true;
        }
        return false;
    }
}
