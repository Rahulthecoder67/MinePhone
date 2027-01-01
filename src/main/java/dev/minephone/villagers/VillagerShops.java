package dev.minephone.villagers;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.banking.BankManager;
import dev.minephone.config.ModConfig;
import dev.minephone.economy.MarketplaceManager;
import dev.minephone.sim.SimManager;
import dev.minephone.social.NotifyManager;
import dev.minephone.storage.DataStore;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.Prediction;

/** Custom DRX economy villagers: buy/sell resources for $ with persistent stock + demand-based pricing (26.3). */
public final class VillagerShops {
    public enum Profession {
        MINER("Miner", new String[]{
                "minecraft:coal:6:18", "minecraft:raw_iron:14:40", "minecraft:raw_gold:22:70",
                "minecraft:diamond:120:400", "minecraft:emerald:90:300", "minecraft:redstone:5:15",
                "minecraft:lapis_lazuli:8:22", "minecraft:copper_ingot:6:16", "minecraft:quartz:7:20"
        }),
        BUILDER("Builder", new String[]{
                "minecraft:stone:3:9", "minecraft:cobblestone:2:6", "minecraft:oak_log:6:16",
                "minecraft:glass:5:14", "minecraft:bricks:8:22", "minecraft:oak_planks:4:10",
                "minecraft:sand:2:6", "minecraft:gravel:2:5", "minecraft:white_wool:5:12"
        }),
        FARMER("Farmer", new String[]{
                "minecraft:wheat:4:12", "minecraft:carrot:3:8", "minecraft:potato:3:8",
                "minecraft:beetroot:3:9", "minecraft:apple:5:14", "minecraft:bread:7:18",
                "minecraft:melon_slice:2:7", "minecraft:pumpkin:6:16"
        }),
        BLACKSMITH("Blacksmith", new String[]{
                "minecraft:iron_ingot:25:60", "minecraft:gold_ingot:40:95", "minecraft:iron_sword:60:140",
                "minecraft:iron_pickaxe:60:140", "minecraft:iron_axe:60:140", "minecraft:iron_helmet:120:260",
                "minecraft:iron_chestplate:200:420", "minecraft:iron_leggings:180:380", "minecraft:iron_boots:110:240",
                "minecraft:diamond_sword:500:900"
        });

        public final String display;
        public final Offer[] offers;

        Profession(String display, String[] raw) {
            this.display = display;
            this.offers = new Offer[raw.length];
            for (int i = 0; i < raw.length; i++) {
                String[] p = raw[i].split(":");
                String itemId = p[0] + ":" + p[1];
                offers[i] = new Offer(itemId, Integer.parseInt(p[2]), Integer.parseInt(p[3]));
            }
        }
    }

    public static final class Offer {
        public final String itemId;
        public final int buyPrice;
        public final int sellPrice;
        public final int baseStock = 200;

        Offer(String itemId, int buyPrice, int sellPrice) {
            this.itemId = itemId;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
        }
    }

    private VillagerShops() {
    }

    private static JsonObject shops() {
        return DataStore.section("shops");
    }

    public static JsonObject entry(Profession p, Offer o) {
        JsonObject d = DataStore.obj(shops(), p.name());
        JsonObject e = DataStore.obj(d, o.itemId);
        if (!e.has("stock")) {
            e.addProperty("stock", o.baseStock);
            e.addProperty("demand", 0);
        }
        return e;
    }

    public static int stockOf(Profession p, Offer o) {
        return entry(p, o).get("stock").getAsInt();
    }

    public static double demandFactor(Profession p, Offer o) {
        int net = entry(p, o).get("demand").getAsInt();
        double sens = Math.max(0.0, ModConfig.INSTANCE.villagerDemandSensitivity);
        double f = 1.0 + sens * (net / 10.0);
        return Math.max(0.5, Math.min(2.0, f));
    }

    public static long unitBuyFromPlayer(Profession p, Offer o) {
        double mult = ModConfig.INSTANCE.villagerPriceMultiplier * demandFactor(p, o);
        return Math.max(1L, Math.round(o.buyPrice * mult));
    }

