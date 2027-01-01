package dev.minephone.economy;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.banking.BankManager;
import dev.minephone.config.ModConfig;
import dev.minephone.social.NotifyManager;
import dev.minephone.storage.DataStore;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;
import net.minecraft.util.Prediction;

/** Server-authoritative player marketplace (Minecraft 26.3 / Mojang mappings). */
public final class MarketplaceManager {
    private MarketplaceManager() {
    }

    private static JsonObject market() {
        return DataStore.section("market");
    }

    public static JsonArray listings() {
        return DataStore.arr(market(), "listings");
    }

    private static JsonArray history() {
        return DataStore.arr(market(), "history");
    }

    public static synchronized String createListing(ServerPlayer seller, String itemId, int count, long price) {
        if (count <= 0 || count > ModConfig.INSTANCE.maxMarketQuantity) return "Invalid quantity";
        if (price <= 0 || price > ModConfig.INSTANCE.maxMarketListingPrice) return "Invalid price";
        Identifier id;
        try {
            id = Identifier.parse(itemId);
        } catch (Exception e) {
            return "Invalid item";
        }
        Item item = BuiltInRegistries.ITEM.getValue(id);
        if (item == Items.AIR) return "Invalid item";

        JsonArray list = listings();
        int mine = 0;
        String sellerId = seller.getStringUUID();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getAsJsonObject().get("sellerUuid").getAsString().equals(sellerId)) mine++;
        }
        if (mine >= 16) return "Listing limit reached (16)";

        if (!removeFromInventory(seller.getInventory(), item, count)) return "You do not have enough of that item";
        JsonObject l = new JsonObject();
        l.addProperty("id", UUID.randomUUID().toString().substring(0, 13));
        l.addProperty("sellerUuid", sellerId);
        l.addProperty("sellerName", seller.getScoreboardName());
        l.addProperty("itemId", itemId);
        l.addProperty("count", count);
        l.addProperty("price", price);
        l.addProperty("createdAt", System.currentTimeMillis());
        list.add(l);
        DataStore.markDirty();
        return null;
    }

    /** Removes exactly `count` items of `item` from the container, or nothing. */
    public static boolean removeFromInventory(Container inv, Item item, int count) {
        int have = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() == item) have += s.getCount();
        }
        if (have < count) return false;
        int left = count;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() == item) {
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
                if (s.isEmpty()) inv.setItem(i, ItemStack.EMPTY);
            }
        }
        inv.setChanged();
        return left == 0;
    }

    public static synchronized String cancelListing(String listingId, ServerPlayer player) {
        JsonArray list = listings();
        for (int i = 0; i < list.size(); i++) {
            JsonObject l = list.get(i).getAsJsonObject();
            if (l.get("id").getAsString().equals(listingId)) {
                if (!l.get("sellerUuid").getAsString().equals(player.getStringUUID())) return "Not your listing";
                Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(l.get("itemId").getAsString()));
                int count = l.get("count").getAsInt();
                list.remove(i);
                ItemStack stack = new ItemStack(item, count);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false, Prediction.SERVER_ONLY);
                }
                player.getInventory().setChanged();
                DataStore.markDirty();
                return null;
            }
        }
        return "Listing not found";
    }

    public static synchronized String buy(String listingId, ServerPlayer buyer) {
        if (!dev.minephone.sim.SimManager.isActive(buyer.getUUID())) return "Your SIM is blocked";
        if (BankManager.getAccount(buyer.getUUID()) == null) return "Open a DRX Money account first";
        JsonArray list = listings();
        for (int i = 0; i < list.size(); i++) {
            JsonObject l = list.get(i).getAsJsonObject();
            if (!l.get("id").getAsString().equals(listingId)) continue;
            String sellerUuidStr = l.get("sellerUuid").getAsString();
            if (sellerUuidStr.equals(buyer.getStringUUID())) return "Cannot buy your own listing";
            long price = l.get("price").getAsLong();
            if (BankManager.balance(buyer.getUUID()) < price) return "Insufficient balance";
            UUID sellerUuid = UUID.fromString(sellerUuidStr);
            if (BankManager.getAccount(sellerUuid) == null) return "Seller has no bank account";
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(l.get("itemId").getAsString()));
            if (item == Items.AIR) return "Item unavailable";
            int count = l.get("count").getAsInt();
            ItemStack stack = new ItemStack(item, count);
            if (!BankManager.debit(buyer.getUUID(), price, "MARKET_BUY", "Bought " + item.getDefaultInstance().getHoverName().getString() + " x" + count + " from " + l.get("sellerName").getAsString(), l.get("sellerName").getAsString())) {
                return "Insufficient balance";
            }
            list.remove(i);
            if (!buyer.getInventory().add(stack)) buyer.drop(stack, false, Prediction.SERVER_ONLY);
            buyer.getInventory().setChanged();
            long tax = Math.round(price * Math.max(0.0, ModConfig.INSTANCE.marketTaxPercent) / 100.0);
            long payout = Math.max(0L, price - tax);
            BankManager.credit(sellerUuid, payout, "MARKET_SELL", "Sold " + item.getDefaultInstance().getHoverName().getString() + " x" + count + " to " + buyer.getScoreboardName(), buyer.getScoreboardName());
            NotifyManager.push(sellerUuid, "market", "Marketplace", "Sold " + item.getDefaultInstance().getHoverName().getString() + " x" + count + " for $" + payout);
            NotifyManager.push(buyer.getUUID(), "market", "Marketplace", "Bought " + item.getDefaultInstance().getHoverName().getString() + " x" + count + " for $" + price);

            JsonObject h = new JsonObject();
            h.addProperty("t", System.currentTimeMillis());
            h.addProperty("listingId", listingId);
            h.addProperty("itemId", l.get("itemId").getAsString());
            h.addProperty("count", count);
            h.addProperty("price", price);
            h.addProperty("sellerUuid", sellerUuidStr);
            h.addProperty("sellerName", l.get("sellerName").getAsString());
            h.addProperty("buyerUuid", buyer.getStringUUID());
            h.addProperty("buyerName", buyer.getScoreboardName());
            history().add(h);
            DataStore.markDirty();
            return null;
        }
        return "Listing no longer exists";
    }

    public static JsonObject snapshot() {
        JsonObject out = new JsonObject();
        out.add("listings", listings().deepCopy());
        JsonArray hist = new JsonArray();
        for (int i = history().size() - 1; i >= 0 && hist.size() < 40; i--) hist.add(history().get(i));
        out.add("history", hist);
        return out;
    }
}
