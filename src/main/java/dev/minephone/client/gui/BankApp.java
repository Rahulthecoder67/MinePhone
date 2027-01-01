package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class BankApp extends App {
    private static final int TAB_HOME = 0, TAB_SEND = 1, TAB_CASH = 2, TAB_HISTORY = 3;
    private int tab = TAB_HOME;
    private final TextField amountField = new TextField("Amount $", 10);
    private final TextField toField = new TextField("Recipient username", 20);
    private final TextField depositField = new TextField("Dollars (mult of 50)", 10);
    private final TextField withdrawField = new TextField("Dollars (mult of 50)", 10);
    private int scroll = 0;

    public BankApp() {
        amountField.numeric = true;
        depositField.numeric = true;
        withdrawField.numeric = true;
    }

    @Override
    public String title() {
        return "DRX Money";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("hello", new JsonObject());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "DRX Money", ClientState.hasAccount() ? "DRX BANK" : "");
        if (!ClientState.hasAccount()) {
            renderWelcome(ctx, tr, mx, my);
            return;
        }
        JsonObject bank = ClientState.bank;
        // Balance card
        Ui.card(ctx, 10, 56, Ui.W - 20, 64, 0xFF12332B, false);
        ctx.outline(10, 56, Ui.W - 20, 64, Theme.OK);
        Ui.text(ctx, tr, "DRX BANK", 20, 64, Theme.OK);
        Ui.text(ctx, tr, "$ " + String.format("%,d", ClientState.balance()), 20, 78, Theme.TEXT);
        Ui.right(ctx, tr, bank.get("accountNumber").getAsString(), Ui.W - 20, 64, Theme.MUTED);
        Ui.right(ctx, tr, bank.get("ownerName").getAsString(), Ui.W - 20, 100, Theme.MUTED);

        // Tabs
        String[] tabs = {"Home", "Send", "Cash", "History"};
        for (int i = 0; i < tabs.length; i++) {
            int bx = 10 + i * 58;
            boolean active = tab == i;
            Ui.button(ctx, tr, tabs[i], bx, 128, 54, 20, active ? Theme.OK : Theme.CARD, active ? 0xFF06281F : Theme.TEXT,
                    hit(mx, my, bx, 128, 54, 20));
        }

        switch (tab) {
            case TAB_HOME -> renderHome(ctx, tr);
            case TAB_SEND -> renderSend(ctx, tr, mx, my);
            case TAB_CASH -> renderCash(ctx, tr, mx, my);
            case TAB_HISTORY -> renderHistory(ctx, tr);
            default -> {
            }
        }
    }

    private void renderWelcome(GuiGraphicsExtractor ctx, Font tr, double mx, double my) {
        Ui.card(ctx, 12, 64, Ui.W - 24, 100, Theme.CARD, false);
        Ui.center(ctx, tr, "DRX MONEY", Ui.W / 2, 78, Theme.OK);
        Ui.center(ctx, tr, "In-game bank of MinePhone", Ui.W / 2, 94, Theme.MUTED);
        Ui.center(ctx, tr, "Requires an ACTIVE virtual SIM", Ui.W / 2, 112, Theme.WARN);
        Ui.center(ctx, tr, "1 account per player", Ui.W / 2, 128, Theme.MUTED);
        boolean hover = hit(mx, my, 40, 180, Ui.W - 80, 24);
        Ui.button(ctx, tr, "Open DRX Account", 40, 180, Ui.W - 80, 24, Theme.OK, 0xFF06281F, hover);
    }

    private void renderHome(GuiGraphicsExtractor ctx, Font tr) {
        Ui.card(ctx, 10, 156, Ui.W - 20, 56, Theme.SURFACE, false);
        Ui.text(ctx, tr, "Account Details", 18, 164, Theme.ACCENT2);
        Ui.text(ctx, tr, "Account No: " + ClientState.bank.get("accountNumber").getAsString(), 18, 178, Theme.TEXT);
        Ui.text(ctx, tr, "Opened: " + Ui.date(ClientState.bank.get("createdAt").getAsLong()), 18, 192, Theme.MUTED);

        Ui.card(ctx, 10, 220, Ui.W - 20, 76, Theme.SURFACE, false);
        Ui.text(ctx, tr, "Quick Info", 18, 228, Theme.ACCENT2);
        Ui.text(ctx, tr, "Deposit: convert emeralds -> $", 18, 244, Theme.MUTED);
        Ui.text(ctx, tr, "Rate: 1 emerald = $" + ClientState.emeraldRate, 18, 258, Theme.MUTED);
        Ui.text(ctx, tr, "Send money to any bank player", 18, 272, Theme.MUTED);
        Ui.text(ctx, tr, "Balance shown bottom-right HUD", 18, 286, Theme.MUTED);
    }

    private void renderSend(GuiGraphicsExtractor ctx, Font tr, double mx, double my) {
        Ui.text(ctx, tr, "Send money to a player", 14, 162, Theme.MUTED);
        toField.render(ctx, tr, 10, 178, Ui.W - 20, 22);
        amountField.render(ctx, tr, 10, 206, Ui.W - 20, 22);
        boolean hover = hit(mx, my, 10, 236, Ui.W - 20, 24);
        Ui.button(ctx, tr, "Send $" + amountField.longValue(), 10, 236, Ui.W - 20, 24, Theme.ACCENT, Theme.TEXT, hover);
        Ui.text(ctx, tr, "Recipient must have opened a DRX account.", 12, 270, Theme.MUTED);
    }

    private void renderCash(GuiGraphicsExtractor ctx, Font tr, double mx, double my) {
        Ui.text(ctx, tr, "Emerald cash exchange ($" + ClientState.emeraldRate + " per emerald)", 12, 160, Theme.MUTED);
        Ui.text(ctx, tr, "Deposit emeralds into bank", 12, 178, Theme.OK);
        depositField.render(ctx, tr, 10, 192, Ui.W - 20, 22);
        boolean hb = hit(mx, my, 10, 220, Ui.W - 20, 22);
        Ui.button(ctx, tr, "Deposit", 10, 220, Ui.W - 20, 22, Theme.OK, 0xFF06281F, hb);
        Ui.text(ctx, tr, "Withdraw bank money as emeralds", 12, 254, Theme.ACCENT2);
        withdrawField.render(ctx, tr, 10, 268, Ui.W - 20, 22);
        boolean hw = hit(mx, my, 10, 296, Ui.W - 20, 22);
        Ui.button(ctx, tr, "Withdraw", 10, 296, Ui.W - 20, 22, Theme.ACCENT2, 0xFF06283D, hw);
    }

    private void renderHistory(GuiGraphicsExtractor ctx, Font tr) {
        JsonArray tx = ClientState.bank.has("tx") ? ClientState.bank.getAsJsonArray("tx") : new JsonArray();
        if (tx.size() == 0) {
            Ui.center(ctx, tr, "No transactions yet", Ui.W / 2, 170, Theme.MUTED);
            return;
        }
        int y = 156;
        for (int i = 0; i < tx.size() && y < Ui.CONTENT_BOTTOM - 20; i++) {
            JsonObject t = tx.get(i).getAsJsonObject();
            long amt = t.get("amount").getAsLong();
            Ui.card(ctx, 10, y, Ui.W - 20, 30, Theme.CARD, false);
            Ui.text(ctx, tr, t.get("type").getAsString(), 16, y + 5, amt >= 0 ? Theme.OK : Theme.DANGER);
            Ui.right(ctx, tr, (amt >= 0 ? "+$" : "-$") + String.format("%,d", Math.abs(amt)), Ui.W - 16, y + 5, amt >= 0 ? Theme.OK : Theme.DANGER);
            Ui.trimText(ctx, tr, t.get("note").getAsString(), 16, y + 17, Ui.W - 46, Theme.MUTED);
            y += 33;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!ClientState.hasAccount()) {
            if (hit(mx, my, 40, 180, Ui.W - 80, 24)) {
                SoundSynth.click();
                MinePhoneClient.send("bank_open", new JsonObject());
                return true;
            }
            return false;
        }
        for (int i = 0; i < 4; i++) {
            int bx = 10 + i * 58;
            if (hit(mx, my, bx, 128, 54, 20)) {
                SoundSynth.click();
                tab = i;
                return true;
            }
        }
        if (tab == TAB_SEND) {
            toField.click(mx, my, 10, 178, Ui.W - 20, 22);
            amountField.click(mx, my, 10, 206, Ui.W - 20, 22);
            if (hit(mx, my, 10, 236, Ui.W - 20, 24)) {
                long amt = amountField.longValue();
                String to = toField.text.trim();
                if (amt <= 0 || to.isEmpty()) {
                    SoundSynth.error();
                } else {
                    JsonObject o = new JsonObject();
                    o.addProperty("to", to);
                    o.addProperty("amount", amt);
                    MinePhoneClient.send("bank_transfer", o);
                    amountField.set("");
                    SoundSynth.success();
                }
                return true;
            }
        } else if (tab == TAB_CASH) {
            depositField.click(mx, my, 10, 192, Ui.W - 20, 22);
            withdrawField.click(mx, my, 10, 268, Ui.W - 20, 22);
            if (hit(mx, my, 10, 220, Ui.W - 20, 22) && depositField.longValue() > 0) {
                JsonObject o = new JsonObject();
                o.addProperty("amount", depositField.longValue());
                MinePhoneClient.send("bank_deposit", o);
                SoundSynth.click();
                depositField.set("");
                return true;
            }
            if (hit(mx, my, 10, 296, Ui.W - 20, 22) && withdrawField.longValue() > 0) {
                JsonObject o = new JsonObject();
                o.addProperty("amount", withdrawField.longValue());
                MinePhoneClient.send("bank_withdraw", o);
                SoundSynth.click();
                withdrawField.set("");
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return toField.keyPressed(keyCode) || amountField.keyPressed(keyCode) || depositField.keyPressed(keyCode) || withdrawField.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return toField.charTyped(chr) || amountField.charTyped(chr) || depositField.charTyped(chr) || withdrawField.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return toField.focused || amountField.focused || depositField.focused || withdrawField.focused;
    }

    @Override
    public boolean onNavBack() {
        return false;
    }
}
