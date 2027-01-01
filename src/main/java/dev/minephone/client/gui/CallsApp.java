package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Calls app: dial online bank/SIM players. Voice is carried by an external WebRTC room link. */
public class CallsApp extends App {
    private final TextField hostField = new TextField("https://meet.jit.si", 100);
    private long lastPoll = 0L;

    public CallsApp() {
        hostField.set("https://meet.jit.si");
    }

    @Override
    public String title() {
        return "Calls";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("players_online", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Calls", "DRX Voice");
        // Incoming call
        if (ClientState.incomingCall != null) {
            JsonObject inc = ClientState.incomingCall;
            Ui.card(ctx, 12, 58, Ui.W - 24, 120, 0xFF12212E, false);
            ctx.outline(12, 58, Ui.W - 24, 120, Theme.ACCENT2);
            Ui.center(ctx, tr, "INCOMING CALL", Ui.W / 2, 68, Theme.ACCENT2);
            Ui.center(ctx, tr, inc.has("from") ? inc.get("from").getAsString() : "?", Ui.W / 2, 86, Theme.TEXT);
            boolean hA = hit(mx, my, 24, 132, 92, 28);
            boolean hR = hit(mx, my, 134, 132, 92, 28);
            Ui.button(ctx, tr, "ACCEPT", 24, 132, 92, 28, Theme.OK, 0xFF06281F, hA);
            Ui.button(ctx, tr, "REJECT", 134, 132, 92, 28, Theme.DANGER, Theme.TEXT, hR);
            Ui.center(ctx, tr, "Audio room: " + (inc.has("room") ? inc.get("room").getAsString() : ""), Ui.W / 2, 164, Theme.MUTED);
            return;
        }
        // Active call
        if (ClientState.hasCall && ClientState.callState.has("state") && "ACTIVE".equals(ClientState.callState.get("state").getAsString())) {
            JsonObject cs = ClientState.callState;
            Ui.card(ctx, 12, 58, Ui.W - 24, 140, 0xFF0E2A22, false);
            ctx.outline(12, 58, Ui.W - 24, 140, Theme.OK);
            Ui.center(ctx, tr, "CALL ACTIVE", Ui.W / 2, 70, Theme.OK);
            Ui.center(ctx, tr, "Room: " + cs.get("room").getAsString(), Ui.W / 2, 90, Theme.TEXT);
            Ui.center(ctx, tr, "Join voice on your device:", Ui.W / 2, 106, Theme.MUTED);
            String url = cs.get("host").getAsString() + "/" + cs.get("room").getAsString();
            Ui.center(ctx, tr, url.length() > 36 ? url.substring(0, 36) + ".." : url, Ui.W / 2, 118, Theme.ACCENT2);
            boolean hEnd = hit(mx, my, 60, 150, Ui.W - 120, 28);
            Ui.button(ctx, tr, "END CALL", 60, 150, Ui.W - 120, 28, Theme.DANGER, Theme.TEXT, hEnd);
            Ui.center(ctx, tr, "Voice is carried by the external Jitsi Meet room (WebRTC).", Ui.W / 2, 186, Theme.MUTED);
            return;
        }
        if (ClientState.hasCall && ClientState.callState.has("state") && "CALLING".equals(ClientState.callState.get("state").getAsString())) {
            Ui.card(ctx, 12, 58, Ui.W - 24, 70, Theme.CARD, false);
            Ui.center(ctx, tr, "RINGING...", Ui.W / 2, 74, Theme.WARN);
            Ui.center(ctx, tr, "Waiting for the other player to accept", Ui.W / 2, 92, Theme.MUTED);
            boolean hEnd = hit(mx, my, 60, 104, Ui.W - 120, 22);
            Ui.button(ctx, tr, "CANCEL", 60, 104, Ui.W - 120, 22, Theme.DANGER, Theme.TEXT, hEnd);
            return;
        }

        Ui.text(ctx, tr, "Voice room host (external WebRTC)", 12, 56, Theme.MUTED);
        hostField.render(ctx, tr, 10, 68, Ui.W - 20, 20);
        Ui.wrapText(ctx, tr, "Calls connect two players via a Jitsi Meet room (meet.jit.si, free, no account). The phone sends the invite; the server does not carry audio. Open the room link on any device to talk.", 12, 92, Ui.W - 24, Theme.MUTED, 4);

        Ui.text(ctx, tr, "Online players", 12, 150, Theme.ACCENT2);
        JsonArray pls = ClientState.onlinePlayers;
        int y = 164;
        for (int i = 0; i < pls.size() && y < Ui.CONTENT_BOTTOM - 20; i++) {
            JsonObject pl = pls.get(i).getAsJsonObject();
            String name = pl.get("name").getAsString();
            Ui.card(ctx, 10, y, Ui.W - 20, 28, Theme.CARD, false);
            Ui.text(ctx, tr, name, 18, y + 10, Theme.TEXT);
            boolean h = hit(mx, my, Ui.W - 76, y + 4, 60, 20);
            Ui.button(ctx, tr, "Call", Ui.W - 76, y + 4, 60, 20, Theme.OK, 0xFF06281F, h);
            y += 32;
        }
        if (pls.size() == 0) Ui.text(ctx, tr, "No other online players", 12, 176, Theme.MUTED);
    }

    @Override
    public void tick() {
        // Request incoming call state periodically
        long now = System.currentTimeMillis();
        if (now - lastPoll > 1500L) {
            lastPoll = now;
            MinePhoneClient.send("call_poll", new JsonObject());
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (ClientState.incomingCall != null) {
            JsonObject inc = ClientState.incomingCall;
            if (hit(mx, my, 24, 132, 92, 28)) {
                JsonObject o = new JsonObject();
                o.addProperty("id", inc.get("id").getAsString());
                MinePhoneClient.send("call_accept", o);
                SoundSynth.success();
                return true;
            }
            if (hit(mx, my, 134, 132, 92, 28)) {
                JsonObject o = new JsonObject();
                o.addProperty("id", inc.get("id").getAsString());
                MinePhoneClient.send("call_reject", o);
                SoundSynth.error();
                return true;
            }
            return false;
        }
        if (ClientState.hasCall) {
            String st = ClientState.callState.has("state") ? ClientState.callState.get("state").getAsString() : "";
            if ("ACTIVE".equals(st) && hit(mx, my, 60, 150, Ui.W - 120, 28)) {
                JsonObject o = new JsonObject();
                o.addProperty("id", ClientState.callState.get("id").getAsString());
                MinePhoneClient.send("call_end", o);
                SoundSynth.back();
                return true;
            }
            if ("CALLING".equals(st) && hit(mx, my, 60, 104, Ui.W - 120, 22)) {
                JsonObject o = new JsonObject();
                o.addProperty("id", ClientState.callState.get("id").getAsString());
                MinePhoneClient.send("call_end", o);
                return true;
            }
            return false;
        }
        hostField.click(mx, my, 10, 68, Ui.W - 20, 20);
        JsonArray pls = ClientState.onlinePlayers;
        int y = 164;
        for (int i = 0; i < pls.size() && y < Ui.CONTENT_BOTTOM - 20; i++) {
            if (hit(mx, my, Ui.W - 76, y + 4, 60, 20)) {
                JsonObject o = new JsonObject();
                o.addProperty("to", pls.get(i).getAsJsonObject().get("name").getAsString());
                o.addProperty("host", hostField.text.trim().isEmpty() ? "https://meet.jit.si" : hostField.text.trim());
                MinePhoneClient.send("call_start", o);
                SoundSynth.ring();
                return true;
            }
            y += 32;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return hostField.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return hostField.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return hostField.focused;
    }
}
