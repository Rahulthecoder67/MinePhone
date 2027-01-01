package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import dev.minephone.client.camera.LiveCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** In-game camera: live viewfinder, zoom (FOV), drag to look 360 degrees, real framebuffer capture. */
public class CameraApp extends App {
    private static final int MODE_PHOTO = 0, MODE_CLIP = 1;
    private static final int VX = 10, VY = 56, VW = 230, VH = 236;
    private int mode = MODE_PHOTO;
    private long flashUntil = 0L;
    private boolean recording = false;
    private int ticksSinceFrame = 0;
    private int framesTaken = 0;
    private boolean frameBusy = false;
    private final List<byte[]> capturedFrames = new ArrayList<>();
    private String status = "Drag = look around, scroll = zoom";
    private boolean hideOverlay = false;
    private int pendingCapture = -1;
    private boolean dragging = false;
    private double lastDragX = 0, lastDragY = 0;

    @Override
    public String title() {
        return "Camera";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        LiveCamera.active = true;
        LiveCamera.resetZoom();
        MinePhoneClient.send("hello", new JsonObject());
    }

    @Override
    public void onClose() {
        LiveCamera.active = false;
        LiveCamera.resetZoom();
        recording = false;
        dragging = false;
    }

    private LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    /** Rotates the player's look direction by a mouse delta (yaw 360, pitch clamped). */
    private void rotateCamera(double dx, double dy) {
        LocalPlayer p = player();
        if (p == null) return;
        float yaw = p.getYRot() + (float) (dx * 2.4);
        float pitch = p.getXRot() + (float) (dy * 2.0);
        if (pitch > 89.0f) pitch = 89.0f;
        if (pitch < -89.0f) pitch = -89.0f;
        p.setYRot(yaw);
        p.setXRot(pitch);
        p.setYHeadRot(yaw);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        boolean pointer = mx > VX && mx < VX + VW && my > VY && my < VY + VH;
        Ui.topBar(ctx, tr, "Camera", mode == MODE_PHOTO ? "PHOTO" : "CLIP");
        int vx = VX, vy = VY, vw = VW, vh = VH;
        if (!hideOverlay) {
            ctx.outline(vx, vy, vw, vh, Theme.ACCENT2);
            Ui.rect(ctx, vx, vy, 14, 2, Theme.ACCENT2);
            Ui.rect(ctx, vx, vy, 2, 14, Theme.ACCENT2);
            Ui.rect(ctx, vx + vw - 14, vy, 14, 2, Theme.ACCENT2);
            Ui.rect(ctx, vx + vw - 2, vy, 2, 14, Theme.ACCENT2);
            Ui.rect(ctx, vx, vy + vh - 2, 14, 2, Theme.ACCENT2);
            Ui.rect(ctx, vx, vy + vh - 14, 2, 14, Theme.ACCENT2);
            Ui.rect(ctx, vx + vw - 14, vy + vh - 2, 14, 2, Theme.ACCENT2);
            Ui.rect(ctx, vx + vw - 2, vy + vh - 14, 2, 14, Theme.ACCENT2);
            for (int i = 1; i < 3; i++) {
                Ui.rect(ctx, vx + vw * i / 3, vy, 1, vh, 0x22FFFFFF);
                Ui.rect(ctx, vx, vy + vh * i / 3, vw, 1, 0x22FFFFFF);
            }
            Ui.rect(ctx, vx + vw - 46, vy + 6, 40, 12, 0xAA000000);
            Ui.rect(ctx, vx + vw - 41, vy + 10, 4, 4, recording ? Theme.DANGER : Theme.OK);
            Ui.text(ctx, tr, recording ? "REC" : "LIVE", vx + vw - 34, vy + 8, recording ? Theme.DANGER : Theme.OK);
            int z = LiveCamera.getZoomPercent();
            Ui.rect(ctx, vx + 6, vy + 6, 42, 12, 0xAA000000);
            Ui.text(ctx, tr, z + "%", vx + 11, vy + 8, z > 100 ? Theme.WARN : Theme.TEXT);
            if (recording) Ui.rect(ctx, vx, vy, vw, vh, 0x22FF0000);
            if (now < flashUntil) Ui.rect(ctx, vx, vy, vw, vh, 0xAAFFFFFF);
            int cx = vx + vw / 2, cy = vy + vh / 2;
            Ui.rect(ctx, cx - 9, cy, 6, 1, 0xAAFFFFFF);
            Ui.rect(ctx, cx + 4, cy, 6, 1, 0xAAFFFFFF);
            Ui.rect(ctx, cx, cy - 9, 1, 6, 0xAAFFFFFF);
            Ui.rect(ctx, cx, cy + 4, 1, 6, 0xAAFFFFFF);
            if (pointer) {
                Ui.text(ctx, tr, dragging ? "LOOKING" : "DRAG TO LOOK", vx + 6, vy + vh - 14, 0xCCFFFFFF);
            }
        }

        Ui.button(ctx, tr, "Photo", 10, 300, 72, 20, mode == MODE_PHOTO ? Theme.ACCENT : Theme.CARD, Theme.TEXT, hit(mx, my, 10, 300, 72, 20));
        Ui.button(ctx, tr, "Clip", 88, 300, 72, 20, mode == MODE_CLIP ? Theme.ACCENT : Theme.CARD, Theme.TEXT, hit(mx, my, 88, 300, 72, 20));

        int cx = Ui.W / 2;
        boolean shHover = hit(mx, my, cx - 26, 328, 52, 52);
        int sc = mode == MODE_PHOTO ? Theme.ACCENT : Theme.DANGER;
        if (shHover) sc = Ui.brighten(sc, 18);
        Ui.rect(ctx, cx - 24, 330, 48, 48, sc);
        Ui.rect(ctx, cx - 20, 334, 40, 40, 0xFF05080C);
        Ui.rect(ctx, cx - 14, 340, 28, 28, sc);
        boolean hOut = hit(mx, my, 160, 304, 34, 18);
        boolean hIn = hit(mx, my, 196, 304, 44, 18);
        Ui.button(ctx, tr, "-", 160, 304, 32, 18, Theme.CARD2, Theme.TEXT, hOut);
        Ui.button(ctx, tr, "+", 196, 304, 44, 18, Theme.CARD2, Theme.TEXT, hIn);
        Ui.center(ctx, tr, mode == MODE_PHOTO ? "CAPTURE" : (recording ? "STOP & UPLOAD" : "RECORD"), cx, 392, Theme.MUTED);
        Ui.center(ctx, tr, status, Ui.W / 2, 406, Theme.MUTED);
        if (mode == MODE_CLIP) Ui.center(ctx, tr, "Frames: " + framesTaken + " / 8", Ui.W / 2, 418, Theme.MUTED);

        Ui.button(ctx, tr, "Gallery", 10, 432, 110, 22, Theme.CARD2, Theme.TEXT, hit(mx, my, 10, 432, 110, 22));
        Ui.button(ctx, tr, "Send to...", 130, 432, 110, 22, Theme.CARD2, Theme.TEXT, hit(mx, my, 130, 432, 110, 22));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cx = Ui.W / 2;
        if (hit(mx, my, 10, 300, 72, 20)) { mode = MODE_PHOTO; SoundSynth.click(); return true; }
        if (hit(mx, my, 88, 300, 72, 20)) { mode = MODE_CLIP; SoundSynth.click(); return true; }
        if (hit(mx, my, 160, 304, 32, 18)) { LiveCamera.zoomOut(); SoundSynth.click(); status = "Zoom " + LiveCamera.getZoomPercent() + "%"; return true; }
        if (hit(mx, my, 196, 304, 44, 18)) { LiveCamera.zoomIn(); SoundSynth.click(); status = "Zoom " + LiveCamera.getZoomPercent() + "%"; return true; }
        if (hit(mx, my, 10, 432, 110, 22)) { SoundSynth.click(); phone.push(new GalleryApp()); return true; }
        if (hit(mx, my, 130, 432, 110, 22)) { SoundSynth.click(); phone.push(new PhotoViewApp(GalleryApp.lastPhotoId(), 0, "You")); return true; }
        if (hit(mx, my, VX, VY, VW, VH)) {
            dragging = true;
            lastDragX = mx;
            lastDragY = my;
            return true;
        }
        if (hit(mx, my, cx - 26, 328, 52, 52)) {
            if (mode == MODE_PHOTO) {
                capturePhoto();
            } else if (!recording) {
                recording = true;
                capturedFrames.clear();
                framesTaken = 0;
                ticksSinceFrame = 0;
                status = "Recording clip...";
                SoundSynth.click();
            } else {
                recording = false;
                uploadClip();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, double dx, double dy) {
        if (dragging) {
            rotateCamera(mx - lastDragX, my - lastDragY);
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
        if (mx >= VX && mx <= VX + VW && my >= VY && my <= VY + VH) {
            if (amount > 0) LiveCamera.zoomIn(); else LiveCamera.zoomOut();
            status = "Zoom " + LiveCamera.getZoomPercent() + "%";
            return true;
        }
        return false;
    }

    /** Called every client tick while this app is open. */
    public void tick() {
        if (pendingCapture > 0) {
            pendingCapture--;
            if (pendingCapture == 0) {
                pendingCapture = -1;
                doCapturePhoto();
            }
        }
        if (!recording || frameBusy || framesTaken >= 8) return;
        ticksSinceFrame++;
        if (ticksSinceFrame < 10) return;
        ticksSinceFrame = 0;
        frameBusy = true;
        LiveCamera.captureViewfinder(200, png -> {
            if (png != null && recording) {
                capturedFrames.add(png);
                framesTaken++;
                status = "Recording... " + framesTaken + " frames";
            }
            frameBusy = false;
        });
    }

    private void capturePhoto() {
        SoundSynth.shutter();
        flashUntil = System.currentTimeMillis() + 180;
        hideOverlay = true;
        pendingCapture = 2;
        status = "Capturing...";
    }

    private void doCapturePhoto() {
        final String target = CameraAccess.pendingTarget == null ? "gallery" : CameraAccess.pendingTarget;
        final String caption = CameraAccess.pendingCaption == null ? "" : CameraAccess.pendingCaption;
        final String msgTo = CameraAccess.pendingMessageTo;
        LiveCamera.captureViewfinder(420, png -> {
            hideOverlay = false;
            if (png == null) {
                status = "Capture failed";
                SoundSynth.error();
                return;
            }
            status = "Saving photo (" + (png.length / 1024) + " KB)...";
            uploadPhoto(png, target, caption, msgTo);
        });
    }

    public static void uploadPhoto(byte[] png, String target, String caption, String msgTo) {
        String b64 = Base64.getEncoder().encodeToString(png);
        JsonObject meta = new JsonObject();
        meta.addProperty("target", target);
        meta.addProperty("caption", caption);
        if (msgTo != null) meta.addProperty("to", msgTo);
        JsonObject begin = new JsonObject();
        begin.addProperty("kind", "photo");
        begin.addProperty("total", b64.length());
        begin.add("meta", meta);
        MinePhoneClient.send("blob_begin", begin);
        int chunk = 16000;
        for (int i = 0; i < b64.length(); i += chunk) {
            JsonObject c = new JsonObject();
            c.addProperty("data", b64.substring(i, Math.min(b64.length(), i + chunk)));
            MinePhoneClient.send("blob_chunk", c);
        }
        MinePhoneClient.send("blob_end", new JsonObject());
        CameraAccess.reset();
    }

    private void uploadClip() {
        if (capturedFrames.isEmpty()) {
            status = "No frames captured";
            return;
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("title", "Minecraft clip");
        payload.addProperty("desc", "Recorded with MinePhone camera");
        JsonArray frames = new JsonArray();
        for (byte[] f : capturedFrames) frames.add("data:image/png;base64," + Base64.getEncoder().encodeToString(f));
        payload.add("frames", frames);
        String b64 = Base64.getEncoder().encodeToString(payload.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        JsonObject begin = new JsonObject();
        begin.addProperty("kind", "tube");
        begin.addProperty("total", b64.length());
        MinePhoneClient.send("blob_begin", begin);
        int chunk = 16000;
        for (int i = 0; i < b64.length(); i += chunk) {
            JsonObject c = new JsonObject();
            c.addProperty("data", b64.substring(i, Math.min(b64.length(), i + chunk)));
            MinePhoneClient.send("blob_chunk", c);
        }
        MinePhoneClient.send("blob_end", new JsonObject());
        status = "Clip uploaded to MineTube";
        capturedFrames.clear();
        framesTaken = 0;
    }
}
