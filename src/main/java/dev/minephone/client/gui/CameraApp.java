package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import dev.minephone.client.camera.LiveCamera;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** In-game camera: live Minecraft world viewfinder and real framebuffer captures. */
public class CameraApp extends App {
    private static final int MODE_PHOTO = 0, MODE_CLIP = 1;
    private int mode = MODE_PHOTO;
    private long flashUntil = 0L;
    private boolean recording = false;
    private int ticksSinceFrame = 0;
    private int framesTaken = 0;
    private boolean frameBusy = false;
    private final List<byte[]> capturedFrames = new ArrayList<>();
    private String status = "Ready";

    @Override
    public String title() {
        return "Camera";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        LiveCamera.active = true;
        MinePhoneClient.send("hello", new JsonObject());
    }

    @Override
    public void onClose() {
        LiveCamera.active = false;
        recording = false;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Camera", mode == MODE_PHOTO ? "PHOTO" : "CLIP");
        int vx = 10, vy = 56, vw = Ui.W - 20, vh = 236;

        // Live view finder: re-renders the transparent GUI on top of the world every frame.
        // The phone screen is drawn with a transparent viewfinder cutout by PhoneScreen
        // when this app is active, so the world shows through and updates in real time.
        ctx.outline(vx, vy, vw, vh, Theme.ACCENT2);
        // corner brackets
        Ui.rect(ctx, vx, vy, 14, 2, Theme.ACCENT2);
        Ui.rect(ctx, vx, vy, 2, 14, Theme.ACCENT2);
        Ui.rect(ctx, vx + vw - 14, vy, 14, 2, Theme.ACCENT2);
        Ui.rect(ctx, vx + vw - 2, vy, 2, 14, Theme.ACCENT2);
        Ui.rect(ctx, vx, vy + vh - 2, 14, 2, Theme.ACCENT2);
        Ui.rect(ctx, vx, vy + vh - 14, 2, 14, Theme.ACCENT2);
        Ui.rect(ctx, vx + vw - 14, vy + vh - 2, 14, 2, Theme.ACCENT2);
        Ui.rect(ctx, vx + vw - 2, vy + vh - 14, 2, 14, Theme.ACCENT2);

        // rule-of-thirds grid
        for (int i = 1; i < 3; i++) {
            Ui.rect(ctx, vx + vw * i / 3, vy, 1, vh, 0x22FFFFFF);
            Ui.rect(ctx, vx, vy + vh * i / 3, vw, 1, 0x22FFFFFF);
        }
        // REC / LIVE badge
        Ui.rect(ctx, vx + vw - 46, vy + 6, 40, 12, 0xAA000000);
        Ui.rect(ctx, vx + vw - 41, vy + 10, 4, 4, recording ? Theme.DANGER : Theme.OK);
        Ui.text(ctx, tr, recording ? "REC" : "LIVE", vx + vw - 34, vy + 8, recording ? Theme.DANGER : Theme.OK);

        if (now < flashUntil) {
            Ui.rect(ctx, vx, vy, vw, vh, 0xAAFFFFFF);
        }
        int cx = vx + vw / 2, cy = vy + vh / 2;
        Ui.rect(ctx, cx - 9, cy, 6, 1, 0xAAFFFFFF);
        Ui.rect(ctx, cx + 4, cy, 6, 1, 0xAAFFFFFF);
        Ui.rect(ctx, cx, cy - 9, 1, 6, 0xAAFFFFFF);
        Ui.rect(ctx, cx, cy + 4, 1, 6, 0xAAFFFFFF);

        Ui.button(ctx, tr, "Photo", 10, 300, 72, 20, mode == MODE_PHOTO ? Theme.ACCENT : Theme.CARD, Theme.TEXT, hit(mx, my, 10, 300, 72, 20));
        Ui.button(ctx, tr, "Clip", 88, 300, 72, 20, mode == MODE_CLIP ? Theme.ACCENT : Theme.CARD, Theme.TEXT, hit(mx, my, 88, 300, 72, 20));

        boolean shHover = hit(mx, my, cx - 26, 328, 52, 52);
        int sc = mode == MODE_PHOTO ? Theme.ACCENT : Theme.DANGER;
        if (shHover) sc = Ui.brighten(sc, 18);
        Ui.rect(ctx, cx - 24, 330, 48, 48, sc);
        Ui.rect(ctx, cx - 20, 334, 40, 40, 0xFF05080C);
        Ui.rect(ctx, cx - 14, 340, 28, 28, sc);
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
        if (hit(mx, my, 10, 432, 110, 22)) { SoundSynth.click(); phone.push(new GalleryApp()); return true; }
        if (hit(mx, my, 130, 432, 110, 22)) { SoundSynth.click(); phone.push(new SendPhotoApp()); return true; }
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

    /** Called every client tick while this app is open. */
    public void tick() {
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
        flashUntil = System.currentTimeMillis() + 140;
        status = "Capturing...";
        final String target = CameraAccess.pendingTarget == null ? "gallery" : CameraAccess.pendingTarget;
        final String caption = CameraAccess.pendingCaption == null ? "" : CameraAccess.pendingCaption;
        final String msgTo = CameraAccess.pendingMessageTo;
        LiveCamera.captureViewfinder(420, png -> {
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