    public static long unitSellToPlayer(Profession p, Offer o) {
        double mult = ModConfig.INSTANCE.villagerPriceMultiplier * demandFactor(p, o);
        return Math.max(1L, Math.round(o.sellPrice * mult));
    }

    public static void recordTrade(Profession p, Offer o, int boughtByPlayer, int soldByPlayer) {
        JsonObject e = entry(p, o);
        int d = e.get("demand").getAsInt() + boughtByPlayer - soldByPlayer;
        e.addProperty("demand", Math.max(-50, Math.min(50, d)));
        e.addProperty("stock", Math.max(0, e.get("stock").getAsInt() - boughtByPlayer + soldByPlayer));
        DataStore.markDirty();
    }

    private static Offer findOffer(Profession prof, String itemId) {
        for (Offer o : prof.offers) if (o.itemId.equals(itemId)) return o;
        return null;
    }

    public static synchronized String sellToVillager(ServerPlayer player, Profession prof, String itemId, int count) {
        if (count <= 0 || count > 64 * 16) return "Invalid quantity";
        if (!SimManager.isActive(player.getUUID())) return "Your SIM is blocked";
        if (BankManager.getAccount(player.getUUID()) == null) return "Open a DRX Money account first";
        Offer offer = findOffer(prof, itemId);
        if (offer == null) return "Villager does not buy that";
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
        if (item == Items.AIR) return "Invalid item";
        if (!MarketplaceManager.removeFromInventory(player.getInventory(), item, count)) return "You do not have enough items";
        long unit = unitBuyFromPlayer(prof, offer);
        long total = unit * count;
        recordTrade(prof, offer, 0, count);
        String itemName = item.getDefaultInstance().getHoverName().getString();
        BankManager.credit(player.getUUID(), total, "VILLAGER_SELL",
                "Sold " + itemName + " x" + count + " to " + prof.display, prof.display);
        NotifyManager.push(player.getUUID(), "bank", "DRX Bank", "Earned $" + total + " selling " + itemName + " x" + count);
        return null;
    }

    public static synchronized String buyFromVillager(ServerPlayer player, Profession prof, String itemId, int count) {
        if (count <= 0 || count > 64 * 16) return "Invalid quantity";
        if (!SimManager.isActive(player.getUUID())) return "Your SIM is blocked";
        if (BankManager.getAccount(player.getUUID()) == null) return "Open a DRX Money account first";
        Offer offer = findOffer(prof, itemId);
        if (offer == null) return "Villager does not sell that";
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
        if (item == Items.AIR) return "Invalid item";
        long unit = unitSellToPlayer(prof, offer);
        long total = unit * count;
        if (stockOf(prof, offer) < count) return "Out of stock";
        if (BankManager.balance(player.getUUID()) < total) return "Insufficient balance";
        ItemStack stack = new ItemStack(item, count);
        String itemName = item.getDefaultInstance().getHoverName().getString();
        if (!BankManager.debit(player.getUUID(), total, "VILLAGER_BUY",
                "Bought " + itemName + " x" + count + " from " + prof.display, prof.display)) {
            return "Insufficient balance";
        }
        if (!player.getInventory().add(stack)) player.drop(stack, false, Prediction.SERVER_ONLY);
        player.getInventory().setChanged();
        recordTrade(prof, offer, count, 0);
        NotifyManager.push(player.getUUID(), "bank", "DRX Bank", "Spent $" + total + " buying " + itemName + " x" + count);
        return null;
    }

    public static JsonObject buildSnapshot(Profession prof) {
        JsonObject out = new JsonObject();
        out.addProperty("profession", prof.name());
        out.addProperty("display", prof.display);
        JsonArray offers = new JsonArray();
        for (Offer o : prof.offers) {
            JsonObject e = new JsonObject();
            e.addProperty("item", o.itemId);
            e.addProperty("buy", unitBuyFromPlayer(prof, o));
            e.addProperty("sell", unitSellToPlayer(prof, o));
            e.addProperty("stock", stockOf(prof, o));
            offers.add(e);
        }
        out.add("offers", offers);
        return out;
    }
}
