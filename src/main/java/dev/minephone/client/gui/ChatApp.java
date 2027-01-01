package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.HashSet;
import java.util.Set;

public class ChatApp extends App {
    private final String otherUuid;
    private final String otherName;
    private final TextField input = new TextField("Type a message...", 160);
    private int lastCount = -1;
    private int scroll = 0;
    private final Set<String> requestedPhotos = new HashSet<>();

    public ChatApp(String otherUuid, String otherName) {
        this.otherUuid = otherUuid;
        this.otherName = otherName;
        this.input.maxLength = 180;
    }

    @Override
    public String title() {
        return otherName;
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        requestMessages();
    }

    private void requestMessages() {
        JsonObject o = new JsonObject();
        o.addProperty("uuid", otherUuid);
        MinePhoneClient.send("msg_list", o);
    }

    private JsonArray messages() {
        if (ClientState.msgList.has("with") && ClientState.msgList.get("with").getAsString().equals(otherUuid)
                && ClientState.msgList.has("messages")) {
            return ClientState.msgList.getAsJsonArray("messages");
        }
        return new JsonArray();
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, otherName, "Chat");
        JsonArray msgs = messages();
        if (msgs.size() != lastCount) {
            lastCount = msgs.size();
            scroll = 0;
        }
        int top = 56;
        int bottom = Ui.CONTENT_BOTTOM - 30;
        int areaH = bottom - top;

        // Layout from bottom up (newest at bottom)
        int y = bottom - 6 + scroll;
        String meUuid = null;
        try {
            meUuid = net.minecraft.client.Minecraft.getInstance().player != null
                    ? net.minecraft.client.Minecraft.getInstance().player.getStringUUID() : "";
        } catch (Throwable ignored) {
        }
        for (int i = msgs.size() - 1; i >= 0; i--) {
            JsonObject m = msgs.get(i).getAsJsonObject();
            boolean mine = meUuid != null && meUuid.equals(m.get("from").getAsString());
            boolean isPhoto = "photo".equals(m.get("kind").getAsString());
            String text = m.get("text").getAsString();
            int maxW = 150;
            int lines = 1;
            if (!isPhoto) {
                lines = Math.max(1, (tr.width(text) / maxW) + 1);
            }
            int bw = isPhoto ? 92 : Math.min(maxW + 12, tr.width(text) + 12);
            int bh = isPhoto ? 76 : 14 + (lines - 1) * 10;
            y -= bh + 4;
            if (y + bh > top - 10 && y < bottom) {
                int bx = mine ? Ui.W - 12 - bw : 12;
                int bg = mine ? Theme.ACCENT : Theme.CARD2;
                ctx.fill(bx + 1, y, bx + bw - 1, y + bh, bg);
                ctx.fill(bx, y + 1, bx + bw, y + bh - 1, bg);
                if (isPhoto) {
                    String pid = m.get("photoId").getAsString();
                    if (!ImageCache.has("photo_" + pid) && !requestedPhotos.contains(pid)) {
                        requestedPhotos.add(pid);
                        JsonObject o = new JsonObject();
                        o.addProperty("id", pid);
                        MinePhoneClient.send("photo_get", o);
                    }
                    if (ClientState.photoCache.containsKey(pid) && !ImageCache.has("photo_" + pid)) {
                        ImageCache.get("photo_" + pid, ClientState.photoCache.get(pid));
                    }
                    Ui.rect(ctx, bx + 3, y + 3, bw - 6, 52, 0xFF05080C);
                    if (ImageCache.has("photo_" + pid)) {
                        ImageCache.drawFit(ctx, "photo_" + pid, bx + 3, y + 3, bw - 6, 52);
                    } else {
                        Ui.center(ctx, tr, "photo", bx + bw / 2, y + 26, Theme.MUTED);
                    }
                    Ui.center(ctx, tr, "Photo " + Ui.timeAgo(m.get("t").getAsLong(), now), bx + bw / 2, y + 59, mine ? 0xFFE3F2FD : Theme.MUTED);
                } else {
                    Ui.wrapText(ctx, tr, text, bx + 6, y + 4, bw - 12, Theme.TEXT, 4);
                }
            }
            if (y < top - 40) break;
        }
        if (msgs.size() == 0) {
            Ui.center(ctx, tr, "Say hello to " + otherName, Ui.W / 2, 160, Theme.MUTED);
        }

        // input bar
        input.render(ctx, tr, 8, Ui.CONTENT_BOTTOM - 26, Ui.W - 86, 22);
        boolean hSend = hit(mx, my, Ui.W - 74, Ui.CONTENT_BOTTOM - 26, 32, 22);
        boolean hPhoto = hit(mx, my, Ui.W - 38, Ui.CONTENT_BOTTOM - 26, 32, 22);
        Ui.button(ctx, tr, ">", Ui.W - 74, Ui.CONTENT_BOTTOM - 26, 32, 22, Theme.ACCENT, Theme.TEXT, hSend);
        Ui.button(ctx, tr, "Img", Ui.W - 38, Ui.CONTENT_BOTTOM - 26, 32, 22, Theme.CARD2, Theme.TEXT, hPhoto);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll = (int) Math.max(-400, Math.min(0, scroll + amount * 16));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        input.click(mx, my, 8, Ui.CONTENT_BOTTOM - 26, Ui.W - 86, 22);
        if (hit(mx, my, Ui.W - 74, Ui.CONTENT_BOTTOM - 26, 32, 22)) {
            sendText();
            return true;
        }
        if (hit(mx, my, Ui.W - 38, Ui.CONTENT_BOTTOM - 26, 32, 22)) {
            SoundSynth.click();
            phone.push(new ChatPhotoPickerApp(otherUuid, otherName));
            return true;
        }
        return true;
    }

    private void sendText() {
        String text = input.text.trim();
        if (text.isEmpty()) return;
        JsonObject o = new JsonObject();
        o.addProperty("to", otherUuid);
        o.addProperty("text", text);
        MinePhoneClient.send("msg_send", o);
        input.set("");
        SoundSynth.click();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter
            sendText();
            return true;
        }
        return input.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return input.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return input.focused;
    }
}
