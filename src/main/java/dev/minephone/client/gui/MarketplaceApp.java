package dev.minephone.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public class MarketplaceApp extends App {
    private static final int TAB_BROWSE = 0, TAB_SELL = 1, TAB_HISTORY = 2;
    private int tab = TAB_BROWSE;
    private final TextField search = new TextField("Search items...", 24);
    private final TextField priceField = new TextField("Price $", 9);
    private final TextField qtyField = new TextField("Qty", 4);
    private int selectedSlot = -1;
    private int scroll = 0;
    private String confirmId = null;
    private String selectedSlotLabel = "hand";

    public MarketplaceApp() {
        priceField.numeric = true;
        qtyField.numeric = true;
        qtyField.set("1");
    }

    @Override
    public String title() {
        return "Marketplace";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("market_snapshot", new JsonObject());
    }

    private List<JsonObject> filteredListings() {
        List<JsonObject> out = new ArrayList<>();
        JsonArray l = ClientState.market.has("listings") ? ClientState.market.getAsJsonArray("listings") : new JsonArray();
        String q = search.text.toLowerCase().trim();
        for (int i = 0; i < l.size(); i++) {
            JsonObject o = l.get(i).getAsJsonObject();
            String item = o.get("itemId").getAsString();
            String seller = o.get("sellerName").getAsString();
            if (!q.isEmpty() && !item.toLowerCase().contains(q) && !seller.toLowerCase().contains(q)) continue;
            out.add(o);
        }
        return out;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Marketplace", "Bal $" + String.format("%,d", ClientState.balance()));
        String[] tabs = {"Browse", "Sell", "History"};
        for (int i = 0; i < 3; i++) {
            int bx = 10 + i * 79;
            Ui.button(ctx, tr, tabs[i], bx, 54, 74, 20, tab == i ? Theme.GOLD : Theme.CARD, tab == i ? 0xFF1F1300 : Theme.TEXT, hit(mx, my, bx, 54, 74, 20));
        }
        if (tab == TAB_BROWSE) renderBrowse(ctx, tr, now, mx, my);
        else if (tab == TAB_SELL) renderSell(ctx, tr, mx, my);
        else renderHistory(ctx, tr, now);
    }

    private void renderBrowse(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my) {
        search.render(ctx, tr, 10, 82, Ui.W - 20, 20);
        List<JsonObject> list = filteredListings();
        if (confirmId != null) {
            for (JsonObject o : list) {
                if (o.get("id").getAsString().equals(confirmId)) {
                    Ui.card(ctx, 16, 120, Ui.W - 32, 130, 0xFF1A2433, false);
                    ctx.outline(16, 120, Ui.W - 32, 130, Theme.GOLD);
                    Ui.center(ctx, tr, "CONFIRM PURCHASE", Ui.W / 2, 130, Theme.GOLD);
                    Ui.center(ctx, tr, itemName(o.get("itemId").getAsString()) + " x" + o.get("count").getAsInt(), Ui.W / 2, 148, Theme.TEXT);
                    Ui.center(ctx, tr, "Price: $" + String.format("%,d", o.get("price").getAsLong()), Ui.W / 2, 162, Theme.TEXT);
                    Ui.center(ctx, tr, "Seller: " + o.get("sellerName").getAsString(), Ui.W / 2, 176, Theme.MUTED);
                    boolean hy = hit(mx, my, 26, 206, 92, 26);
                    boolean hn = hit(mx, my, 132, 206, 92, 26);
                    Ui.button(ctx, tr, "Buy", 26, 206, 92, 26, Theme.OK, 0xFF06281F, hy);
                    Ui.button(ctx, tr, "Cancel", 132, 206, 92, 26, Theme.CARD2, Theme.TEXT, hn);
                    return;
                }
            }
            confirmId = null;
        }
        if (list.isEmpty()) {
            Ui.center(ctx, tr, "No listings match", Ui.W / 2, 140, Theme.MUTED);
            return;
        }
        int y = 108 - scroll;
        for (int i = 0; i < list.size(); i++) {
            JsonObject o = list.get(i);
            if (y > 100) {
                if (y + 42 > 48 && y < Ui.CONTENT_BOTTOM) {
                    boolean mine = o.get("sellerUuid").getAsString().equals(playerUuid());
                    Ui.card(ctx, 10, y, Ui.W - 20, 40, Theme.CARD, false);
                    renderItemIcon(ctx, o.get("itemId").getAsString(), 14, y + 6);
                    Ui.trimText(ctx, tr, itemName(o.get("itemId").getAsString()) + " x" + o.get("count").getAsInt(), 34, y + 6, 120, Theme.TEXT);
                    Ui.text(ctx, tr, "by " + o.get("sellerName").getAsString(), 34, y + 19, Theme.MUTED);
                    Ui.right(ctx, tr, "$" + String.format("%,d", o.get("price").getAsLong()), Ui.W - 14, y + 6, Theme.GOLD);
                    if (mine) {
                        boolean hc = hit(mx, my, Ui.W - 60, y + 18, 48, 16);
                        Ui.button(ctx, tr, "Cancel", Ui.W - 60, y + 18, 48, 16, Theme.DANGER, Theme.TEXT, hc);
                    } else {
                        boolean hb = hit(mx, my, Ui.W - 54, y + 18, 42, 16);
                        Ui.button(ctx, tr, "Buy", Ui.W - 54, y + 18, 42, 16, Theme.OK, 0xFF06281F, hb);
                    }
                }
            }
            y += 44;
        }
    }

    private void renderSell(GuiGraphicsExtractor ctx, Font tr, double mx, double my) {
        Ui.text(ctx, tr, "List an item from your inventory", 12, 82, Theme.MUTED);
        selectedSlotLabel = "hand";
        Ui.card(ctx, 10, 96, Ui.W - 20, 54, Theme.CARD, false);
        try {
            var p = net.minecraft.client.Minecraft.getInstance().player;
            ItemStack hand = p != null ? p.getMainHandItem() : ItemStack.EMPTY;
            if (!hand.isEmpty()) {
                Ui.text(ctx, tr, "Hand: " + hand.getHoverName().getString() + " x" + hand.getCount(), 18, 106, Theme.TEXT);
                Ui.text(ctx, tr, "ID: " + BuiltInRegistries.ITEM.getKey(hand.getItem()), 18, 120, Theme.MUTED);
                Ui.text(ctx, tr, "Hold the item you want to sell, set qty & price.", 18, 134, Theme.MUTED);
            } else {
                Ui.text(ctx, tr, "Hold an item in your main hand.", 18, 106, Theme.WARN);
                Ui.text(ctx, tr, "Then set qty & price and tap List.", 18, 120, Theme.MUTED);
            }
        } catch (Throwable ignored) {
        }
        qtyField.render(ctx, tr, 10, 160, Ui.W - 20, 22);
        priceField.render(ctx, tr, 10, 190, Ui.W - 20, 22);
        long total = priceField.longValue() * Math.max(1, qtyField.intValue());
        Ui.text(ctx, tr, "Total: $" + String.format("%,d", total), 12, 220, Theme.GOLD);
        boolean h = hit(mx, my, 10, 240, Ui.W - 20, 26);
        Ui.button(ctx, tr, "List for sale", 10, 240, Ui.W - 20, 26, Theme.GOLD, 0xFF1F1300, h);
        Ui.text(ctx, tr, "Max 16 listings per player. Server verifies items.", 12, 276, Theme.MUTED);
    }

    private void renderHistory(GuiGraphicsExtractor ctx, Font tr, long now) {
        JsonArray hist = ClientState.market.has("history") ? ClientState.market.getAsJsonArray("history") : new JsonArray();
        if (hist.size() == 0) {
            Ui.center(ctx, tr, "No sales or purchases yet", Ui.W / 2, 140, Theme.MUTED);
            return;
        }
        int y = 82;
        String me = playerUuid();
        for (int i = 0; i < hist.size() && y < Ui.CONTENT_BOTTOM - 22; i++) {
            JsonObject h = hist.get(i).getAsJsonObject();
            boolean sold = me.equals(h.get("sellerUuid").getAsString());
            Ui.card(ctx, 10, y, Ui.W - 20, 32, Theme.CARD, false);
            Ui.text(ctx, tr, (sold ? "SOLD: " : "BOUGHT: ") + itemName(h.get("itemId").getAsString()) + " x" + h.get("count").getAsInt(), 16, y + 5, sold ? Theme.OK : Theme.ACCENT2);
            Ui.text(ctx, tr, (sold ? "to " + h.get("buyerName").getAsString() : "from " + h.get("sellerName").getAsString()) + "  " + Ui.timeAgo(h.get("t").getAsLong(), now), 16, y + 18, Theme.MUTED);
            Ui.right(ctx, tr, "$" + String.format("%,d", h.get("price").getAsLong()), Ui.W - 16, y + 5, Theme.GOLD);
            y += 36;
        }
    }

    private static String playerUuid() {
        try { return net.minecraft.client.Minecraft.getInstance().player.getStringUUID(); } catch (Throwable t) { return ""; }
    }

    private static String itemName(String id) {
        try {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
            return item.getDefaultInstance().getHoverName().getString();
        } catch (Throwable t) {
            return id;
        }
    }

    private void renderItemIcon(GuiGraphicsExtractor ctx, String id, int x, int y) {
        try {
            ItemStack st = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
            int ix = x;
            int iy = y;
            ctx.pose().pushMatrix();
            ctx.pose().translate(ix,  iy);
            ctx.pose().scale(0.6f,  0.6f);
            ctx.fakeItem(st, 0, 0);
            ctx.pose().popMatrix();
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < 3; i++) {
            int bx = 10 + i * 79;
            if (hit(mx, my, bx, 54, 74, 20)) {
                SoundSynth.click();
                tab = i;
                confirmId = null;
                return true;
            }
        }
        if (tab == TAB_BROWSE) {
            search.click(mx, my, 10, 82, Ui.W - 20, 20);
            if (confirmId != null) {
                if (hit(mx, my, 26, 206, 92, 26)) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", confirmId);
                    MinePhoneClient.send("market_buy", o);
                    SoundSynth.success();
                    confirmId = null;
                    return true;
                }
                if (hit(mx, my, 132, 206, 92, 26)) {
                    SoundSynth.click();
                    confirmId = null;
                    return true;
                }
                return true;
            }
            List<JsonObject> list = filteredListings();
            int y = 108 - scroll;
            for (int i = 0; i < list.size(); i++) {
                JsonObject o = list.get(i);
                if (y + 42 > 48 && y < Ui.CONTENT_BOTTOM) {
                    boolean mine = o.get("sellerUuid").getAsString().equals(playerUuid());
                    if (mine && y > 100 && hit(mx, my, Ui.W - 60, y + 18, 48, 16)) {
                        JsonObject c = new JsonObject();
                        c.addProperty("id", o.get("id").getAsString());
                        MinePhoneClient.send("market_cancel", c);
                        SoundSynth.click();
                        return true;
                    }
                    if (!mine && y > 100 && hit(mx, my, Ui.W - 54, y + 18, 42, 16)) {
                        confirmId = o.get("id").getAsString();
                        SoundSynth.click();
                        return true;
                    }
                }
                y += 44;
            }
        } else if (tab == TAB_SELL) {
            qtyField.click(mx, my, 10, 160, Ui.W - 20, 22);
            priceField.click(mx, my, 10, 190, Ui.W - 20, 22);
            if (hit(mx, my, 10, 240, Ui.W - 20, 26)) {
                try {
                    var p = net.minecraft.client.Minecraft.getInstance().player;
                    ItemStack hand = p != null ? p.getMainHandItem() : ItemStack.EMPTY;
                    if (hand.isEmpty()) { SoundSynth.error(); ClientState.pushToast("Hold an item to sell", System.currentTimeMillis()); return true; }
                    int qty = qtyField.intValue();
                    long price = priceField.longValue();
                    if (qty <= 0 || price <= 0) { SoundSynth.error(); ClientState.pushToast("Set quantity and price", System.currentTimeMillis()); return true; }
                    JsonObject o = new JsonObject();
                    o.addProperty("itemId", BuiltInRegistries.ITEM.getKey(hand.getItem()).toString());
                    o.addProperty("count", qty);
                    o.addProperty("price", price);
                    MinePhoneClient.send("market_list", o);
                    SoundSynth.success();
                } catch (Throwable ignored) {
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (tab == TAB_BROWSE) scroll = (int) Math.max(0, Math.min(600, scroll - amount * 16));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return search.keyPressed(keyCode) || qtyField.keyPressed(keyCode) || priceField.keyPressed(keyCode);
    }

    @Override
    public boolean charTyped(char chr) {
        return search.charTyped(chr) || qtyField.charTyped(chr) || priceField.charTyped(chr);
    }

    @Override
    public boolean isTextFieldFocused() {
        return search.focused || qtyField.focused || priceField.focused;
    }
}
