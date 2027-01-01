package dev.minephone.client.gui;

import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Photo viewer with pinch-free zoom (buttons / scroll), drag-to-pan, retake, send and delete. */
public class PhotoViewApp extends App {
    private final String photoId;
    private final long time;
    private final String sender;
    private final boolean canDelete;
    private float zoom = 1.0f;
    private float panX = 0f, panY = 0f;
    private boolean dragging = false;
    private double lastDragX = 0, lastDragY = 0;

    private static final int VX = 10, VY = 56, VW = Ui.W - 20, VH = 240;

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

    private void drawZoomed(GuiGraphicsExtractor ctx) {
        Identifier id = ImageCache.id("photo_" + photoId);
        if (id == null) return;
        int iw = ImageCache.width("photo_" + photoId), ih = ImageCache.height("photo_" + photoId);
        if (iw <= 0 || ih <= 0) return;
        float base = Math.min((float) VW / iw, (float) VH / ih);
        float dw = iw * base * zoom;
        float dh = ih * base * zoom;
        float maxPanX = Math.max(0f, (dw - VW) / 2f);
        float maxPanY = Math.max(0f, (dh - VH) / 2f);
        if (panX > maxPanX) panX = maxPanX;
        if (panX < -maxPanX) panX = -maxPanX;
        if (panY > maxPanY) panY = maxPanY;
        if (panY < -maxPanY) panY = -maxPanY;
        float dx = VX + (VW - dw) / 2f + panX;
        float dy = VY + (VH - dh) / 2f + panY;
        int cx = Math.max(VX, (int) Math.floor(dx));
        int cy = Math.max(VY, (int) Math.floor(dy));
        int cx2 = Math.min(VX + VW, (int) Math.ceil(dx + dw));
        int cy2 = Math.min(VY + VH, (int) Math.ceil(dy + dh));
        int cw = cx2 - cx, ch = cy2 - cy;
        if (cw <= 0 || ch <= 0) return;
        int u = Math.max(0, (int) Math.floor((cx - dx) / dw * iw));
        int v = Math.max(0, (int) Math.floor((cy - dy) / dh * ih));
        int w = Math.min(iw - u, (int) Math.ceil(cw / dw * iw) + 1);
        int h = Math.min(ih - v, (int) Math.ceil(ch / dh * ih) + 1);
        if (w <= 0 || h <= 0) return;
        ctx.blit(RenderPipelines.GUI_TEXTURED, id, cx, cy, (float) u, (float) v, cw, ch, w, h, iw, ih);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Photo", Math.round(zoom * 100) + "%");
        byte[] bytes = ClientState.photoCache.get(photoId);
        if (bytes != null && !ImageCache.has("photo_" + photoId)) {
            ImageCache.get("photo_" + photoId, bytes);
        }
        Ui.rect(ctx, VX, VY, VW, VH, 0xFF05080C);
        if (ImageCache.has("photo_" + photoId)) {
            drawZoomed(ctx);
        } else {
            Ui.center(ctx, tr, "Loading photo...", Ui.W / 2, 170, Theme.MUTED);
        }
        ctx.outline(VX, VY, VW, VH, Theme.BORDER);
        Ui.button(ctx, tr, "-", VX + 4, VY + 4, 22, 18, 0xCC000000, Theme.TEXT, hit(mx, my, VX + 4, VY + 4, 22, 18));
        Ui.button(ctx, tr, "+", VX + 28, VY + 4, 22, 18, 0xCC000000, Theme.TEXT, hit(mx, my, VX + 28, VY + 4, 22, 18));
        Ui.button(ctx, tr, "1:1", VX + 52, VY + 4, 26, 18, 0xCC000000, Theme.TEXT, hit(mx, my, VX + 52, VY + 4, 26, 18));
        Ui.button(ctx, tr, "x2", VX + 80, VY + 4, 24, 18, 0xCC000000, Theme.TEXT, hit(mx, my, VX + 80, VY + 4, 24, 18));
        if (zoom > 1.0f || panX != 0 || panY != 0) {
            Ui.button(ctx, tr, "Reset", VX + 106, VY + 4, 34, 18, 0xCC000000, Theme.ACCENT2, hit(mx, my, VX + 106, VY + 4, 34, 18));
        }
        if (zoom > 1.0f) {
            Ui.right(ctx, tr, "DRAG TO PAN", VX + VW - 6, VY + VH - 12, 0xAAFFFFFF);
        }

        Ui.text(ctx, tr, "From: " + sender, 14, 304, Theme.TEXT);
        Ui.text(ctx, tr, Ui.date(time), 14, 316, Theme.MUTED);

        Ui.button(ctx, tr, "Send to...", 10, 340, 110, 22, Theme.ACCENT, Theme.TEXT, hit(mx, my, 10, 340, 110, 22));
        Ui.button(ctx, tr, "Retake", 130, 340, 110, 22, Theme.CARD2, Theme.TEXT, hit(mx, my, 130, 340, 110, 22));

        Ui.button(ctx, tr, "Save", 10, 368, 110, 22, Theme.OK, 0xFF06281F, hit(mx, my, 10, 368, 110, 22));
        if (canDelete) {
            Ui.button(ctx, tr, "Delete", 130, 368, 110, 22, Theme.DANGER, Theme.TEXT, hit(mx, my, 130, 368, 110, 22));
        } else {
            Ui.button(ctx, tr, "Close", 130, 368, 110, 22, Theme.CARD2, Theme.TEXT, hit(mx, my, 130, 368, 110, 22));
        }
        Ui.center(ctx, tr, "Scroll or +/- to zoom, drag to pan", Ui.W / 2, 400, Theme.MUTED);
    }

    private void zoomTo(float z) {
        zoom = Math.max(1.0f, Math.min(4.0f, z));
        if (zoom <= 1.0f) {
            panX = 0;
            panY = 0;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hit(mx, my, VX + 4, VY + 4, 22, 18)) { zoomTo(zoom - 0.5f); SoundSynth.click(); return true; }
        if (hit(mx, my, VX + 28, VY + 4, 22, 18)) { zoomTo(zoom + 0.5f); SoundSynth.click(); return true; }
        if (hit(mx, my, VX + 52, VY + 4, 26, 18)) { zoomTo(1.0f); SoundSynth.click(); return true; }
        if (hit(mx, my, VX + 80, VY + 4, 24, 18)) { zoomTo(2.0f); SoundSynth.click(); return true; }
        if (hit(mx, my, VX + 106, VY + 4, 34, 18)) { zoom = 1.0f; panX = 0; panY = 0; SoundSynth.click(); return true; }
        if (hit(mx, my, VX, VY, VW, VH)) {
            if (zoom > 1.0f) {
                dragging = true;
                lastDragX = mx;
                lastDragY = my;
            }
            return true;
        }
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

    @Override
    public boolean mouseDragged(double mx, double my, double dx, double dy) {
        if (dragging) {
            panX += (float) (mx - lastDragX);
            panY += (float) (my - lastDragY);
            lastDragX = mx;
            lastDragY = my;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (hit(mx, my, VX, VY, VW, VH)) {
            zoomTo(zoom + (amount > 0 ? 0.5f : -0.5f));
            return true;
        }
        return false;
    }
}
