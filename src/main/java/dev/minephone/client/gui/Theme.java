package dev.minephone.client.gui;

public final class Theme {
    public static final int BG = 0xFF0B0F14;
    public static final int BG2 = 0xFF101720;
    public static final int SURFACE = 0xFF161D27;
    public static final int CARD = 0xFF1C2531;
    public static final int CARD2 = 0xFF243040;
    public static final int BORDER = 0xFF2B3848;
    public static final int TEXT = 0xFFF2F6FA;
    public static final int MUTED = 0xFF8FA3B8;
    public static final int ACCENT = 0xFF3B82F6;
    public static final int ACCENT2 = 0xFF22D3EE;
    public static final int OK = 0xFF34D399;
    public static final int WARN = 0xFFFBBF24;
    public static final int DANGER = 0xFFF87171;
    public static final int PURPLE = 0xFFA78BFA;
    public static final int PINK = 0xFFF472B6;
    public static final int GOLD = 0xFFF59E0B;

    private Theme() {
    }

    public static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | ((a & 0xFF) << 24);
    }
}
