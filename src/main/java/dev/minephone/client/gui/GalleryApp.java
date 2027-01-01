package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Base64;

public class GalleryApp extends App {
    private int scroll = 0;

    @Override
    public String title() {
        return "Gallery";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("gallery_get", new JsonObject());
        CameraAccess.reset();
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Gallery", ClientState.gallery.size() + " photos");
        JsonArray photos = ClientState.gallery;
        if (photos == null || photos.size() == 0) {
            Ui.center(ctx, tr, "No photos yet", Ui.W / 2, 160, Theme.MUTED);
            Ui.center(ctx, tr, "Open Camera to capture the world", Ui.W / 2, 176, Theme.MUTED);
            boolean h = hit(mx, my, 60, 210, Ui.W - 120, 24);
            Ui.button(ctx, tr, "Open Camera", 60, 210, Ui.W - 120, 24, Theme.ACCENT, Theme.TEXT, h);
            return;
        }
        int cols = 3;
        int tile = 70;
        int gap = 6;
        int startX = (Ui.W - (cols * tile + (cols - 1) * gap)) / 2;
        int startY = 56 - scroll;
        for (int i = 0; i < photos.size(); i++) {
            JsonObject p = photos.get(i).getAsJsonObject();
            int col = i % cols;
            int row = i / cols;
            int x = startX + col * (tile + gap);
            int y = startY + row * (tile + gap) + 4;
            if (y + tile < 48 || y > Ui.CONTENT_BOTTOM) continue;
            String id = p.get("id").getAsString();
            boolean hover = hit(mx, my, x, y, tile, tile);
            Ui.card(ctx, x, y, tile, tile, Theme.CARD, hover);
            if (ImageCache.has("photo_" + id)) {
                ImageCache.drawFill(ctx, "photo_" + id, x + 3, y + 3, tile - 6, tile - 6);
            } else {
                Ui.center(ctx, tr, "loading", x + tile / 2, y + tile / 2 - 4, Theme.MUTED);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (ClientState.gallery.size() == 0) {
            if (hit(mx, my, 60, 210, Ui.W - 120, 24)) { phone.push(new CameraApp()); return true; }
            return false;
        }
        int cols = 3, tile = 70, gap = 6;
        int startX = (Ui.W - (cols * tile + (cols - 1) * gap)) / 2;
        int startY = 56 - scroll;
        for (int i = 0; i < ClientState.gallery.size(); i++) {
            JsonObject p = ClientState.gallery.get(i).getAsJsonObject();
            int col = i % cols, row = i / cols;
            int x = startX + col * (tile + gap);
            int y = startY + row * (tile + gap) + 4;
            if (hit(mx, my, x, y, tile, tile)) {
                SoundSynth.click();
                phone.push(new PhotoViewApp(p.get("id").getAsString(), p.get("t").getAsLong(), "You"));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int rows = (ClientState.gallery.size() + 2) / 3;
        int maxScroll = Math.max(0, rows * 76 - (Ui.CONTENT_BOTTOM - 60));
        scroll = (int) Math.max(0, Math.min(maxScroll, scroll - amount * 18));
        return true;
    }
}
