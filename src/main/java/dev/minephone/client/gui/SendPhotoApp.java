package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SendPhotoApp extends App {
    private final String preselectedPhotoId;
    private int selectedPhoto = -1;

    public SendPhotoApp() {
        this(null);
    }

    public SendPhotoApp(String preselectedPhotoId) {
        this.preselectedPhotoId = preselectedPhotoId;
    }

    @Override
    public String title() {
        return "Send Photo";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("gallery_get", new JsonObject());
        MinePhoneClient.send("gallery_send_targets", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Send Photo", "Pick photo -> player");
        // Photo row
        Ui.text(ctx, tr, "1. Choose photo (from Gallery)", 12, 56, Theme.ACCENT2);
        JsonArray photos = ClientState.gallery;
        int px = 12;
        for (int i = 0; i < photos.size() && i < 5; i++) {
            JsonObject p = photos.get(i).getAsJsonObject();
            String id = p.get("id").getAsString();
            boolean sel = selectedPhoto == i || (selectedPhoto < 0 && preselectedPhotoId != null && preselectedPhotoId.equals(id));
            Ui.card(ctx, px, 70, 42, 42, sel ? Theme.ACCENT : Theme.CARD, hit(mx, my, px, 70, 42, 42));
            if (ImageCache.has("photo_" + id)) ImageCache.drawFill(ctx, "photo_" + id, px + 3, 73, 36, 36);
            px += 46;
        }
        if (photos.size() == 0) Ui.text(ctx, tr, "No photos. Take one in Camera first.", 12, 80, Theme.MUTED);

        Ui.text(ctx, tr, "2. Choose player", 12, 124, Theme.ACCENT2);
        JsonArray players = ClientState.onlinePlayers;
        int y = 138;
        for (int i = 0; i < players.size() && y < Ui.CONTENT_BOTTOM - 40; i++) {
            JsonObject pl = players.get(i).getAsJsonObject();
            String name = pl.get("name").getAsString();
            boolean hover = hit(mx, my, 12, y, Ui.W - 24, 22);
            Ui.card(ctx, 12, y, Ui.W - 24, 22, Theme.CARD, hover);
            Ui.text(ctx, tr, name, 20, y + 7, Theme.TEXT);
            Ui.right(ctx, tr, "Send", Ui.W - 20, y + 7, Theme.ACCENT2);
            y += 26;
        }
        if (players.size() == 0) Ui.text(ctx, tr, "No other online players right now", 12, 150, Theme.MUTED);
        Ui.text(ctx, tr, "Recipient must be online and have you unblocked.", 12, Ui.CONTENT_BOTTOM - 32, Theme.MUTED);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        JsonArray photos = ClientState.gallery;
        int px = 12;
        for (int i = 0; i < photos.size() && i < 5; i++) {
            if (hit(mx, my, px, 70, 42, 42)) {
                selectedPhoto = i;
                SoundSynth.click();
                return true;
            }
            px += 46;
        }
        JsonArray players = ClientState.onlinePlayers;
        int y = 138;
        String photoId = null;
        if (selectedPhoto >= 0 && selectedPhoto < photos.size()) {
            photoId = photos.get(selectedPhoto).getAsJsonObject().get("id").getAsString();
        } else if (preselectedPhotoId != null) {
            photoId = preselectedPhotoId;
        }
        for (int i = 0; i < players.size() && y < Ui.CONTENT_BOTTOM - 40; i++) {
            JsonObject pl = players.get(i).getAsJsonObject();
            if (hit(mx, my, 12, y, Ui.W - 24, 22)) {
                if (photoId == null) {
                    SoundSynth.error();
                    ClientState.pushToast("Pick a photo first", System.currentTimeMillis());
                } else {
                    JsonObject o = new JsonObject();
                    o.addProperty("to", pl.get("uuid").getAsString());
                    o.addProperty("photoId", photoId);
                    MinePhoneClient.send("msg_send_photo", o);
                    SoundSynth.success();
                    phone.back();
                }
                return true;
            }
            y += 26;
        }
        return false;
    }
}
