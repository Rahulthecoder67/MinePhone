package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class MineTubeApp extends App {
    private final TextField search = new TextField("Search videos...", 40);
    private int scroll = 0;

    @Override
    public String title() {
        return "MineTube";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("minetube_feed", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "MineTube", "Clips");
        search.render(ctx, tr, 10, 54, Ui.W - 20, 20);
        boolean hSearch = hit(mx, my, 10, 78, Ui.W - 20, 18);
        Ui.button(ctx, tr, "Search", 10, 78, Ui.W - 20, 18, Theme.CARD2, Theme.TEXT, hSearch);

        JsonArray vids = ClientState.mtFeed.has("videos") ? ClientState.mtFeed.getAsJsonArray("videos") : new JsonArray();
        if (vids.size() == 0) {
            Ui.center(ctx, tr, "No videos yet", Ui.W / 2, 150, Theme.MUTED);
            Ui.center(ctx, tr, "Record a clip in Camera -> Clip", Ui.W / 2, 166, Theme.MUTED);
            return;
        }
        int y = 100 - scroll;
        for (int i = 0; i < vids.size(); i++) {
            JsonObject v = vids.get(i).getAsJsonObject();
            if (y + 54 > 96 && y < Ui.CONTENT_BOTTOM) {
                boolean hover = hit(mx, my, 10, y, Ui.W - 20, 50);
                Ui.card(ctx, 10, y, Ui.W - 20, 50, Theme.CARD, hover);
                Ui.rect(ctx, 16, y + 8, 54, 34, 0xFF05080C);
                // play triangle
                Ui.rect(ctx, 38, y + 17, 4, 16, Theme.DANGER);
                Ui.rect(ctx, 42, y + 19, 4, 12, Theme.DANGER);
                Ui.rect(ctx, 46, y + 21, 4, 8, Theme.DANGER);
                Ui.trimText(ctx, tr, v.get("title").getAsString(), 76, y + 6, 158, Theme.TEXT);
                Ui.text(ctx, tr, v.get("ownerName").getAsString() + " - " + v.get("views").getAsInt() + " views", 76, y + 19, Theme.MUTED);
                Ui.text(ctx, tr, "Like " + v.get("likeCount").getAsInt() + "  Comments " + v.get("commentCount").getAsInt() + "  " + v.get("frameCount").getAsInt() + " frames", 76, y + 32, Theme.MUTED);
            }
            y += 54;
        }
    }

    @Override
    public void tick() {
        // nothing
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll = (int) Math.max(0, Math.min(1000, scroll - amount * 18));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        search.click(mx, my, 10, 54, Ui.W - 20, 20);
        if (hit(mx, my, 10, 78, Ui.W - 20, 18)) {
            SoundSynth.click();
            JsonObject o = new JsonObject();
            o.addProperty("query", search.text.trim());
            MinePhoneClient.send("minetube_feed", o);
            return true;
        }
        JsonArray vids = ClientState.mtFeed.has("videos") ? ClientState.mtFeed.getAsJsonArray("videos") : new JsonArray();
        int y = 100 - scroll;
        for (int i = 0; i < vids.size(); i++) {
            JsonObject v = vids.get(i).getAsJsonObject();
            if (y + 54 > 96 && y < Ui.CONTENT_BOTTOM && hit(mx, my, 10, y, Ui.W - 20, 50)) {
                SoundSynth.click();
                phone.push(new MineTubePlayerApp(v.get("id").getAsString()));
                return true;
            }
            y += 54;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return search.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return search.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return search.focused;
    }
}
