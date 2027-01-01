package dev.minephone.client.gui;

import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class HomeApp extends App {
    private static final AppDef[] APPS = {
            new AppDef("Camera", 0xFFFF7043, 0xFFFF8A65),
            new AppDef("Gallery", 0xFFAB47BC, 0xFFCE93D8),
            new AppDef("SIM", 0xFF26A69A, 0xFF4DB6AC),
            new AppDef("Bank", 0xFF1E88E5, 0xFF42A5F5),
            new AppDef("Contacts", 0xFF5C6BC0, 0xFF7986CB),
            new AppDef("Messages", 0xFF43A047, 0xFF66BB6A),
            new AppDef("Calls", 0xFF00897B, 0xFF26A69A),
            new AppDef("MineGram", 0xFFD81B60, 0xFFF06292),
            new AppDef("MineTube", 0xFFE53935, 0xFFEF5350),
            new AppDef("Market", 0xFFFB8C00, 0xFFFFA726),
            new AppDef("Flappy", 0xFF8E24AA, 0xFFAB47BC),
            new AppDef("Settings", 0xFF546E7A, 0xFF78909C),
    };

    private static final class AppDef {
        final String label;
        final int c1;
        final int c2;

        AppDef(String label, int c1, int c2) {
            this.label = label;
            this.c1 = c1;
            this.c2 = c2;
        }
    }

    private int selected = -1;

    public HomeApp() {
    }

    @Override
    public String title() {
        return "Home";
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        // Wallpaper gradient (banded, cheap on mobile)
        for (int y = Ui.TOP; y < Ui.CONTENT_BOTTOM; y++) {
            float t = (y - Ui.TOP) / (float) (Ui.CONTENT_BOTTOM - Ui.TOP);
            int c = Ui.lerp(0xFF0B1F3A, 0xFF131A2A, t);
            Ui.rect(ctx, 0, y, Ui.W, 1, c);
        }
        // subtle glow blob
        int glow = (int) (60 + 20 * Math.sin(now / 1500.0));
        for (int r = 30; r > 0; r -= 3) {
            int a = (int) ((glow / 30.0) * (1 - r / 30.0) * 0x55);
            Ui.rect(ctx, 190 - r, 70 - r, r * 2, r * 2, Theme.alpha(0xFF3B82F6, a));
        }

        // Clock + date
        java.time.LocalDateTime dt = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(now), java.time.ZoneId.systemDefault());
        String hm = String.format("%02d:%02d", dt.getHour(), dt.getMinute());
        Ui.center(ctx, tr, hm, Ui.W / 2, 46, Theme.TEXT);
        String dateStr = dt.getDayOfWeek().name().substring(0, 3) + ", " + dt.getMonth().name().substring(0, 3) + " " + dt.getDayOfMonth();
        Ui.center(ctx, tr, dateStr, Ui.W / 2, 70, Theme.MUTED);

        // Notification banner
        if (ClientState.unread > 0) {
            Ui.card(ctx, 14, 88, Ui.W - 28, 24, Theme.CARD, false);
            Ui.rect(ctx, 14, 88, 3, 24, Theme.ACCENT2);
            String last = ClientState.unread + " new notification" + (ClientState.unread > 1 ? "s" : "");
            if (ClientState.notifs != null && ClientState.notifs.size() > 0) {
                JsonObject n = ClientState.notifs.get(0).getAsJsonObject();
                last = n.has("title") ? n.get("title").getAsString() + ": " + n.get("text").getAsString() : last;
            }
            Ui.trimText(ctx, tr, last, 24, 96, Ui.W - 46, Theme.TEXT);
        }

        // Search pill (opens apps search)
        Ui.card(ctx, 24, 120, Ui.W - 48, 18, Theme.alpha(Theme.CARD, 0xD0), false);
        Ui.text(ctx, tr, "Search apps...", 36, 125, Theme.MUTED);

        // App grid 4 x 3
        int cols = 4;
        int cellW = 50;
        int startX = (Ui.W - cols * cellW) / 2 + 5;
        int startY = 152;
        int cellH = 62;
        for (int i = 0; i < APPS.length; i++) {
            int col = i % cols;
            int row = i / cols;
            int bx = startX + col * cellW;
            int by = startY + row * cellH;
            AppDef a = APPS[i];
            boolean hover = hit(mx, my, bx, by, cellW, 52);
            float press = hover ? 1.06f : 1.0f;
            if (hover && selected == i) press = 0.94f;
            int size = (int) (32 * press);
            int ix = bx + (44 - size) / 2;
            int iy = by + (34 - size) / 2;
            // icon rounded
            ctx.fill(ix + 2, iy, ix + size - 2, iy + size, hover ? a.c2 : a.c1);
            ctx.fill(ix, iy + 2, ix + size, iy + size - 2, hover ? a.c2 : a.c1);
            ctx.fill(ix + 2, iy + 2, ix + size - 2, iy + 3, 0x33FFFFFF);
            drawIcon(ctx, tr, i, ix, iy, size);
            Ui.center(ctx, tr, a.label, bx + 22, by + 38, Theme.TEXT);
        }

        // Dock with quick apps
        int dockY = Ui.CONTENT_BOTTOM - 36;
        Ui.card(ctx, 14, dockY, Ui.W - 28, 32, Theme.alpha(Theme.CARD, 0xB0), false);
        String[] dock = {"Camera", "MineGram", "MineTube", "Bank"};
        int[] dockColors = {0xFFFF7043, 0xFFD81B60, 0xFFE53935, 0xFF1E88E5};
        int[] dockIdx = {0, 7, 8, 3};
        for (int i = 0; i < 4; i++) {
            int bx = 26 + i * 52;
            boolean hover = hit(mx, my, bx, dockY + 2, 40, 28);
            Ui.rect(ctx, bx, dockY + 8, 18, 18, hover ? Ui.brighten(dockColors[i], 20) : dockColors[i]);
            drawIcon(ctx, tr, dockIdx[i], bx, dockY + 8, 18);
        }
    }

    private void drawIcon(GuiGraphicsExtractor ctx, Font tr, int idx, int x, int y, int s) {
        int cx = x + s / 2;
        int cy = y + s / 2;
        switch (idx) {
            case 0 -> { // Camera
                Ui.rect(ctx, x + s / 4, cy - 5, s / 2, s / 2, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 4, cy - 4, 8, 8, 0xFFFF7043);
                Ui.rect(ctx, cx - 2, cy - 2, 4, 4, 0xFFFFFFFF);
            }
            case 1 -> { // Gallery
                Ui.rect(ctx, x + s / 5, y + s / 4, s * 3 / 5, s / 2, 0xFFFFFFFF);
                Ui.rect(ctx, x + s / 4 + 1, y + s / 2, s / 3, s / 5, 0xFFAB47BC);
                Ui.rect(ctx, cx + 2, y + s / 2 - 5, 3, 3, 0x80FFFFFF);
            }
            case 2 -> { // SIM
                Ui.rect(ctx, cx - 6, cy - 7, 12, 14, 0xFFFFFFFF);
                Ui.rect(ctx, cx + 3, cy - 7, 3, 3, 0xFF26A69A);
                Ui.rect(ctx, cx - 4, cy - 1, 8, 6, 0xFF26A69A);
            }
            case 3 -> { // Bank
                Ui.center(ctx, tr, "$", cx, cy - 4, 0xFFFFFFFF);
            }
            case 4 -> { // Contacts
                Ui.rect(ctx, cx - 4, cy - 7, 8, 8, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 7, cy + 2, 14, 6, 0xFFFFFFFF);
            }
            case 5 -> { // Messages
                Ui.rect(ctx, cx - 8, cy - 6, 16, 11, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 4, cy + 5, 3, 2, 0xFFFFFFFF);
            }
            case 6 -> { // Calls
                Ui.rect(ctx, cx - 6, cy - 6, 5, 12, 0xFFFFFFFF);
                Ui.rect(ctx, cx + 1, cy - 6, 5, 12, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 1, cy - 4, 2, 8, 0xFFFFFFFF);
            }
            case 7 -> { // MineGram
                Ui.rect(ctx, cx - 7, cy - 7, 14, 14, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 5, cy - 5, 10, 10, 0xFFD81B60);
                Ui.rect(ctx, cx - 2, cy - 2, 4, 4, 0xFFFFFFFF);
            }
            case 8 -> { // MineTube
                Ui.rect(ctx, cx - 8, cy - 6, 16, 12, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 2, cy - 3, 5, 6, 0xFFE53935);
            }
            case 9 -> { // Market
                Ui.rect(ctx, cx - 7, cy - 5, 14, 10, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 5, cy - 7, 10, 3, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 2, cy - 2, 4, 4, 0xFFFB8C00);
            }
            case 10 -> { // Flappy
                Ui.rect(ctx, cx - 6, cy - 5, 10, 8, 0xFFFFFF);
                Ui.rect(ctx, cx + 3, cy - 3, 3, 2, 0xFF8E24AA);
                Ui.rect(ctx, cx - 2, cy + 4, 5, 2, 0xFFFFFF);
            }
            case 11 -> { // Settings
                Ui.rect(ctx, cx - 5, cy - 5, 10, 10, 0xFFFFFFFF);
                Ui.rect(ctx, cx - 2, cy - 2, 4, 4, 0xFF546E7A);
            }
            default -> {
            }
        }
    }

    private void launch(int i) {
        SoundSynth.click();
        switch (i) {
            case 0 -> phone.push(new CameraApp());
            case 1 -> phone.push(new GalleryApp());
            case 2 -> phone.push(new SimApp());
            case 3 -> phone.push(new BankApp());
            case 4 -> phone.push(new ContactsApp());
            case 5 -> phone.push(new MessagesApp());
            case 6 -> phone.push(new CallsApp());
            case 7 -> phone.push(new MineGramApp());
            case 8 -> phone.push(new MineTubeApp());
            case 9 -> { phone.push(new MarketplaceApp()); MinePhoneClient.send("market_snapshot", new JsonObject()); }
            case 10 -> phone.push(new FlappyApp());
            case 11 -> phone.push(new SettingsApp());
            default -> {
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cols = 4;
        int cellW = 50;
        int startX = (Ui.W - cols * cellW) / 2 + 5;
        int startY = 152;
        int cellH = 62;
        for (int i = 0; i < APPS.length; i++) {
            int col = i % cols;
            int row = i / cols;
            int bx = startX + col * cellW;
            int by = startY + row * cellH;
            if (hit(mx, my, bx, by, cellW, 52)) {
                launch(i);
                return true;
            }
        }
        // dock
        int dockY = Ui.CONTENT_BOTTOM - 36;
        int[] dockIdx = {0, 7, 8, 3};
        for (int i = 0; i < 4; i++) {
            int bx = 26 + i * 52;
            if (hit(mx, my, bx, dockY + 2, 40, 28)) {
                launch(dockIdx[i]);
                return true;
            }
        }
        // notification banner opens notifications panel
        if (ClientState.unread > 0 && hit(mx, my, 14, 88, Ui.W - 28, 24)) {
            phone.push(new NotificationsApp());
            return true;
        }
        // search pill opens app drawer search
        if (hit(mx, my, 24, 120, Ui.W - 48, 18)) {
            phone.push(new AppSearchApp());
            return true;
        }
        return false;
    }

    @Override
    public boolean onNavBack() {
        return true;
    }
}
