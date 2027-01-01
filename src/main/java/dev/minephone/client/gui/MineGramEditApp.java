package dev.minephone.client.gui;

import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class MineGramEditApp extends App {
    private final TextField usernameField = new TextField("username", 16);
    private final TextField bioField = new TextField("bio", 100);

    @Override
    public String title() {
        return "Edit Profile";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("minegram_profile", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Edit MineGram Profile", "");
        JsonObject prof = ClientState.mgProfile != null ? ClientState.mgProfile : new JsonObject();
        if (usernameField.text.isEmpty() && prof.has("username")) usernameField.set(prof.get("username").getAsString());
        if (bioField.text.isEmpty() && prof.has("bio")) bioField.set(prof.get("bio").getAsString());

        Ui.text(ctx, tr, "Username", 12, 58, Theme.MUTED);
        usernameField.render(ctx, tr, 10, 70, Ui.W - 20, 22);
        Ui.text(ctx, tr, "Bio", 12, 100, Theme.MUTED);
        bioField.render(ctx, tr, 10, 112, Ui.W - 20, 22);

        boolean hPic = hit(mx, my, 10, 146, Ui.W - 20, 22);
        Ui.button(ctx, tr, "Change profile picture (Camera)", 10, 146, Ui.W - 20, 22, Theme.CARD2, Theme.TEXT, hPic);
        boolean hSave = hit(mx, my, 10, 174, Ui.W - 20, 24);
        Ui.button(ctx, tr, "Save Profile", 10, 174, Ui.W - 20, 24, Theme.PINK, Theme.TEXT, hSave);

        String avatar = prof.has("avatar") ? prof.get("avatar").getAsString() : "";
        if (!avatar.isEmpty()) {
            Ui.text(ctx, tr, "Current profile picture:", 12, 214, Theme.MUTED);
            Ui.rect(ctx, 12, 228, 80, 80, 0xFF05080C);
            if (ImageCache.has("photo_" + avatar)) ImageCache.drawFill(ctx, "photo_" + avatar, 12, 228, 80, 80);
            else {
                JsonObject o = new JsonObject();
                o.addProperty("id", avatar);
                MinePhoneClient.send("photo_get", o);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        usernameField.click(mx, my, 10, 70, Ui.W - 20, 22);
        bioField.click(mx, my, 10, 112, Ui.W - 20, 22);
        if (hit(mx, my, 10, 146, Ui.W - 20, 22)) {
            SoundSynth.click();
            CameraAccess.reset();
            CameraAccess.pendingTarget = "avatar";
            phone.push(new CameraApp());
            return true;
        }
        if (hit(mx, my, 10, 174, Ui.W - 20, 24)) {
            JsonObject o = new JsonObject();
            o.addProperty("username", usernameField.text.trim());
            o.addProperty("bio", bioField.text.trim());
            MinePhoneClient.send("minegram_update", o);
            SoundSynth.success();
            phone.back();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return usernameField.keyPressed(keyCode) || bioField.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return usernameField.charTyped(chr) || bioField.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return usernameField.focused || bioField.focused;
    }
}
