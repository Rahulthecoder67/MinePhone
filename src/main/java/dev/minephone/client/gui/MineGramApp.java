package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class MineGramApp extends App {
    private int scroll = 0;
    private final Set<String> requestedPhotos = new HashSet<>();
    private final Map<String, TextField> commentFields = new HashMap<>();
    private String activeCommentPost = null;

    @Override
    public String title() {
        return "MineGram";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("minegram_feed", new JsonObject());
        MinePhoneClient.send("minegram_profile", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "MineGram", "@" + profileName());
        // Profile header card
        JsonObject prof = ClientState.mgProfile != null ? ClientState.mgProfile : new JsonObject();
        Ui.card(ctx, 10, 54, Ui.W - 20, 46, Theme.CARD, false);
        Ui.rect(ctx, 18, 62, 30, 30, Theme.PINK);
        String avatar = prof.has("avatar") ? prof.get("avatar").getAsString() : "";
        if (!avatar.isEmpty()) {
            requestPhoto(avatar);
            if (ImageCache.has("photo_" + avatar)) ImageCache.drawFill(ctx, "photo_" + avatar, 18, 62, 30, 30);
        } else {
            Ui.center(ctx, tr, "@", 33, 73, Theme.TEXT);
        }
        Ui.text(ctx, tr, "@" + profileName(), 56, 62, Theme.TEXT);
        Ui.text(ctx, tr, (prof.has("followers") ? prof.get("followers").getAsInt() : 0) + " followers  " + (prof.has("posts") ? prof.get("posts").getAsInt() : 0) + " posts", 56, 74, Theme.MUTED);
        boolean hEdit = hit(mx, my, Ui.W - 58, 68, 42, 18);
        Ui.button(ctx, tr, "Edit", Ui.W - 58, 68, 42, 18, Theme.PINK, Theme.TEXT, hEdit);
        boolean hPost = hit(mx, my, 10, 106, Ui.W - 20, 20);
        Ui.button(ctx, tr, "+ New post (Camera -> MineGram)", 10, 106, Ui.W - 20, 20, Theme.ACCENT, Theme.TEXT, hPost);

        JsonArray posts = ClientState.mgFeed.has("posts") ? ClientState.mgFeed.getAsJsonArray("posts") : new JsonArray();
        int y = 132 - scroll;
        int top = 130, bottom = Ui.CONTENT_BOTTOM;
        String me = playerUuid();
        for (int i = 0; i < posts.size(); i++) {
            JsonObject p = posts.get(i).getAsJsonObject();
            int cardH = 190 + (p.getAsJsonArray("comments").size() > 0 ? Math.min(30, p.getAsJsonArray("comments").size() * 10) : 0);
            if (y + cardH < top || y > bottom) { y += cardH + 6; continue; }
            Ui.card(ctx, 10, y, Ui.W - 20, cardH, Theme.SURFACE, false);
            Ui.rect(ctx, 16, y + 6, 16, 16, Theme.PINK);
            Ui.text(ctx, tr, "@" + p.get("username").getAsString(), 36, y + 6, Theme.TEXT);
            Ui.right(ctx, tr, Ui.timeAgo(p.get("t").getAsLong(), now), Ui.W - 16, y + 6, Theme.MUTED);
            // photo
            String pid = p.get("photoId").getAsString();
            requestPhoto(pid);
            Ui.rect(ctx, 16, y + 26, Ui.W - 32, 100, 0xFF05080C);
            if (ImageCache.has("photo_" + pid)) ImageCache.drawFit(ctx, "photo_" + pid, 16, y + 26, Ui.W - 32, 100);
            else Ui.center(ctx, tr, "loading", Ui.W / 2, y + 72, Theme.MUTED);
            String caption = p.has("caption") ? p.get("caption").getAsString() : "";
            if (!caption.isEmpty()) Ui.trimText(ctx, tr, caption, 16, y + 130, Ui.W - 32, Theme.TEXT);
            boolean liked = p.get("liked").getAsBoolean();
            boolean hLike = hit(mx, my, 14, y + 144, 54, 16);
            boolean hCom = hit(mx, my, 72, y + 144, 60, 16);
            boolean mine = me.equals(p.get("owner").getAsString());
            boolean hDel = mine && hit(mx, my, Ui.W - 46, y + 144, 34, 16);
            Ui.button(ctx, tr, (liked ? "<3 " : "Like ") + p.get("likeCount").getAsInt(), 14, y + 144, 54, 16, liked ? Theme.PINK : Theme.CARD2, Theme.TEXT, hLike);
            Ui.button(ctx, tr, "Comment", 72, y + 144, 54, 16, Theme.CARD2, Theme.TEXT, hCom);
            if (mine) Ui.button(ctx, tr, "Del", Ui.W - 46, y + 144, 34, 16, Theme.DANGER, Theme.TEXT, hDel);
            // comments
            JsonArray cs = p.getAsJsonArray("comments");
            int cy = y + 163;
            for (int j = 0; j < cs.size() && j < 3; j++) {
                JsonObject c = cs.get(j).getAsJsonObject();
                Ui.trimText(ctx, tr, c.get("name").getAsString() + ": " + c.get("text").getAsString(), 16, cy, Ui.W - 32, Theme.MUTED);
                cy += 10;
            }
            if (activeCommentPost != null && activeCommentPost.equals(p.get("id").getAsString())) {
                TextField f = commentField(p.get("id").getAsString());
                f.render(ctx, tr, 16, y + cardH - 22, Ui.W - 70, 18);
                boolean hs = hit(mx, my, Ui.W - 52, y + cardH - 22, 36, 18);
                Ui.button(ctx, tr, "Send", Ui.W - 52, y + cardH - 22, 36, 18, Theme.ACCENT, Theme.TEXT, hs);
            }
            y += cardH + 6;
        }
        if (posts.size() == 0) Ui.center(ctx, tr, "No posts yet. Share a photo!", Ui.W / 2, 200, Theme.MUTED);
    }

    private String profileName() {
        if (ClientState.mgProfile != null && ClientState.mgProfile.has("username")) return ClientState.mgProfile.get("username").getAsString();
        return ClientState.playerName;
    }

    private TextField commentField(String postId) {
        return commentFields.computeIfAbsent(postId, k -> {
            TextField f = new TextField("Add a comment...", 120);
            return f;
        });
    }

    private void requestPhoto(String id) {
        if (id == null || id.isEmpty() || ImageCache.has("photo_" + id) || requestedPhotos.contains(id)) return;
        requestedPhotos.add(id);
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        MinePhoneClient.send("photo_get", o);
    }

    private static String playerUuid() {
        try { return net.minecraft.client.Minecraft.getInstance().player.getStringUUID(); } catch (Throwable t) { return ""; }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll = (int) Math.max(0, Math.min(2000, scroll - amount * 20));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hit(mx, my, Ui.W - 58, 68, 42, 18)) { SoundSynth.click(); phone.push(new MineGramEditApp()); return true; }
        if (hit(mx, my, 10, 106, Ui.W - 20, 20)) {
            SoundSynth.click();
            CameraAccess.reset();
            CameraAccess.pendingTarget = "minegram";
            phone.push(new CameraApp());
            return true;
        }
        JsonArray posts = ClientState.mgFeed.has("posts") ? ClientState.mgFeed.getAsJsonArray("posts") : new JsonArray();
        int y = 132 - scroll;
        String me = playerUuid();
        for (int i = 0; i < posts.size(); i++) {
            JsonObject p = posts.get(i).getAsJsonObject();
            int cardH = 190 + (p.getAsJsonArray("comments").size() > 0 ? Math.min(30, p.getAsJsonArray("comments").size() * 10) : 0);
            String id = p.get("id").getAsString();
            if (y + cardH >= 130 && y <= Ui.CONTENT_BOTTOM) {
                if (hit(mx, my, 14, y + 144, 54, 16)) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    MinePhoneClient.send("minegram_like", o);
                    SoundSynth.click();
                    return true;
                }
                if (hit(mx, my, 72, y + 144, 54, 16)) {
                    activeCommentPost = activeCommentPost != null && activeCommentPost.equals(id) ? null : id;
                    SoundSynth.click();
                    return true;
                }
                if (me.equals(p.get("owner").getAsString()) && hit(mx, my, Ui.W - 46, y + 144, 34, 16)) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    MinePhoneClient.send("minegram_delete", o);
                    SoundSynth.click();
                    return true;
                }
                if (activeCommentPost != null && activeCommentPost.equals(id)) {
                    commentField(id).click(mx, my, 16, y + cardH - 22, Ui.W - 70, 18);
                    if (hit(mx, my, Ui.W - 52, y + cardH - 22, 36, 18)) {
                        TextField f = commentField(id);
                        if (!f.text.trim().isEmpty()) {
                            JsonObject o = new JsonObject();
                            o.addProperty("id", id);
                            o.addProperty("text", f.text.trim());
                            MinePhoneClient.send("minegram_comment", o);
                            f.set("");
                            SoundSynth.click();
                        }
                        return true;
                    }
                }
            }
            y += cardH + 6;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (activeCommentPost != null) {
            TextField f = commentFields.get(activeCommentPost);
            if (f != null) return f.keyPressed(keyCode);
        }
        return false;
    }

    @Override
    public boolean charTyped(char chr) {
        if (activeCommentPost != null) {
            TextField f = commentFields.get(activeCommentPost);
            if (f != null) return f.charTyped(chr);
        }
        return false;
    }

    @Override
    public boolean isTextFieldFocused() {
        if (activeCommentPost != null) {
            TextField f = commentFields.get(activeCommentPost);
            return f != null && f.focused;
        }
        return false;
    }
}
