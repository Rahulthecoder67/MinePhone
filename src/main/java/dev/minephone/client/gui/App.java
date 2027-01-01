package dev.minephone.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A phone application screen rendered inside PhoneScreen's 250x470 logical area (26.3). */
public abstract class App {
    protected PhoneScreen phone;
    public long openedAt = System.currentTimeMillis();

    public void attach(PhoneScreen phone) {
        this.phone = phone;
        this.openedAt = System.currentTimeMillis();
    }

    public abstract String title();

    public void render(GuiGraphicsExtractor ctx, Font font, long now, double mx, double my, float anim) {
    }

    public void onBack() {
        phone.goHome();
    }

    public void onClose() {
    }

    public boolean mouseClicked(double mx, double my, int button) {
        return false;
    }

    public boolean mouseDragged(double mx, double my, double dx, double dy) {
        return false;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    public boolean charTyped(char chr) {
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double amount) {
        return false;
    }

    public void tick() {
    }

    public boolean isTextFieldFocused() {
        return false;
    }

    public boolean onNavBack() {
        return false;
    }

    protected static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return Ui.inRect(mx, my, x, y, w, h);
    }
}
