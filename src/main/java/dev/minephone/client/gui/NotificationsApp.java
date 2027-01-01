package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class NotificationsApp extends App {
    @Override
    public String title() {
        return "Notifications";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("notif_list", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Notifications", ClientState.unread + " unread");
        JsonArray n = ClientState.notifs;
        if (n == null || n.size() == 0) {
            Ui.center(ctx, tr, "You're all caught up", Ui.W / 2, 160, Theme.MUTED);
            return;
        }
        int y = 56;
        for (int i = 0; i < n.size() && y < Ui.CONTENT_BOTTOM - 40; i++) {
            JsonObject o = n.get(i).getAsJsonObject();
            boolean unread = !o.get("read").getAsBoolean();
            Ui.card(ctx, 10, y, Ui.W - 20, 38, unread ? Theme.CARD : Theme.SURFACE, false);
            if (unread) Ui.rect(ctx, 10, y, 3, 38, Theme.ACCENT2);
            Ui.text(ctx, tr, "[" + o.get("app").getAsString().toUpperCase() + "]", 18, y + 5, Theme.ACCENT2);
            Ui.right(ctx, tr, Ui.timeAgo(o.get("t").getAsLong(), now), Ui.W - 16, y + 5, Theme.MUTED);
            Ui.trimText(ctx, tr, o.get("title").getAsString() + ": " + o.get("text").getAsString(), 18, y + 18, Ui.W - 36, Theme.TEXT);
            y += 42;
        }
        boolean hover = hit(mx, my, 40, Ui.CONTENT_BOTTOM - 32, Ui.W - 80, 22);
        Ui.button(ctx, tr, "Mark all read", 40, Ui.CONTENT_BOTTOM - 32, Ui.W - 80, 22, Theme.ACCENT, Theme.TEXT, hover);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hit(mx, my, 40, Ui.CONTENT_BOTTOM - 32, Ui.W - 80, 22)) {
            SoundSynth.click();
            MinePhoneClient.send("notif_read", new JsonObject());
            return true;
        }
        return false;
    }
}
