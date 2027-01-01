package dev.minephone.client.gui;

import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class AppSearchApp extends App {
    private final TextField field = new TextField("Search apps...", 24);
    private static final String[][] APPS = {
            {"Camera", "camera"}, {"Gallery", "gallery"}, {"SIM Manager", "sim"}, {"Bank", "bank"},
            {"Contacts", "contacts"}, {"Messages", "messages"}, {"Calls", "calls"}, {"MineGram", "minegram"},
            {"MineTube", "minetube"}, {"Marketplace", "market"}, {"Flappy Bird", "flappy"}, {"Settings", "settings"},
            {"GPS", "gps"}
    };

    @Override
    public String title() {
        return "Search";
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Apps", null);
        field.render(ctx, tr, 12, 56, Ui.W - 24, 20);
        String q = field.text.toLowerCase().trim();
        int y = 84;
        for (int i = 0; i < APPS.length; i++) {
            if (!q.isEmpty() && !APPS[i][0].toLowerCase().contains(q)) continue;
            boolean hover = hit(mx, my, 12, y, Ui.W - 24, 22);
            Ui.card(ctx, 12, y, Ui.W - 24, 22, Theme.CARD, hover);
            Ui.text(ctx, tr, APPS[i][0], 20, y + 7, Theme.TEXT);
            Ui.right(ctx, tr, "Open", Ui.W - 20, y + 7, Theme.ACCENT2);
            y += 26;
            if (y > Ui.CONTENT_BOTTOM - 30) break;
        }
    }

    private void openByName(String name) {
        SoundSynth.click();
        switch (name) {
            case "Camera" -> phone.push(new CameraApp());
            case "Gallery" -> phone.push(new GalleryApp());
            case "SIM Manager" -> phone.push(new SimApp());
            case "Bank" -> phone.push(new BankApp());
            case "Contacts" -> phone.push(new ContactsApp());
            case "Messages" -> phone.push(new MessagesApp());
            case "Calls" -> phone.push(new CallsApp());
            case "MineGram" -> phone.push(new MineGramApp());
            case "MineTube" -> phone.push(new MineTubeApp());
            case "Marketplace" -> phone.push(new MarketplaceApp());
            case "Flappy Bird" -> phone.push(new FlappyApp());
            case "Settings" -> phone.push(new SettingsApp());
            case "GPS" -> phone.push(new GpsApp());
            default -> {
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        field.click(mx, my, 12, 56, Ui.W - 24, 20);
        String q = field.text.toLowerCase().trim();
        int y = 84;
        for (int i = 0; i < APPS.length; i++) {
            if (!q.isEmpty() && !APPS[i][0].toLowerCase().contains(q)) continue;
            if (hit(mx, my, 12, y, Ui.W - 24, 22)) {
                openByName(APPS[i][0]);
                return true;
            }
            y += 26;
            if (y > Ui.CONTENT_BOTTOM - 30) break;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return field.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return field.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return field.focused;
    }
}
