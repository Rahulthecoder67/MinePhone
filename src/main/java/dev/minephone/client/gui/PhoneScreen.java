package dev.minephone.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minephone.client.ClientState;
import dev.minephone.client.audio.SoundSynth;
import dev.minephone.client.camera.LiveCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class PhoneScreen extends Screen {
    public static final int PHONE_W = 250;
    public static final int PHONE_H = 470;
    public static final int VIEW_X = 10, VIEW_Y = 56, VIEW_W = 230, VIEW_H = 236;

    private App current;
    private final List<App> stack = new ArrayList<>();
    private long lastScreenSwitch = 0L;
    private float scale = 1f;

    public PhoneScreen() {
        super(Component.literal("MinePhone"));
    }

    @Override
    protected void init() {
        this.scale = Math.min((this.height - 10) / (float) PHONE_H, 1.9f);
        if (current == null) {
            current = new HomeApp();
            current.attach(this);
        }
    }

    public App currentApp() {
        return current;
    }

    public void open(App app) {
        if (app == null) return;
        if (current != null) current.onClose();
        app.attach(this);
        current = app;
        lastScreenSwitch = System.currentTimeMillis();
        SoundSynth.open();
    }

    public void push(App app) {
        if (app == null) return;
        if (current != null) stack.add(current);
        app.attach(this);
        current = app;
        lastScreenSwitch = System.currentTimeMillis();
        SoundSynth.open();
    }

    public void goHome() {
        if (current != null) current.onClose();
        stack.clear();
        current = new HomeApp();
        current.attach(this);
        lastScreenSwitch = System.currentTimeMillis();
        SoundSynth.back();
    }

    public void back() {
        if (current != null && current.onNavBack()) return;
        if (current != null) current.onClose();
        if (!stack.isEmpty()) {
            current = stack.remove(stack.size() - 1);
            current.attach(this);
            lastScreenSwitch = System.currentTimeMillis();
            SoundSynth.back();
        } else {
            goHome();
        }
    }

    public int originX() {
        return (this.width - (int) (PHONE_W * scale)) / 2;
    }

    public int originY() {
        return (this.height - (int) (PHONE_H * scale)) / 2;
    }

    private double toLocalX(double mx) {
        return (mx - originX()) / scale;
    }

    private double toLocalY(double my) {
        return (my - originY()) / scale;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        // Dark dim backdrop without blur: cheaper on low-end Android devices.
        ctx.fill(0, 0, this.width, this.height, 0x99000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        boolean cameraMode = current instanceof CameraApp;
        if (!cameraMode) {
            ctx.fill(0, 0, this.width, this.height, 0x99000000);
        }

        int ox = originX();
        int oy = originY();
        int sw = (int) (PHONE_W * scale);
        int sh = (int) (PHONE_H * scale);

        if (!cameraMode) {
            ctx.fill(ox - 5, oy - 5, ox + sw + 5, oy + sh + 5, 0xFF05080C);
            ctx.fill(ox - 3, oy - 3, ox + sw + 3, oy + sh + 3, 0xFF1E293B);
        }

        ctx.pose().pushMatrix();
        ctx.pose().translate((float) ox, (float) oy);
        ctx.pose().scale(scale, scale);

        double lmx = toLocalX(mouseX);
        double lmy = toLocalY(mouseY);
        boolean inside = lmx >= 0 && lmy >= 0 && lmx < PHONE_W && lmy < PHONE_H;
        if (!inside) {
            lmx = -9999;
            lmy = -9999;
        }

        Font font = this.font;
        if (cameraMode) {
            renderCameraFrame(ctx, font, lmx, lmy, now);
        } else {
            ctx.fill(0, 0, PHONE_W, PHONE_H, Theme.BG);
            Ui.statusBar(ctx, font, now);
            if (current != null) {
                float anim = Math.min(1f, (now - lastScreenSwitch) / 160f);
                ctx.pose().pushMatrix();
                ctx.pose().translate(0.0f, (1f - anim) * 8f);
                current.render(ctx, font, now, lmx, lmy, anim);
                ctx.pose().popMatrix();
            }
        }

        renderToast(ctx, font, now);
        Ui.navBar(ctx, font, now, current instanceof HomeApp);
        ctx.pose().popMatrix();
    }

    private void renderCameraFrame(GuiGraphicsExtractor ctx, Font font, double lmx, double lmy, long now) {
        int vx = VIEW_X, vy = VIEW_Y, vw = VIEW_W, vh = VIEW_H;
        // Tell the capture code exactly where the viewfinder is (as fractions of the GUI size),
        // so the saved photo matches what the player sees through the cutout.
        if (this.width > 0 && this.height > 0) {
            double ox = originX(), oy = originY();
            LiveCamera.setViewfinder((ox + vx * scale) / this.width, (oy + vy * scale) / this.height,
                    (vw * scale) / this.width, (vh * scale) / this.height);
        }
        // Opaque chrome around the viewfinder; the viewfinder rectangle is left untouched so the world shows through.
        ctx.fill(0, 0, PHONE_W, vy, Theme.BG);
        ctx.fill(0, vy, vx, vy + vh, Theme.BG);
        ctx.fill(vx + vw, vy, PHONE_W, vy + vh, Theme.BG);
        ctx.fill(0, vy + vh, PHONE_W, PHONE_H, Theme.BG);
        Ui.statusBar(ctx, font, now);
        if (current instanceof CameraApp cam) {
            float anim = Math.min(1f, (now - lastScreenSwitch) / 160f);
            cam.render(ctx, font, now, lmx, lmy, anim);
        }
    }

    private void renderToast(GuiGraphicsExtractor ctx, Font font, long now) {
        if (now < ClientState.toastUntil && !ClientState.toastText.isEmpty()) {
            int tw = Math.min(PHONE_W - 20, font.width(ClientState.toastText) + 14);
            int tx = (PHONE_W - tw) / 2;
            int ty = Ui.CONTENT_BOTTOM - 24;
            ctx.fill(tx + 1, ty, tx + tw - 1, ty + 16, 0xEE1B2430);
            ctx.fill(tx, ty + 1, tx + tw, ty + 15, 0xEE1B2430);
            ctx.outline(tx, ty, tw, 16, Theme.ACCENT2);
            Ui.center(ctx, font, ClientState.toastText, PHONE_W / 2, ty + 4, Theme.TEXT);
        }
    }

    @Override
    public void tick() {
        if (current != null) current.tick();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int button = event.buttonInfo().button();
        if (button != 0) return super.mouseClicked(event, doubled);
        double lmx = toLocalX(event.x());
        double lmy = toLocalY(event.y());
        if (lmx < 0 || lmy < 0 || lmx >= PHONE_W || lmy >= PHONE_H) return super.mouseClicked(event, doubled);
        if (lmy >= PHONE_H - 26) {
            if (lmx >= 80 && lmx <= 108) { back(); return true; }
            if (lmx >= 114 && lmx <= 140) { goHome(); return true; }
            if (lmx >= 142 && lmx <= 166) { goHome(); return true; }
            return true;
        }
        if (current != null && current.mouseClicked(lmx, lmy, button)) return true;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double lmx = toLocalX(event.x());
        double lmy = toLocalY(event.y());
        if (current != null && current.mouseDragged(lmx, lmy, dragX / scale, dragY / scale)) return true;
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        double lmx = toLocalX(event.x());
        double lmy = toLocalY(event.y());
        if (current != null && current.mouseReleased(lmx, lmy, event.buttonInfo().button())) return true;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        double lmx = toLocalX(mouseX);
        double lmy = toLocalY(mouseY);
        if (current != null && current.mouseScrolled(lmx, lmy, verticalAmount)) return true;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if (keyCode == InputConstants.KEY_ESCAPE) {
            if (current != null && current.isTextFieldFocused()) {
                return super.keyPressed(event);
            }
            onClose();
            return true;
        }
        if (current != null && current.keyPressed(keyCode, 0, 0)) return true;
        if (keyCode == InputConstants.KEY_BACKSPACE) {
            back();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (current != null && current.charTyped((char) event.codepoint())) return true;
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        if (current != null) current.onClose();
        if (this.minecraft != null) this.minecraft.gui.setScreen(null);
    }

    @Override
    public void removed() {
        if (current != null) current.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }
}
