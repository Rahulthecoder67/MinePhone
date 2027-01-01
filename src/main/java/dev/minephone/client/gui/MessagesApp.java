package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class MessagesApp extends App {
    @Override
    public String title() {
        return "Messages";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("contacts_list", new JsonObject());
        MinePhoneClient.send("players_online", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Messages", "Chats");
        JsonArray arr = ClientState.contacts;
        Ui.text(ctx, tr, "Start a chat", 12, 54, Theme.ACCENT2);
        int y = 68;
        for (int i = 0; i < arr.size() && y < Ui.CONTENT_BOTTOM - 80; i++) {
            JsonObject c = arr.get(i).getAsJsonObject();
            String name = c.get("name").getAsString();
            boolean online = c.get("online").getAsBoolean();
            boolean blocked = c.get("blocked").getAsBoolean();
            boolean hover = hit(mx, my, 10, y, Ui.W - 20, 30);
            Ui.card(ctx, 10, y, Ui.W - 20, 30, Theme.CARD, hover);
            Ui.text(ctx, tr, name, 18, y + 5, Theme.TEXT);
            Ui.text(ctx, tr, (online ? "online" : "offline") + (blocked ? " - blocked" : ""), 18, y + 17, online ? Theme.OK : Theme.MUTED);
            Ui.right(ctx, tr, "Open", Ui.W - 18, y + 11, Theme.ACCENT2);
            y += 34;
        }
        if (arr.size() == 0) {
            Ui.text(ctx, tr, "No contacts yet. Add players in Contacts.", 12, 72, Theme.MUTED);
        }
        // Online players quick chat
        int oy = Math.max(y + 8, Ui.CONTENT_BOTTOM - 84);
        Ui.text(ctx, tr, "Online now (tap to chat)", 12, oy, Theme.ACCENT2);
        int px = 12, py = oy + 14;
        JsonArray pls = ClientState.onlinePlayers;
        for (int i = 0; i < pls.size() && i < 12; i++) {
            JsonObject pl = pls.get(i).getAsJsonObject();
            String name = pl.get("name").getAsString();
            int w = tr.width(name) + 12;
            if (px + w > Ui.W - 10) { px = 12; py += 22; if (py > Ui.CONTENT_BOTTOM - 18) break; }
            boolean h = hit(mx, my, px, py, w, 18);
            Ui.button(ctx, tr, name, px, py, w, 18, Theme.CARD2, Theme.TEXT, h);
            px += w + 6;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        JsonArray arr = ClientState.contacts;
        int y = 68;
        for (int i = 0; i < arr.size() && y < Ui.CONTENT_BOTTOM - 80; i++) {
            JsonObject c = arr.get(i).getAsJsonObject();
            if (hit(mx, my, 10, y, Ui.W - 20, 30)) {
                SoundSynth.click();
                phone.push(new ChatApp(c.get("uuid").getAsString(), c.get("name").getAsString()));
                return true;
            }
            y += 34;
        }
        int oy = Math.max(y + 8, Ui.CONTENT_BOTTOM - 84);
        int px = 12, py = oy + 14;
        JsonArray pls = ClientState.onlinePlayers;
        for (int i = 0; i < pls.size() && i < 12; i++) {
            JsonObject pl = pls.get(i).getAsJsonObject();
            String name = pl.get("name").getAsString();
            int w = trWidth(name) + 12;
            if (px + w > Ui.W - 10) { px = 12; py += 22; if (py > Ui.CONTENT_BOTTOM - 18) break; }
            if (hit(mx, my, px, py, w, 18)) {
                JsonObject o = new JsonObject();
                o.addProperty("name", name);
                MinePhoneClient.send("contacts_add", o);
                SoundSynth.click();
                phone.push(new ChatApp(pl.get("uuid").getAsString(), name));
                return true;
            }
            px += w + 6;
        }
        return false;
    }

    private int trWidth(String s) {
        return net.minecraft.client.Minecraft.getInstance().font.width(s);
    }
}
