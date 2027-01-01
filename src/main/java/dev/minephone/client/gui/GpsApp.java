package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

/** GPS app: live coordinates, biome, dimension, compass heading and online player distances. */
public class GpsApp extends App {
    private static final int CARD_X = 10;
    private int tab = 0;
    private double posX = 0, posZ = 0;
    private String biome = "...";
    private String dim = "...";
    private long tick = 0;

    @Override
    public String title() {
        return "GPS";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        refresh();
    }

    private void refresh() {
        try {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) return;
            posX = p.getX();
            posZ = p.getZ();
            dim = p.level().dimension().toString();
            int colon = dim.indexOf(':');
            if (colon >= 0) dim = dim.substring(colon + 1);
            String b = "unknown";
            try {
                var opt = p.level().getBiome(p.blockPosition());
                if (opt != null) {
                    b = opt.unwrapKey().map(k -> k.toString()).orElse("unknown");
                    int c = b.indexOf(':');
                    if (c >= 0) b = b.substring(c + 1);
                    b = b.replace('_', ' ');
                    if (!b.isEmpty()) b = b.substring(0, 1).toUpperCase() + b.substring(1);
                }
            } catch (Throwable ignored) {
            }
            biome = b;
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void tick() {
        tick++;
        if (tick % 10 == 0) refresh();
    }

    private double headingDegrees(LocalPlayer p) {
        return ((p.getYRot() % 360f) + 360f) % 360f;
    }

    private String compass(double yaw) {
        if (yaw >= 315 || yaw < 45) return "S";
        if (yaw < 135) return "W";
        if (yaw < 225) return "N";
        return "E";
    }

    private void drawCompass(GuiGraphicsExtractor ctx, Font tr, double yaw) {
        int cx = Ui.W / 2, cy = 236, r = 44;
        for (int a = 0; a < 360; a += 10) {
            double rad = Math.toRadians(a - 90);
            boolean major = a % 90 == 0;
            int len = major ? 9 : 3;
            int x0 = cx + (int) (Math.cos(rad) * (r - len));
            int y0 = cy + (int) (Math.sin(rad) * (r - len));
            Ui.rect(ctx, x0, y0, 2, 2, major ? Theme.TEXT : Theme.MUTED);
        }
        Ui.center(ctx, tr, "N", cx, cy - r - 12, Theme.DANGER);
        Ui.center(ctx, tr, "S", cx, cy + r + 3, Theme.MUTED);
        Ui.text(ctx, tr, "W", cx - r - 9, cy - 4, Theme.MUTED);
        Ui.text(ctx, tr, "E", cx + r + 3, cy - 4, Theme.MUTED);
        double rad = Math.toRadians(yaw + 90);
        int nx = cx + (int) (Math.cos(rad) * (r - 12));
        int ny = cy + (int) (Math.sin(rad) * (r - 12));
        int steps = Math.max(Math.abs(nx - cx), Math.abs(ny - cy));
        for (int i = 0; i <= steps; i++) {
            int x = cx + (nx - cx) * i / Math.max(1, steps);
            int y = cy + (ny - cy) * i / Math.max(1, steps);
            Ui.rect(ctx, x, y, 2, 2, Theme.ACCENT2);
        }
        Ui.rect(ctx, cx - 3, cy - 3, 6, 6, Theme.TEXT);
        Ui.center(ctx, tr, "FACING " + compass(yaw) + "  " + Math.round(yaw) + " DEG", cx, cy + r + 13, Theme.ACCENT2);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "GPS", "LIVE");
        Ui.button(ctx, tr, "Position", 10, 54, 112, 20, tab == 0 ? Theme.ACCENT : Theme.CARD, Theme.TEXT, hit(mx, my, 10, 54, 112, 20));
        Ui.button(ctx, tr, "Players", 128, 54, 112, 20, tab == 1 ? Theme.ACCENT : Theme.CARD, Theme.TEXT, hit(mx, my, 128, 54, 112, 20));
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            Ui.center(ctx, tr, "No player", Ui.W / 2, 200, Theme.MUTED);
            return;
        }
        if (tab == 0) {
            Ui.card(ctx, CARD_X, 84, Ui.W - 20, 92, Theme.CARD, false);
            Ui.text(ctx, tr, "COORDINATES", 18, 92, Theme.ACCENT2);
            Ui.text(ctx, tr, "X " + Math.round(posX), 18, 108, Theme.TEXT);
            Ui.text(ctx, tr, "Y " + Math.round(p.getY()), 92, 108, Theme.TEXT);
            Ui.text(ctx, tr, "Z " + Math.round(posZ), 168, 108, Theme.TEXT);
            Ui.text(ctx, tr, "CHUNK " + (p.blockPosition().getX() >> 4) + ", " + (p.blockPosition().getZ() >> 4), 18, 124, Theme.MUTED);
            Ui.text(ctx, tr, "BIOME " + biome, 18, 138, Theme.MUTED);
            Ui.text(ctx, tr, "DIM " + dim, 18, 152, Theme.MUTED);
            long t = p.level().getOverworldClockTime() % 24000L;
            Ui.text(ctx, tr, "TIME " + (t < 12000 ? "DAY" : "NIGHT") + "  " + t, 18, 166, Theme.MUTED);

            double yaw = headingDegrees(p);
            Ui.card(ctx, CARD_X, 184, Ui.W - 20, 156, Theme.SURFACE, false);
            drawCompass(ctx, tr, yaw);

            int bx = 22, by = 352;
            Ui.button(ctx, tr, "North", bx, by, 46, 20, Theme.CARD2, Theme.TEXT, hit(mx, my, bx, by, 46, 20));
            Ui.button(ctx, tr, "East", bx + 52, by, 46, 20, Theme.CARD2, Theme.TEXT, hit(mx, my, bx + 52, by, 46, 20));
            Ui.button(ctx, tr, "South", bx + 104, by, 46, 20, Theme.CARD2, Theme.TEXT, hit(mx, my, bx + 104, by, 46, 20));
            Ui.button(ctx, tr, "West", bx + 156, by, 46, 20, Theme.CARD2, Theme.TEXT, hit(mx, my, bx + 156, by, 46, 20));
            Ui.center(ctx, tr, "Tap a direction to face it instantly", Ui.W / 2, 380, Theme.MUTED);
            Ui.center(ctx, tr, "Nearest online player: " + nearest(p), Ui.W / 2, 394, Theme.MUTED);
        } else {
            Ui.text(ctx, tr, "ONLINE PLAYERS", 14, 86, Theme.ACCENT2);
            JsonArray pls = ClientState.onlinePlayers;
            int y = 100;
            if (pls == null || pls.size() == 0) {
                Ui.center(ctx, tr, "No other players online", Ui.W / 2, 160, Theme.MUTED);
            } else {
                for (int i = 0; i < pls.size() && y < 410; i++) {
                    JsonObject o = pls.get(i).getAsJsonObject();
                    String name = o.has("name") ? o.get("name").getAsString() : "?";
                    Ui.card(ctx, CARD_X, y, Ui.W - 20, 26, Theme.CARD, false);
                    Ui.text(ctx, tr, name, 18, y + 9, Theme.TEXT);
                    Ui.right(ctx, tr, "online", Ui.W - 16, y + 9, Theme.OK);
                    y += 30;
                }
            }
            Ui.center(ctx, tr, "Open the server tab to refresh the list", Ui.W / 2, 420, Theme.MUTED);
        }
    }

    private String nearest(LocalPlayer p) {
        return ClientState.onlinePlayers == null ? "-" : ClientState.onlinePlayers.size() + " online";
    }

    private void face(LocalPlayer p, float yaw) {
        p.setYRot(yaw);
        p.setXRot(0f);
        p.setYHeadRot(yaw);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hit(mx, my, 10, 54, 112, 20)) {
            tab = 0;
            SoundSynth.click();
            return true;
        }
        if (hit(mx, my, 128, 54, 112, 20)) {
            tab = 1;
            SoundSynth.click();
            return true;
        }
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        if (tab == 0) {
            int bx = 22, by = 352;
            if (hit(mx, my, bx, by, 46, 20)) { face(p, 180f); SoundSynth.click(); return true; }
            if (hit(mx, my, bx + 52, by, 46, 20)) { face(p, -90f); SoundSynth.click(); return true; }
            if (hit(mx, my, bx + 104, by, 46, 20)) { face(p, 0f); SoundSynth.click(); return true; }
            if (hit(mx, my, bx + 156, by, 46, 20)) { face(p, 90f); SoundSynth.click(); return true; }
        }
        return false;
    }
}
