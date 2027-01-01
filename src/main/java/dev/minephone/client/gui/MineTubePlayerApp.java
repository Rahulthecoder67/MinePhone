package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Base64;

/** Plays a MineTube clip (animated PNG frame sequence) with likes, comments, views and delete. */
public class MineTubePlayerApp extends App {
    private final String id;
    private int frame = 0;
    private long lastAdvance = 0L;
    private int loadedFrame = -1;
    private boolean viewSent = false;
    private boolean liked = false;
    private final TextField comment = new TextField("Add a comment...", 120);
    private JsonObject detail() {
        if (ClientState.mtDetail.has("id") && ClientState.mtDetail.get("id").getAsString().equals(id)) return ClientState.mtDetail;
        return null;
    }

    public MineTubePlayerApp(String id) {
        this.id = id;
    }

    @Override
    public String title() {
        return "Video";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("frame", 0);
        MinePhoneClient.send("minetube_detail", o);
        if (!viewSent) {
            viewSent = true;
            JsonObject v = new JsonObject();
            v.addProperty("id", id);
            MinePhoneClient.send("minetube_view", v);
        }
    }

    @Override
    public void tick() {
        long now = System.currentTimeMillis();
        JsonObject d = detail();
        if (d == null) return;
        int count = d.has("frameCount") ? d.get("frameCount").getAsInt() : 1;
        if (now - lastAdvance > 450L) {
            lastAdvance = now;
            frame = (frame + 1) % Math.max(1, count);
            if (frame != loadedFrame) {
                JsonObject o = new JsonObject();
                o.addProperty("id", id);
                o.addProperty("frame", frame);
                MinePhoneClient.send("minetube_detail", o);
            }
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        JsonObject d = detail();
        Ui.topBar(ctx, tr, "MineTube", "Player");
        Ui.rect(ctx, 10, 56, Ui.W - 20, 140, 0xFF05080C);
        if (d == null) {
            Ui.center(ctx, tr, "Loading...", Ui.W / 2, 120, Theme.MUTED);
            return;
        }
        String frameB64 = d.has("frame") ? d.get("frame").getAsString() : "";
        String key = "clip_" + id + "_" + frame;
        if (!frameB64.isEmpty() && !ImageCache.has(key)) {
            try {
                byte[] bytes = Base64.getDecoder().decode(frameB64);
                ImageCache.get(key, bytes);
                loadedFrame = frame;
            } catch (Exception ignored) {
            }
        }
        if (ImageCache.has(key)) {
            ImageCache.drawFit(ctx, key, 10, 56, Ui.W - 20, 140);
        } else {
            Ui.center(ctx, tr, "Decoding frame " + (frame + 1) + "/" + (d.has("frameCount") ? d.get("frameCount").getAsInt() : 1), Ui.W / 2, 120, Theme.MUTED);
        }
        // play indicator bar
        int fc = d.has("frameCount") ? d.get("frameCount").getAsInt() : 1;
        Ui.rect(ctx, 12, 190, (int) ((Ui.W - 24) * ((frame + 1) / (float) Math.max(1, fc))), 3, Theme.DANGER);

        Ui.trimText(ctx, tr, d.get("title").getAsString(), 12, 200, Ui.W - 24, Theme.TEXT);
        Ui.text(ctx, tr, d.get("ownerName").getAsString() + "  " + d.get("views").getAsInt() + " views", 12, 212, Theme.MUTED);
        Ui.wrapText(ctx, tr, d.get("desc").getAsString(), 12, 224, Ui.W - 24, Theme.MUTED, 2);

        boolean hLike = hit(mx, my, 10, 246, 70, 20);
        boolean hDel = hit(mx, my, 86, 246, 70, 20);
        boolean hRep = hit(mx, my, 162, 246, 78, 20);
        Ui.button(ctx, tr, "Like " + d.get("likeCount").getAsInt(), 10, 246, 70, 20, liked ? Theme.PINK : Theme.CARD2, Theme.TEXT, hLike);
        Ui.button(ctx, tr, "Delete", 86, 246, 70, 20, Theme.DANGER, Theme.TEXT, hDel);
        Ui.button(ctx, tr, "Report", 162, 246, 78, 20, Theme.WARN, 0xFF111111, hRep);

        Ui.text(ctx, tr, "Comments", 12, 276, Theme.ACCENT2);
        JsonArray cs = d.has("comments") ? d.getAsJsonArray("comments") : new JsonArray();
        int y = 288;
        for (int i = cs.size() - 1; i >= 0 && y < 384; i--) {
            JsonObject c = cs.get(i).getAsJsonObject();
            Ui.trimText(ctx, tr, c.get("name").getAsString() + ": " + c.get("text").getAsString(), 12, y, Ui.W - 24, Theme.MUTED);
            y += 11;
        }
        comment.render(ctx, tr, 10, 396, Ui.W - 66, 20);
        boolean hs = hit(mx, my, Ui.W - 50, 396, 40, 20);
        Ui.button(ctx, tr, "Post", Ui.W - 50, 396, 40, 20, Theme.ACCENT, Theme.TEXT, hs);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        comment.click(mx, my, 10, 396, Ui.W - 66, 20);
        if (hit(mx, my, 10, 246, 70, 20)) {
            liked = !liked;
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            MinePhoneClient.send("minetube_like", o);
            SoundSynth.click();
            return true;
        }
        if (hit(mx, my, 86, 246, 70, 20)) {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            MinePhoneClient.send("minetube_delete", o);
            SoundSynth.click();
            phone.back();
            return true;
        }
        if (hit(mx, my, 162, 246, 78, 20)) {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("reason", "inappropriate");
            MinePhoneClient.send("minetube_report", o);
            SoundSynth.click();
            return true;
        }
        if (hit(mx, my, Ui.W - 50, 396, 40, 20)) {
            if (!comment.text.trim().isEmpty()) {
                JsonObject o = new JsonObject();
                o.addProperty("id", id);
                o.addProperty("text", comment.text.trim());
                MinePhoneClient.send("minetube_comment", o);
                comment.set("");
                SoundSynth.click();
                // refresh detail
                JsonObject r = new JsonObject();
                r.addProperty("id", id);
                r.addProperty("frame", frame);
                MinePhoneClient.send("minetube_detail", r);
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return comment.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return comment.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return comment.focused;
    }
}
