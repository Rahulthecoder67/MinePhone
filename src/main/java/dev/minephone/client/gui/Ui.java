package dev.minephone.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Drawing + hit-test helpers for the 26.3 GuiGraphicsExtractor. Phone logical screen is 250 x 470. */
public final class Ui {
    public static final int W = 250;
    public static final int H = 470;
    public static final int TOP = 22;
    public static final int NAV = 26;
    public static final int CONTENT_BOTTOM = H - NAV;

    private Ui() {
    }

    public static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public static void rect(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + h, color);
    }

    public static void border(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int color) {
        ctx.outline(x, y, w, h, color);
    }

    public static void card(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int color, boolean hover) {
        int bg = hover ? Ui.brighten(color, 10) : color;
        ctx.fill(x + 1, y, x + w - 1, y + h, bg);
        ctx.fill(x, y + 1, x + w, y + h - 1, bg);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 1, 0x14FFFFFF);
        ctx.outline(x, y, w, h, Theme.BORDER);
    }

    public static void roundRect(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 1, y, x + w - 1, y + h, color);
        ctx.fill(x, y + 1, x + w, y + h - 1, color);
    }

    public static void text(GuiGraphicsExtractor ctx, Font font, String s, int x, int y, int color) {
        ctx.text(font, s, x, y, color, false);
    }

    public static void textShadowed(GuiGraphicsExtractor ctx, Font font, String s, int x, int y, int color) {
        ctx.text(font, s, x, y, color, true);
    }

    public static int width(Font font, String s) {
        return font.width(s);
    }

    public static void center(GuiGraphicsExtractor ctx, Font font, String s, int cx, int y, int color) {
        ctx.text(font, s, cx - font.width(s) / 2, y, color, false);
    }

    public static void right(GuiGraphicsExtractor ctx, Font font, String s, int rx, int y, int color) {
        ctx.text(font, s, rx - font.width(s), y, color, false);
    }

    public static void button(GuiGraphicsExtractor ctx, Font font, String label, int x, int y, int w, int h, int bg, int fg, boolean hover) {
        int c = hover ? brighten(bg, 18) : bg;
        ctx.fill(x + 1, y, x + w - 1, y + h, c);
        ctx.fill(x, y + 1, x + w, y + h - 1, c);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 1, 0x22FFFFFF);
        if (hover) ctx.outline(x, y, w, h, Theme.alpha(0xFFFFFF, 0x66));
        ctx.text(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, fg, false);
    }

    public static int brighten(int color, int delta) {
        int a = (color >>> 24) & 0xFF;
        int r = Math.min(255, ((color >> 16) & 0xFF) + delta);
        int g = Math.min(255, ((color >> 8) & 0xFF) + delta);
        int b = Math.min(255, (color & 0xFF) + delta);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void trimText(GuiGraphicsExtractor ctx, Font font, String s, int x, int y, int maxW, int color) {
        String t = s == null ? "" : s;
        if (font.width(t) > maxW) {
            while (t.length() > 1 && font.width(t + "..") > maxW) t = t.substring(0, t.length() - 1);
            t = t + "..";
        }
        ctx.text(font, t, x, y, color, false);
    }

    public static void wrapText(GuiGraphicsExtractor ctx, Font font, String s, int x, int y, int maxW, int color, int maxLines) {
        if (s == null || s.isEmpty()) return;
        String[] words = s.split(" ");
        String line = "";
        int lines = 0;
        for (String w : words) {
            String test = line.isEmpty() ? w : line + " " + w;
            if (font.width(test) > maxW) {
                ctx.text(font, line, x, y + lines * 10, color, false);
                lines++;
                if (lines >= maxLines) return;
                line = w;
            } else {
                line = test;
            }
        }
        if (!line.isEmpty() && lines < maxLines) ctx.text(font, line, x, y + lines * 10, color, false);
    }

    public static void topBar(GuiGraphicsExtractor ctx, Font font, String title, String rightText) {
        rect(ctx, 0, TOP, W, 28, Theme.SURFACE);
        text(ctx, font, title, 12, TOP + 10, Theme.TEXT);
        if (rightText != null) right(ctx, font, rightText, W - 10, TOP + 10, Theme.ACCENT2);
    }

    public static void statusBar(GuiGraphicsExtractor ctx, Font font, long nowMs) {
        rect(ctx, 0, 0, W, TOP, 0xFF05080C);
        java.time.LocalDateTime t = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMs), java.time.ZoneId.systemDefault());
        String hhmm = String.format("%02d:%02d", t.getHour(), t.getMinute());
        text(ctx, font, hhmm, 8, 7, Theme.TEXT);
        for (int i = 0; i < 4; i++) rect(ctx, W - 92 + i * 5, 14 - i * 2, 3, 4 + i * 2, i < 3 ? Theme.OK : 0xFF334155);
        int level = 87;
        rect(ctx, W - 58, 7, 22, 9, 0xFF334155);
        rect(ctx, W - 56, 9, (int) Math.round(18 * level / 100.0), 5, Theme.OK);
        rect(ctx, W - 35, 9, 2, 5, 0xFF334155);
        text(ctx, font, level + "%", W - 62, 7, Theme.MUTED);
    }

    public static void navBar(GuiGraphicsExtractor ctx, Font font, long nowMs, boolean onHome) {
        rect(ctx, 0, H - NAV, W, NAV, 0xFF05080C);
        int cy = H - 14;
        int tri = onHome ? 0x66FFFFFF : 0xFFFFFFFF;
        ctx.fill(94, cy - 5, 100, cy + 5, tri);
        ctx.fill(88, cy - 2, 94, cy + 2, tri);
        rect(ctx, 122, cy - 4, 8, 8, 0xFFCBD5E1);
        rect(ctx, 120, cy - 2, 12, 4, 0xFFCBD5E1);
        rect(ctx, 148, cy - 5, 10, 10, 0xFFCBD5E1);
        rect(ctx, 146, cy - 3, 3, 6, 0xFF05080C);
        rect(ctx, 96, H - 3, 58, 2, 0xFF334155);
    }

    public static String timeAgo(long t, long now) {
        long s = Math.max(0, (now - t) / 1000L);
        if (s < 60) return s + "s";
        if (s < 3600) return (s / 60) + "m";
        if (s < 86400) return (s / 3600) + "h";
        return (s / 86400) + "d";
    }

    public static String date(long t) {
        java.time.LocalDateTime d = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(t), java.time.ZoneId.systemDefault());
        return String.format("%04d-%02d-%02d %02d:%02d", d.getYear(), d.getMonthValue(), d.getDayOfMonth(), d.getHour(), d.getMinute());
    }

    public static int lerp(int a, int b, float t) {
        if (t < 0) t = 0;
        if (t > 1) t = 1;
        int aa = (a >>> 24) & 0xFF, ba = (b >>> 24) & 0xFF;
        int ar = (a >> 16) & 0xFF, br = (b >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF, bg = (b >> 8) & 0xFF;
        int ab = a & 0xFF, bb = b & 0xFF;
        return (((int) (aa + (ba - aa) * t)) << 24) | (((int) (ar + (br - ar) * t)) << 16)
                | (((int) (ag + (bg - ag) * t)) << 8) | ((int) (ab + (bb - ab) * t));
    }
}
