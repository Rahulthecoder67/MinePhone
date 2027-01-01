package dev.minephone.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class TextField {
    public String text = "";
    public boolean focused = false;
    public int maxLength = 64;
    public boolean numeric = false;
    public String placeholder = "";

    public TextField() {
    }

    public TextField(String placeholder, int maxLength) {
        this.placeholder = placeholder;
        this.maxLength = maxLength;
    }

    public void set(String s) {
        text = s == null ? "" : s;
        if (text.length() > maxLength) text = text.substring(0, maxLength);
    }

    public boolean click(double mx, double my, int x, int y, int w, int h) {
        focused = Ui.inRect(mx, my, x, y, w, h);
        return focused;
    }

    public boolean keyPressed(int keyCode) {
        if (!focused) return false;
        if (keyCode == 259 && !text.isEmpty()) {
            text = text.substring(0, text.length() - 1);
            return true;
        }
        return false;
    }

    public boolean charTyped(char chr) {
        if (!focused) return false;
        if (chr < 32 || chr == 127) return false;
        if (numeric && !(chr >= '0' && chr <= '9')) return false;
        if (text.length() >= maxLength) return false;
        text += chr;
        return true;
    }

    public int intValue() {
        try {
            return Integer.parseInt(text.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    public long longValue() {
        try {
            return Long.parseLong(text.trim());
        } catch (Exception e) {
            return 0L;
        }
    }

    public void render(GuiGraphicsExtractor ctx, Font font, int x, int y, int w, int h) {
        Ui.roundRect(ctx, x, y, w, h, focused ? Theme.CARD2 : Theme.CARD);
        ctx.outline(x, y, w, h, focused ? Theme.ACCENT : Theme.BORDER);
        String shown = text.isEmpty() ? placeholder : text;
        int color = text.isEmpty() ? Theme.MUTED : Theme.TEXT;
        int tx = x + 5;
        int maxW = w - 10;
        while (font.width(shown) > maxW && shown.length() > 1) shown = shown.substring(1);
        ctx.text(font, shown, tx, y + (h - 8) / 2, color, false);
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cw = font.width(text);
            if (cw > maxW) cw = maxW;
            ctx.fill(tx + cw + 1, y + 2, tx + cw + 2, y + h - 2, Theme.TEXT);
        }
    }
}
