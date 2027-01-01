package dev.minephone.client.gui;

import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Base64;

public class PhotoViewApp extends App {
    private final String photoId;
    private final long time;
    private final String sender;
    private final boolean canDelete;

    public PhotoViewApp(String photoId, long time, String sender) {
        this.photoId = photoId;
        this.time = time;
        this.sender = sender;
        this.canDelete = "You".equals(sender);
    }

    @Override
    public String title() {
        return "Photo";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        if (!ImageCache.has("photo_" + photoId) && ClientState.photoCache.containsKey(photoId)) {
            ImageCache.get("photo_" + photoId, ClientState.photoCache.get(photoId));
        }
        if (!ImageCache.has("photo_" + photoId)) fetch();
    }

    private void fetch() {
        JsonObject o = new JsonObject();
        o.addProperty("id", photoId);
        MinePhoneClient.send("photo_get", o);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Photo", "");
        byte[] bytes = ClientState.photoCache.get(photoId);
        if (bytes != null && !ImageCache.has("photo_" + photoId)) {
            ImageCache.get("photo_" + photoId, bytes);
        }
        Ui.rect(ctx, 10, 56, Ui.W - 20, 240, 0xFF05080C);
        if (ImageCache.has("photo_" + photoId)) {
            ImageCache.drawFit(ctx, "photo_" + photoId, 10, 56, Ui.W - 20, 240);
        } else {
            Ui.center(ctx, tr, "Loading photo...", Ui.W / 2, 170, Theme.MUTED);
        }
        Ui.text(ctx, tr, "From: " + sender, 14, 304, Theme.TEXT);
        Ui.text(ctx, tr, Ui.date(time), 14, 316, Theme.MUTED);

        boolean hSend = hit(mx, my, 10, 340, 110, 22);
        boolean hRetake = hit(mx, my, 130, 340, 110, 22);
        Ui.button(ctx, tr, "Send to...", 10, 340, 110, 22, Theme.ACCENT, Theme.TEXT, hSend);
        Ui.button(ctx, tr, "Retake", 130, 340, 110, 22, Theme.CARD2, Theme.TEXT, hRetake);

        boolean hSave = hit(mx, my, 10, 368, 110, 22);
        Ui.button(ctx, tr, "Save", 10, 368, 110, 22, Theme.OK, 0xFF06281F, hSave);
        if (canDelete) {
            boolean hDel = hit(mx, my, 130, 368, 110, 22);
            Ui.button(ctx, tr, "Delete", 130, 368, 110, 22, Theme.DANGER, Theme.TEXT, hDel);
        } else {
            boolean hShare = hit(mx, my, 130, 368, 110, 22);
            Ui.button(ctx, tr, "Close", 130, 368, 110, 22, Theme.CARD2, Theme.TEXT, hShare);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hit(mx, my, 10, 340, 110, 22)) { SoundSynth.click(); CameraAccess.reset(); CameraAccess.pendingTarget = "gallery"; phone.push(new SendPhotoApp(photoId)); return true; }
        if (hit(mx, my, 130, 340, 110, 22)) { SoundSynth.click(); phone.push(new CameraApp()); return true; }
        if (hit(mx, my, 10, 368, 110, 22)) {
            SoundSynth.success();
            ClientState.pushToast("Photo already saved on server (Gallery)", System.currentTimeMillis());
            return true;
        }
        if (canDelete && hit(mx, my, 130, 368, 110, 22)) {
            JsonObject o = new JsonObject();
            o.addProperty("id", photoId);
            MinePhoneClient.send("photo_delete", o);
            SoundSynth.click();
            phone.back();
            return true;
        }
        if (!canDelete && hit(mx, my, 130, 368, 110, 22)) { phone.back(); return true; }
        return false;
    }
}
