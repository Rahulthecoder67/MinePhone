package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ContactsApp extends App {
    private final TextField search = new TextField("Search player name", 20);
    private final TextField addField = new TextField("Add exact player name", 20);
    private int scroll = 0;

    @Override
    public String title() {
        return "Contacts";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("contacts_list", new JsonObject());
        MinePhoneClient.send("players_online", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Contacts", ClientState.contacts.size() + " friends");
        addField.render(ctx, tr, 10, 54, Ui.W - 70, 20);
        boolean hAdd = hit(mx, my, Ui.W - 56, 54, 46, 20);
        Ui.button(ctx, tr, "Add", Ui.W - 56, 54, 46, 20, Theme.ACCENT, Theme.TEXT, hAdd);
        search.render(ctx, tr, 10, 78, Ui.W - 20, 18);

        String q = search.text.toLowerCase().trim();
        JsonArray arr = ClientState.contacts;
        Ui.text(ctx, tr, "Friends", 12, 102, Theme.ACCENT2);
        int y = 114;
        for (int i = 0; i < arr.size() && y < Ui.CONTENT_BOTTOM - 80; i++) {
            JsonObject c = arr.get(i).getAsJsonObject();
            String name = c.get("name").getAsString();
            if (!q.isEmpty() && !name.toLowerCase().contains(q)) continue;
            boolean online = c.get("online").getAsBoolean();
            boolean blocked = c.get("blocked").getAsBoolean();
            Ui.card(ctx, 10, y, Ui.W - 20, 30, Theme.CARD, false);
            Ui.rect(ctx, 16, y + 11, 6, 6, online ? Theme.OK : Theme.MUTED);
            Ui.trimText(ctx, tr, name + (blocked ? " [BLOCKED]" : ""), 28, y + 5, 110, blocked ? Theme.DANGER : Theme.TEXT);
            Ui.text(ctx, tr, online ? "online" : "offline", 28, y + 17, online ? Theme.OK : Theme.MUTED);
            boolean hMsg = hit(mx, my, 142, y + 5, 30, 20);
            boolean hBlk = hit(mx, my, 176, y + 5, 30, 20);
            boolean hRem = hit(mx, my, 210, y + 5, 30, 20);
            Ui.button(ctx, tr, "Msg", 142, y + 5, 30, 20, Theme.ACCENT, Theme.TEXT, hMsg);
            Ui.button(ctx, tr, blocked ? "Unb" : "Blk", 176, y + 5, 30, 20, blocked ? Theme.OK : Theme.WARN, 0xFF111111, hBlk);
            Ui.button(ctx, tr, "Del", 210, y + 5, 30, 20, Theme.CARD2, Theme.TEXT, hRem);
            y += 34;
        }

        // Online players discover
        int oy = Math.max(y + 4, Ui.CONTENT_BOTTOM - 90);
        Ui.text(ctx, tr, "Online players (tap to add)", 12, oy, Theme.ACCENT2);
        int px = 12, py = oy + 14;
        JsonArray pls = ClientState.onlinePlayers;
        for (int i = 0; i < pls.size() && i < 12; i++) {
            String name = pls.get(i).getAsJsonObject().get("name").getAsString();
            int w = tr.width(name) + 12;
            if (px + w > Ui.W - 10) { px = 12; py += 22; if (py > Ui.CONTENT_BOTTOM - 18) break; }
            boolean h = hit(mx, my, px, py, w, 18);
            Ui.button(ctx, tr, name, px, py, w, 18, Theme.CARD2, Theme.TEXT, h);
            px += w + 6;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        addField.click(mx, my, 10, 54, Ui.W - 70, 20);
        search.click(mx, my, 10, 78, Ui.W - 20, 18);
        if (hit(mx, my, Ui.W - 56, 54, 46, 20)) {
            if (!addField.text.trim().isEmpty()) {
                JsonObject o = new JsonObject();
                o.addProperty("name", addField.text.trim());
                MinePhoneClient.send("contacts_add", o);
                addField.set("");
                SoundSynth.click();
            }
            return true;
        }
        String q = search.text.toLowerCase().trim();
        JsonArray arr = ClientState.contacts;
        int y = 114;
        for (int i = 0; i < arr.size() && y < Ui.CONTENT_BOTTOM - 80; i++) {
            JsonObject c = arr.get(i).getAsJsonObject();
            String name = c.get("name").getAsString();
            if (!q.isEmpty() && !name.toLowerCase().contains(q)) continue;
            String uuid = c.get("uuid").getAsString();
            boolean blocked = c.get("blocked").getAsBoolean();
            if (hit(mx, my, 142, y + 5, 30, 20)) {
                SoundSynth.click();
                phone.push(new ChatApp(uuid, name));
                return true;
            }
            if (hit(mx, my, 176, y + 5, 30, 20)) {
                JsonObject o = new JsonObject();
                o.addProperty("uuid", uuid);
                o.addProperty("blocked", !blocked);
                MinePhoneClient.send("contact_block", o);
                SoundSynth.click();
                return true;
            }
            if (hit(mx, my, 210, y + 5, 30, 20)) {
                JsonObject o = new JsonObject();
                o.addProperty("uuid", uuid);
                MinePhoneClient.send("contacts_remove", o);
                SoundSynth.click();
                return true;
            }
            y += 34;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return addField.keyPressed(keyCode) || search.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return addField.charTyped(chr) || search.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return addField.focused || search.focused;
    }
}
