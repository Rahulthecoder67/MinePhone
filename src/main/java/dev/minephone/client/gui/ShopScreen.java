package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Custom economy villager trading GUI (DRX shop): buy/sell resources for $ with confirmation. */
public class ShopScreen extends Screen {
    private static final int W = 300, H = 210;
    private final String profession;
    private final String display;
    private int confirmIndex = -1;
    private boolean confirmBuy = true;
    private int scroll = 0;

    public ShopScreen(String profession, String display) {
        super(Component.literal("DRX " + display + " Villager"));
        this.profession = profession;
        this.display = display;
    }

    @Override
    protected void init() {
        MinePhoneClient.send("shop_request", profRequest());
    }

    private JsonObject profRequest() {
        JsonObject o = new JsonObject();
        o.addProperty("profession", profession);
        return o;
    }

    private JsonObject shop() {
        if (ClientState.shop.has("profession") && ClientState.shop.get("profession").getAsString().equals(profession)) return ClientState.shop;
        return null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xAA000000);
        int ox = (this.width - W) / 2;
        int oy = (this.height - H) / 2;
        Ui.rect(ctx, ox, oy, W, H, Theme.BG);
        ctx.outline(ox, oy, W, H, Theme.GOLD);
        Ui.rect(ctx, ox, oy, W, 24, Theme.SURFACE);
        Ui.text(ctx, this.font, "DRX " + display + " Villager", ox + 10, oy + 8, Theme.GOLD);
        Ui.right(ctx, this.font, "Balance: $" + String.format("%,d", ClientState.balance()), ox + W - 10, oy + 8, Theme.OK);

        JsonObject s = shop();
        if (s == null) {
            Ui.center(ctx, this.font, "Loading offers...", ox + W / 2, oy + 100, Theme.MUTED);
            return;
        }
        JsonArray offers = s.getAsJsonArray("offers");
        int rowH = 26;
        int y = oy + 30 - scroll;
        int clipTop = oy + 28, clipBottom = oy + H - 30;
        for (int i = 0; i < offers.size(); i++) {
            JsonObject o = offers.get(i).getAsJsonObject();
            if (y + rowH > clipTop && y < clipBottom) {
                Ui.card(ctx, ox + 8, y, W - 16, rowH - 2, Theme.CARD, false);
                try {
                    ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(o.get("item").getAsString())));
                    ctx.fakeItem(stack, ox + 12, y + 3);
                    Ui.trimText(ctx, this.font, stack.getHoverName().getString(), ox + 34, y + 7, 110, Theme.TEXT);
                } catch (Throwable ignored) {
                    Ui.text(ctx, this.font, o.get("item").getAsString(), ox + 34, y + 7, Theme.TEXT);
                }
                Ui.text(ctx, this.font, "Buy $" + o.get("buy").getAsLong(), ox + 148, y + 3, Theme.OK);
                Ui.text(ctx, this.font, "Sell $" + o.get("sell").getAsLong(), ox + 148, y + 13, Theme.ACCENT2);
                boolean hb = hit(mouseX, mouseY, ox + W - 70, y + 4, 28, 18);
                boolean hs = hit(mouseX, mouseY, ox + W - 40, y + 4, 28, 18);
                Ui.button(ctx, this.font, "Buy", ox + W - 70, y + 4, 28, 18, Theme.OK, 0xFF06281F, hb);
                Ui.button(ctx, this.font, "Sell", ox + W - 40, y + 4, 28, 18, Theme.ACCENT2, 0xFF06283D, hs);
            }
            y += rowH;
        }
        if (confirmIndex >= 0 && confirmIndex < offers.size()) {
            JsonObject o = offers.get(confirmIndex).getAsJsonObject();
            int bx = ox + 20, by = oy + H / 2 - 30, bw = W - 40, bh = 74;
            Ui.rect(ctx, bx, by, bw, bh, 0xFF16202E);
            ctx.outline(bx, by, bw, bh, Theme.GOLD);
            Ui.center(ctx, this.font, "Confirm " + (confirmBuy ? "purchase" : "sale") + " (1 item)", ox + W / 2, by + 8, Theme.GOLD);
            long price = o.get(confirmBuy ? "sell" : "buy").getAsLong();
            Ui.center(ctx, this.font, itemName(o.get("item").getAsString()) + " for $" + price, ox + W / 2, by + 22, Theme.TEXT);
            boolean hy = hit(mouseX, mouseY, bx + 14, by + 42, 100, 22);
            boolean hn = hit(mouseX, mouseY, bx + bw - 114, by + 42, 100, 22);
            Ui.button(ctx, this.font, "Confirm", bx + 14, by + 42, 100, 22, Theme.OK, 0xFF06281F, hy);
            Ui.button(ctx, this.font, "Cancel", bx + bw - 114, by + 42, 100, 22, Theme.CARD2, Theme.TEXT, hn);
        }
        Ui.button(ctx, this.font, "Close", ox + W / 2 - 40, oy + H - 26, 80, 20, Theme.CARD2, Theme.TEXT, hit(mouseX, mouseY, ox + W / 2 - 40, oy + H - 26, 80, 20));
    }

    private String itemName(String id) {
        try {
            return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)).getDefaultInstance().getHoverName().getString();
        } catch (Throwable t) {
            return id;
        }
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.buttonInfo().button();
        int ox = (this.width - W) / 2;
        int oy = (this.height - H) / 2;
        JsonObject s = shop();
        if (s == null) return true;
        JsonArray offers = s.getAsJsonArray("offers");
        if (confirmIndex >= 0 && confirmIndex < offers.size()) {
            int bx = ox + 20, by = oy + H / 2 - 30, bw = W - 40;
            if (hit(mouseX, mouseY, bx + 14, by + 42, 100, 22)) {
                JsonObject o = new JsonObject();
                o.addProperty("profession", profession);
                o.addProperty("item", offers.get(confirmIndex).getAsJsonObject().get("item").getAsString());
                o.addProperty("count", 1);
                MinePhoneClient.send(confirmBuy ? "shop_buy" : "shop_sell", o);
                SoundSynth.success();
                confirmIndex = -1;
                return true;
            }
            if (hit(mouseX, mouseY, bx + bw - 114, by + 42, 100, 22)) {
                confirmIndex = -1;
                SoundSynth.click();
                return true;
            }
            return true;
        }
        if (hit(mouseX, mouseY, ox + W / 2 - 40, oy + H - 26, 80, 20)) {
            this.onClose();
            return true;
        }
        int rowH = 26;
        int y = oy + 30 - scroll;
        for (int i = 0; i < offers.size(); i++) {
            if (y + rowH > oy + 28 && y < oy + H - 30) {
                if (hit(mouseX, mouseY, ox + W - 70, y + 4, 28, 18)) {
                    confirmIndex = i;
                    confirmBuy = true;
                    SoundSynth.click();
                    return true;
                }
                if (hit(mouseX, mouseY, ox + W - 40, y + 4, 28, 18)) {
                    confirmIndex = i;
                    confirmBuy = false;
                    SoundSynth.click();
                    return true;
                }
            }
            y += rowH;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        double amount = verticalAmount;
        JsonObject s = shop();
        if (s == null) return true;
        int rows = s.getAsJsonArray("offers").size();
        int maxScroll = Math.max(0, rows * 26 - (H - 60));
        scroll = (int) Math.max(0, Math.min(maxScroll, scroll - amount * 18));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
