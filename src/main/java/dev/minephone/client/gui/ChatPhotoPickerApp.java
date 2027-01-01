package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Pick a Gallery photo or take a new one to send in a chat. */
public class ChatPhotoPickerApp extends App {
    private final String toUuid;
    private final String toName;

    public ChatPhotoPickerApp(String toUuid, String toName) {
        this.toUuid = toUuid;
        this.toName = toName;
    }

    @Override
    public String title() {
        return "Send Photo";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("gallery_get", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Photo to " + toName, "");
        boolean hCam = hit(mx, my, 10, 54, Ui.W - 20, 22);
        Ui.button(ctx, tr, "Take new photo", 10, 54, Ui.W - 20, 22, Theme.ACCENT, Theme.TEXT, hCam);
        Ui.text(ctx, tr, "Or pick from Gallery:", 12, 84, Theme.MUTED);
        JsonArray photos = ClientState.gallery;
        int cols = 3, tile = 70, gap = 6;
        int startX = (Ui.W - (cols * tile + (cols - 1) * gap)) / 2;
        for (int i = 0; i < photos.size(); i++) {
            JsonObject p = photos.get(i).getAsJsonObject();
            int col = i % cols, row = i / cols;
            int x = startX + col * (tile + gap);
            int y = 100 + row * (tile + gap);
            if (y + tile > Ui.CONTENT_BOTTOM) break;
            String id = p.get("id").getAsString();
            Ui.card(ctx, x, y, tile, tile, Theme.CARD, hit(mx, my, x, y, tile, tile));
            if (ImageCache.has("photo_" + id)) ImageCache.drawFill(ctx, "photo_" + id, x + 3, y + 3, tile - 6, tile - 6);
            else {
                if (ClientState.photoCache.containsKey(id)) ImageCache.get("photo_" + id, ClientState.photoCache.get(id));
                else {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    MinePhoneClient.send("photo_get", o);
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hit(mx, my, 10, 54, Ui.W - 20, 22)) {
            SoundSynth.click();
            phone.push(new CameraApp());
            return true;
        }
        JsonArray photos = ClientState.gallery;
        int cols = 3, tile = 70, gap = 6;
        int startX = (Ui.W - (cols * tile + (cols - 1) * gap)) / 2;
        for (int i = 0; i < photos.size(); i++) {
            int col = i % cols, row = i / cols;
            int x = startX + col * (tile + gap);
            int y = 100 + row * (tile + gap);
            if (y + tile > Ui.CONTENT_BOTTOM) break;
            if (hit(mx, my, x, y, tile, tile)) {
                JsonObject o = new JsonObject();
                o.addProperty("to", toUuid);
                o.addProperty("photoId", photos.get(i).getAsJsonObject().get("id").getAsString());
                MinePhoneClient.send("msg_send_photo", o);
                SoundSynth.success();
                phone.back();
                return true;
            }
        }
        return false;
    }
}
