package dev.minephone.networking;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.minephone.banking.BankManager;
import dev.minephone.calls.CallManager;
import dev.minephone.config.ModConfig;
import dev.minephone.economy.MarketplaceManager;
import dev.minephone.items.ItemRegistry;
import dev.minephone.sim.SimManager;
import dev.minephone.social.MessagingManager;
import dev.minephone.social.MineGram;
import dev.minephone.social.MineTube;
import dev.minephone.social.NotifyManager;
import dev.minephone.storage.DataStore;
import dev.minephone.storage.PhotoStore;
import dev.minephone.villagers.VillagerShops;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;


import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;


import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Prediction;

public final class PhoneServerHandler {
    private static final int CHUNK = 20000;
    private static final Map<UUID, Upload> UPLOADS = new HashMap<>();
    private static final Map<UUID, Long> LAST_ACTION = new HashMap<>();
    public static final long EMERALD_RATE = 50L;

    private static final class Upload {
        String kind;
        JsonObject meta;
        StringBuilder data = new StringBuilder();
        long startedAt = System.currentTimeMillis();
    }

    private PhoneServerHandler() {
    }

    public static void register() {
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(Net.C2S.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            String action = payload.action();
            JsonObject data = Net.parse(payload.json());
            context.server().execute(() -> {
                try {
                    handle(context.server(), player, action, data);
                } catch (Exception e) {
                    JsonObject err = new JsonObject();
                    err.addProperty("msg", "Server error: " + e.getClass().getSimpleName());
                    Net.sendToPlayer(player, "toast", err);
                }
            });
        });
    }

    private static boolean hasPhone(ServerPlayer player) {
        if (!ModConfig.INSTANCE.requirePhoneItemInInventory) return true;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isEmpty() && s.getItem() == ItemRegistry.PHONE) return true;
        }
        // also allow if held in offhand
        return player.getOffhandItem().getItem() == ItemRegistry.PHONE;
    }

    private static void toast(ServerPlayer player, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("msg", msg);
        Net.sendToPlayer(player, "toast", o);
    }

    private static boolean rateLimited(ServerPlayer player) {
        long now = System.currentTimeMillis();
        Long last = LAST_ACTION.get(player.getUUID());
        if (last != null && now - last < 60L) return true;
        LAST_ACTION.put(player.getUUID(), now);
        return false;
    }

    private static void handle(MinecraftServer server, ServerPlayer player, String action, JsonObject d) {
        if (rateLimited(player)) return;
        if (!action.equals("hello") && !hasPhone(player)) {
            toast(player, "You need a MinePhone in your inventory");
            return;
        }
        UUID uuid = player.getUUID();
        String name = player.getScoreboardName();
        switch (action) {
            case "hello" -> {
                if (ModConfig.INSTANCE.autoRegisterSimOnJoin) SimManager.ensureForServerPlayer(player);
                sendSync(player);
            }
            case "sim_info" -> {
                JsonObject sim = SimManager.ensureForServerPlayer(player);
                if (!sim.has("status")) sim.addProperty("status", SimManager.ACTIVE);
                JsonObject o = new JsonObject();
                o.add("sim", SimManager.toClient(sim));
                Net.sendToPlayer(player, "sim", o);
                sendSync(player);
            }
            case "bank_open" -> {
                JsonObject acc = BankManager.openAccount(uuid, name);
                if (acc == null) toast(player, "Activate an SIM first (SIM Manager)");
                sendSync(player);
            }
            case "bank_transfer" -> {
                String to = d.has("to") ? d.get("to").getAsString() : "";
                long amount = d.has("amount") ? d.get("amount").getAsLong() : 0L;
                if (amount <= 0 || amount > 1_000_000_000L) { toast(player, "Invalid amount"); return; }
                String err = BankManager.transfer(uuid, name, to, amount);
                toast(player, err == null ? "Sent $" + amount + " to " + to : err);
                sendSync(player);
            }
            case "bank_deposit" -> bankConvert(player, d, true);
            case "bank_withdraw" -> bankConvert(player, d, false);
            case "market_snapshot" -> {
                JsonObject o = MarketplaceManager.snapshot();
                Net.sendToPlayer(player, "market", o);
            }
            case "market_list" -> {
                String itemId = d.has("itemId") ? d.get("itemId").getAsString() : "";
                int count = d.has("count") ? d.get("count").getAsInt() : 0;
                long price = d.has("price") ? d.get("price").getAsLong() : 0L;
                String err = MarketplaceManager.createListing(player, itemId, count, price);
                toast(player, err == null ? "Listed " + itemId + " x" + count + " for $" + price : err);
                sendSync(player);
                Net.sendToPlayer(player, "market", MarketplaceManager.snapshot());
            }
            case "market_buy" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                String err = MarketplaceManager.buy(id, player);
                toast(player, err == null ? "Purchase complete" : err);
                sendSync(player);
                Net.sendToPlayer(player, "market", MarketplaceManager.snapshot());
            }
            case "market_cancel" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                String err = MarketplaceManager.cancelListing(id, player);
                toast(player, err == null ? "Listing cancelled" : err);
                sendSync(player);
                Net.sendToPlayer(player, "market", MarketplaceManager.snapshot());
            }
            case "shop_request" -> {
                String profName = d.has("profession") ? d.get("profession").getAsString() : "MINER";
                VillagerShops.Profession prof;
                try { prof = VillagerShops.Profession.valueOf(profName); } catch (Exception e) { return; }
                JsonObject o = VillagerShops.buildSnapshot(prof);
                if (d.has("villager")) o.addProperty("villager", d.get("villager").getAsString());
                Net.sendToPlayer(player, "shop", o);
            }
            case "shop_buy" -> {
                String profName = d.has("profession") ? d.get("profession").getAsString() : "";
                String item = d.has("item") ? d.get("item").getAsString() : "";
                int count = d.has("count") ? d.get("count").getAsInt() : 1;
                VillagerShops.Profession prof;
                try { prof = VillagerShops.Profession.valueOf(profName); } catch (Exception e) { return; }
                String err = VillagerShops.buyFromVillager(player, prof, item, count);
                toast(player, err == null ? "Purchased!" : err);
                sendSync(player);
            }
            case "shop_sell" -> {
                String profName = d.has("profession") ? d.get("profession").getAsString() : "";
                String item = d.has("item") ? d.get("item").getAsString() : "";
                int count = d.has("count") ? d.get("count").getAsInt() : 1;
                VillagerShops.Profession prof;
                try { prof = VillagerShops.Profession.valueOf(profName); } catch (Exception e) { return; }
                String err = VillagerShops.sellToVillager(player, prof, item, count);
                toast(player, err == null ? "Sold!" : err);
                sendSync(player);
            }
            case "blob_begin" -> blobBegin(player, d);
            case "blob_chunk" -> blobChunk(player, d);
            case "blob_end" -> blobEnd(player, d);
            case "photo_get" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                if (PhotoStore.meta(id) == null) { toast(player, "Photo not found"); return; }
                String b64 = PhotoStore.base64(id);
                if (b64 == null) { toast(player, "Photo unavailable"); return; }
                sendBlob(player, "photo_data", id, b64);
            }
            case "photo_delete" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                if (!PhotoStore.ownedBy(id, uuid)) { toast(player, "Not your photo"); return; }
                PhotoStore.delete(id);
                sendGallery(player);
            }
            case "gallery_get" -> sendGallery(player);
            case "contacts_list" -> sendContacts(server, player);
            case "contacts_add" -> {
                String target = d.has("name") ? d.get("name").getAsString() : "";
                ServerPlayer tp = server.getPlayerList().getPlayer(target);
                if (tp == null) { toast(player, "Player not online"); return; }
                if (tp.getUUID().equals(uuid)) { toast(player, "That's you!"); return; }
                MessagingManager.addContact(uuid, tp.getUUID());
                toast(player, "Added " + target);
                sendContacts(server, player);
            }
            case "contacts_remove" -> {
                String id = d.has("uuid") ? d.get("uuid").getAsString() : "";
                try { MessagingManager.removeContact(uuid, UUID.fromString(id)); } catch (Exception ignored) {}
                sendContacts(server, player);
            }
            case "contact_block" -> {
                String id = d.has("uuid") ? d.get("uuid").getAsString() : "";
                boolean blocked = d.has("blocked") && d.get("blocked").getAsBoolean();
                try { MessagingManager.setBlocked(uuid, UUID.fromString(id), blocked); } catch (Exception ignored) {}
                sendContacts(server, player);
            }
            case "msg_list" -> {
                String id = d.has("uuid") ? d.get("uuid").getAsString() : "";
                UUID other;
                try { other = UUID.fromString(id); } catch (Exception e) { return; }
                JsonObject o = new JsonObject();
                o.addProperty("with", id);
                o.add("messages", MessagingManager.conversation(uuid, other));
                Net.sendToPlayer(player, "msg_list", o);
            }
            case "msg_send" -> {
                String id = d.has("to") ? d.get("to").getAsString() : "";
                String text = d.has("text") ? d.get("text").getAsString() : "";
                UUID to;
                try { to = UUID.fromString(id); } catch (Exception e) { return; }
                String err = MessagingManager.sendText(server, uuid, name, to, text);
                toast(player, err == null ? "" : err);
                JsonObject o = new JsonObject();
                o.addProperty("with", id);
                o.add("messages", MessagingManager.conversation(uuid, to));
                Net.sendToPlayer(player, "msg_list", o);
                pushNotifs(player);
            }
            case "msg_send_photo" -> {
                String id = d.has("to") ? d.get("to").getAsString() : "";
                String photoId = d.has("photoId") ? d.get("photoId").getAsString() : "";
                UUID to;
                try { to = UUID.fromString(id); } catch (Exception e) { return; }
                String err = MessagingManager.sendPhoto(server, uuid, name, to, photoId);
                toast(player, err == null ? "Photo sent" : err);
                JsonObject o = new JsonObject();
                o.addProperty("with", id);
                o.add("messages", MessagingManager.conversation(uuid, to));
                Net.sendToPlayer(player, "msg_list", o);
            }
            case "call_start" -> {
                String to = d.has("to") ? d.get("to").getAsString() : "";
                ServerPlayer target = server.getPlayerList().getPlayer(to);
                if (target == null) { toast(player, "Player not online"); return; }
                if (target.getUUID().equals(uuid)) { toast(player, "You can't call yourself"); return; }
                if (!SimManager.isActive(uuid)) { toast(player, "Activate your SIM first"); return; }
                String host = d.has("host") ? d.get("host").getAsString() : "https://meet.jit.si";
                CallManager.Call call = CallManager.start(uuid, target.getUUID(), host);
                if (call == null) { toast(player, "Call already in progress"); return; }
                JsonObject inc = new JsonObject();
                inc.addProperty("id", call.id);
                inc.addProperty("from", name);
                inc.addProperty("fromUuid", uuid.toString());
                inc.addProperty("room", call.room);
                inc.addProperty("host", call.host);
                Net.sendToPlayer(target, "call_incoming", inc);
                JsonObject st = callJson(call, "CALLING");
                Net.sendToPlayer(player, "call_state", st);
            }
            case "call_poll" -> {
                CallManager.Call inc = CallManager.incomingFor(uuid);
                CallManager.Call act = CallManager.activeFor(uuid);
                if (inc != null) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", inc.id);
                    o.addProperty("from", SimManager.resolveName(server, inc.caller));
                    o.addProperty("fromUuid", inc.caller.toString());
                    o.addProperty("room", inc.room);
                    o.addProperty("host", inc.host);
                    Net.sendToPlayer(player, "call_incoming", o);
                } else if (act != null) {
                    Net.sendToPlayer(player, "call_state", callJson(act, "ACTIVE"));
                } else {
                    JsonObject o = new JsonObject();
                    o.addProperty("state", "NONE");
                    Net.sendToPlayer(player, "call_state", o);
                }
            }
            case "call_accept" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                CallManager.Call c = CallManager.accept(id, uuid);
                if (c == null) { toast(player, "Call no longer available"); return; }
                Net.sendToPlayer(player, "call_state", callJson(c, "ACTIVE"));
                ServerPlayer caller = server.getPlayerList().getPlayer(c.caller);
                if (caller != null) Net.sendToPlayer(caller, "call_state", callJson(c, "ACTIVE"));
            }
            case "call_reject" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                CallManager.Call c = CallManager.get(id);
                if (c == null) return;
                ServerPlayer caller = server.getPlayerList().getPlayer(c.caller);
                CallManager.reject(id, uuid);
                if (caller != null) Net.sendToPlayer(caller, "call_state", callEnded("REJECTED"));
                Net.sendToPlayer(player, "call_state", callEnded("ENDED"));
            }
            case "call_end" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                CallManager.Call c = CallManager.get(id);
                if (c == null) return;
                UUID other = c.caller.equals(uuid) ? c.callee : c.caller;
                CallManager.end(id, uuid);
                Net.sendToPlayer(player, "call_state", callEnded("ENDED"));
                ServerPlayer op = server.getPlayerList().getPlayer(other);
                if (op != null) Net.sendToPlayer(op, "call_state", callEnded("ENDED"));
            }
            case "players_online" -> sendOnlinePlayers(server, player);
            case "minetube_feed" -> {
                String q = d.has("query") ? d.get("query").getAsString() : "";
                Net.sendToPlayer(player, "minetube_feed", MineTube.feed(uuid, q));
            }
            case "minetube_detail" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                int frame = d.has("frame") ? d.get("frame").getAsInt() : 0;
                JsonObject o = MineTube.videoDetail(id, uuid, frame);
                if (o == null) { toast(player, "Video not found"); return; }
                Net.sendToPlayer(player, "minetube_detail", o);
            }
            case "minetube_like" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                MineTube.toggleLike(uuid, id);
            }
            case "minetube_comment" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                String text = d.has("text") ? d.get("text").getAsString() : "";
                MineTube.addComment(uuid, name, id, text);
            }
            case "minetube_report" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                MineTube.report(uuid, id, d.has("reason") ? d.get("reason").getAsString() : "inappropriate");
                toast(player, "Report submitted");
            }
            case "minetube_delete" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                toast(player, MineTube.deleteVideo(uuid, id) ? "Video deleted" : "Not your video");
                String q = d.has("query") ? d.get("query").getAsString() : "";
                Net.sendToPlayer(player, "minetube_feed", MineTube.feed(uuid, q));
            }
            case "minetube_view" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                MineTube.incrementViews(id);
            }
            case "minegram_feed" -> {
                String owner = d.has("owner") ? d.get("owner").getAsString() : null;
                Net.sendToPlayer(player, "minegram_feed", MineGram.feed(uuid, owner));
            }
            case "minegram_profile" -> {
                String targetId = d.has("uuid") && !d.get("uuid").getAsString().isEmpty() ? d.get("uuid").getAsString() : uuid.toString();
                UUID target;
                try { target = UUID.fromString(targetId); } catch (Exception e) { target = uuid; }
                String fb = target.equals(uuid) ? name : (SimManager.resolveName(server, target) != null ? SimManager.resolveName(server, target) : "player");
                JsonObject pv = MineGram.profileView(uuid, target, fb);
                if (target.equals(uuid)) pv.addProperty("self", true);
                pv.addProperty("canView", true);
                Net.sendToPlayer(player, "minegram_profile", pv);
            }
            case "minegram_update" -> {
                String uname = d.has("username") ? d.get("username").getAsString() : null;
                String bio = d.has("bio") ? d.get("bio").getAsString() : null;
                String avatar = d.has("avatar") && !d.get("avatar").getAsString().isEmpty() ? d.get("avatar").getAsString() : null;
                MineGram.updateProfile(uuid, uname, bio, avatar);
                toast(player, "Profile updated");
            }
            case "minegram_post" -> {
                String photoId = d.has("photoId") ? d.get("photoId").getAsString() : "";
                String caption = d.has("caption") ? d.get("caption").getAsString() : "";
                String err = MineGram.createPost(uuid, name, photoId, caption);
                toast(player, err == null ? "Posted to MineGram" : err);
                Net.sendToPlayer(player, "minegram_feed", MineGram.feed(uuid, null));
            }
            case "minegram_like" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                MineGram.toggleLike(uuid, id);
                String owner = d.has("owner") ? d.get("owner").getAsString() : null;
                Net.sendToPlayer(player, "minegram_feed", MineGram.feed(uuid, owner));
            }
            case "minegram_comment" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                String text = d.has("text") ? d.get("text").getAsString() : "";
                MineGram.addComment(uuid, name, id, text);
                String owner = d.has("owner") ? d.get("owner").getAsString() : null;
                Net.sendToPlayer(player, "minegram_feed", MineGram.feed(uuid, owner));
            }
            case "minegram_follow" -> {
                String id = d.has("uuid") ? d.get("uuid").getAsString() : "";
                boolean follow = !d.has("follow") || d.get("follow").getAsBoolean();
                try {
                    UUID target = UUID.fromString(id);
                    MineGram.follow(uuid, target, follow);
                    toast(player, follow ? "Following" : "Unfollowed");
                } catch (Exception ignored) {}
            }
            case "minegram_delete" -> {
                String id = d.has("id") ? d.get("id").getAsString() : "";
                toast(player, MineGram.deletePost(uuid, id) ? "Post deleted" : "Not your post");
                Net.sendToPlayer(player, "minegram_feed", MineGram.feed(uuid, null));
            }
            case "flappy_submit" -> {
                int score = d.has("score") ? Math.max(0, Math.min(999, d.get("score").getAsInt())) : 0;
                JsonObject fl = DataStore.section("flappy");
                JsonObject me = DataStore.obj(fl, uuid.toString());
                int best = me.has("best") ? me.get("best").getAsInt() : 0;
                if (score > best) {
                    me.addProperty("best", score);
                    me.addProperty("name", name);
                    me.addProperty("t", System.currentTimeMillis());
                    DataStore.markDirty();
                }
                JsonObject out = new JsonObject();
                out.addProperty("best", Math.max(best, score));
                out.addProperty("globalBest", globalFlappyBest());
                Net.sendToPlayer(player, "flappy_best", out);
            }
            case "flappy_get" -> {
                JsonObject fl = DataStore.section("flappy");
                JsonObject me = DataStore.obj(fl, uuid.toString());
                JsonObject out = new JsonObject();
                out.addProperty("best", me.has("best") ? me.get("best").getAsInt() : 0);
                out.addProperty("globalBest", globalFlappyBest());
                Net.sendToPlayer(player, "flappy_best", out);
            }
            case "notif_read" -> {
                NotifyManager.markAllRead(uuid);
                pushNotifs(player);
            }
            case "notif_list" -> pushNotifs(player);
            case "contacts_search" -> {
                String q = d.has("query") ? d.get("query").getAsString().toLowerCase() : "";
                JsonArray out = new JsonArray();
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    if (!q.isEmpty() && !p.getScoreboardName().toLowerCase().contains(q)) continue;
                    JsonObject o = new JsonObject();
                    o.addProperty("uuid", p.getStringUUID());
                    o.addProperty("name", p.getScoreboardName());
                    out.add(o);
                }
                JsonObject o = new JsonObject();
                o.add("players", out);
                Net.sendToPlayer(player, "players_online", o);
            }
            case "gallery_send_targets" -> sendOnlinePlayers(server, player);
            default -> toast(player, "Unknown action");
        }
    }

    private static int globalFlappyBest() {
        JsonObject fl = DataStore.section("flappy");
        int best = 0;
        for (String k : fl.keySet()) {
            JsonObject me = fl.getAsJsonObject(k);
            if (me.has("best") && me.get("best").getAsInt() > best) best = me.get("best").getAsInt();
        }
        return best;
    }

    private static JsonObject callEnded(String state) {
        JsonObject o = new JsonObject();
        o.addProperty("state", state);
        return o;
    }

    private static JsonObject callJson(CallManager.Call c, String state) {
        JsonObject o = new JsonObject();
        o.addProperty("id", c.id);
        o.addProperty("state", state);
        o.addProperty("room", c.room);
        o.addProperty("host", c.host);
        o.addProperty("caller", c.caller.toString());
        o.addProperty("callee", c.callee.toString());
        return o;
    }

    private static void bankConvert(ServerPlayer player, JsonObject d, boolean deposit) {
        long amount = d.has("amount") ? d.get("amount").getAsLong() : 0L;
        if (amount <= 0 || amount > 1_000_000L) { toast(player, "Invalid amount"); return; }
        if (amount % EMERALD_RATE != 0) { toast(player, "Amount must be a multiple of $" + EMERALD_RATE); return; }
        int emeralds = (int) (amount / EMERALD_RATE);
        if (deposit) {
            if (BankManager.getAccount(player.getUUID()) == null) { toast(player, "Open a DRX Money account first"); return; }
            if (!MarketplaceManager.removeFromInventory(player.getInventory(), Items.EMERALD, emeralds)) { toast(player, "You need " + emeralds + " emerald(s)"); return; }
            BankManager.credit(player.getUUID(), amount, "DEPOSIT", "Deposited " + emeralds + " emerald(s)", "Cash");
            toast(player, "Deposited $" + amount);
        } else {
            if (BankManager.getAccount(player.getUUID()) == null) { toast(player, "Open a DRX Money account first"); return; }
            ItemStack stack = new ItemStack(Items.EMERALD, emeralds);
            if (!BankManager.debit(player.getUUID(), amount, "WITHDRAW", "Withdrew " + emeralds + " emerald(s)", "Cash")) { toast(player, "Insufficient balance"); return; }
            if (!player.getInventory().add(stack)) player.drop(stack, false, Prediction.SERVER_ONLY);
            player.getInventory().setChanged();
            toast(player, "Withdrew $" + amount + " as emeralds");
        }
        sendSync(player);
    }

    private static void sendOnlinePlayers(MinecraftServer server, ServerPlayer player) {
        JsonArray arr = new JsonArray();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.getUUID().equals(player.getUUID())) continue;
            JsonObject o = new JsonObject();
            o.addProperty("uuid", p.getStringUUID());
            o.addProperty("name", p.getScoreboardName());
            arr.add(o);
        }
        JsonObject out = new JsonObject();
        out.add("players", arr);
        Net.sendToPlayer(player, "players_online", out);
    }

    private static void sendContacts(MinecraftServer server, ServerPlayer player) {
        JsonObject o = new JsonObject();
        o.add("contacts", MessagingManager.contactList(server, player.getUUID()));
        Net.sendToPlayer(player, "contacts", o);
    }

    private static void sendGallery(ServerPlayer player) {
        JsonObject o = new JsonObject();
        o.add("photos", PhotoStore.listByOwner(player.getUUID()));
        Net.sendToPlayer(player, "gallery", o);
    }

    private static void pushNotifs(ServerPlayer player) {
        JsonObject o = new JsonObject();
        o.add("notifs", NotifyManager.list(player.getUUID()));
        o.addProperty("unread", NotifyManager.unread(player.getUUID()));
        Net.sendToPlayer(player, "notifs", o);
    }

    private static void sendSync(ServerPlayer player) {
        JsonObject o = new JsonObject();
        UUID uuid = player.getUUID();
        JsonObject sim = SimManager.get(uuid);
        o.add("sim", SimManager.toClient(sim));
        o.add("bank", BankManager.toClient(uuid));
        o.add("notifs", NotifyManager.list(uuid));
        o.addProperty("unread", NotifyManager.unread(uuid));
        Net.sendToPlayer(player, "sync", o);
    }

    // ---------------- chunked blob upload (photos + minetube clips) ----------------

    private static void blobBegin(ServerPlayer player, JsonObject d) {
        Upload up = new Upload();
        up.kind = d.has("kind") ? d.get("kind").getAsString() : "";
        up.meta = d.has("meta") && d.get("meta").isJsonObject() ? d.get("meta").getAsJsonObject() : new JsonObject();
        int max = up.kind.equals("tube") ? ModConfig.INSTANCE.maxPhotoBytes * 8 : ModConfig.INSTANCE.maxPhotoBytes * 2;
        if (d.has("total") && d.get("total").getAsInt() > max) { toast(player, "Upload too large"); return; }
        UPLOADS.put(player.getUUID(), up);
    }

    private static void blobChunk(ServerPlayer player, JsonObject d) {
        Upload up = UPLOADS.get(player.getUUID());
        if (up == null) return;
        if (up.data.length() > ModConfig.INSTANCE.maxPhotoBytes * 12) {
            UPLOADS.remove(player.getUUID());
            toast(player, "Upload too large");
            return;
        }
        if (d.has("data")) {
            String chunk = d.get("data").getAsString();
            if (chunk.length() <= CHUNK * 2) up.data.append(chunk);
        }
    }

    private static void blobEnd(ServerPlayer player, JsonObject d) {
        Upload up = UPLOADS.remove(player.getUUID());
        if (up == null) return;
        UUID uuid = player.getUUID();
        String name = player.getScoreboardName();
        try {
            if (up.kind.equals("photo")) {
                byte[] bytes = Base64.getDecoder().decode(up.data.toString());
                String target = up.meta.has("target") ? up.meta.get("target").getAsString() : "gallery";
                String caption = up.meta.has("caption") ? up.meta.get("caption").getAsString() : "";
                String err = PhotoStore.validate(bytes);
                if (err != null) { toast(player, err); return; }
                String id = PhotoStore.put(uuid, name, bytes, caption);
                if (id == null) { toast(player, "Could not save photo"); return; }
                if (target.equals("minegram")) {
                    String cerr = MineGram.createPost(uuid, name, id, caption);
                    toast(player, cerr == null ? "Posted to MineGram" : cerr);
                    Net.sendToPlayer(player, "minegram_feed", MineGram.feed(uuid, null));
                } else if (target.equals("avatar")) {
                    MineGram.updateProfile(uuid, null, null, id);
                    toast(player, "Profile picture updated");
                    JsonObject pv = MineGram.profileView(uuid, uuid, name);
                    pv.addProperty("self", true);
                    Net.sendToPlayer(player, "minegram_profile", pv);
                } else if (target.equals("message")) {
                    String to = up.meta.has("to") ? up.meta.get("to").getAsString() : "";
                    try {
                        UUID toUuid = UUID.fromString(to);
                        String merr = MessagingManager.sendPhoto(player.level().getServer(), uuid, name, toUuid, id);
                        toast(player, merr == null ? "Photo sent" : merr);
                        JsonObject o = new JsonObject();
                        o.addProperty("with", to);
                        o.add("messages", MessagingManager.conversation(uuid, toUuid));
                        Net.sendToPlayer(player, "msg_list", o);
                    } catch (Exception ignored) {}
                } else {
                    toast(player, "Photo saved to Gallery");
                }
                sendGallery(player);
            } else if (up.kind.equals("tube")) {
                JsonObject meta = Net.parse(up.data.toString());
                String title = meta.has("title") ? meta.get("title").getAsString() : "";
                String desc = meta.has("desc") ? meta.get("desc").getAsString() : "";
                JsonArray frames = meta.has("frames") ? meta.getAsJsonArray("frames") : new JsonArray();
                String err = MineTube.upload(uuid, name, title, desc, frames);
                toast(player, err == null ? "Video uploaded to MineTube" : err);
                Net.sendToPlayer(player, "minetube_feed", MineTube.feed(uuid, ""));
            }
        } catch (IllegalArgumentException e) {
            toast(player, "Invalid upload data");
        } catch (Exception e) {
            toast(player, "Upload failed");
        }
    }

    private static void sendBlob(ServerPlayer player, String action, String id, String b64) {
        int total = (b64.length() + CHUNK - 1) / CHUNK;
        JsonObject begin = new JsonObject();
        begin.addProperty("id", id);
        begin.addProperty("total", total);
        Net.sendToPlayer(player, action + "_begin", begin);
        for (int i = 0; i < total; i++) {
            int s = i * CHUNK;
            int e = Math.min(b64.length(), s + CHUNK);
            JsonObject c = new JsonObject();
            c.addProperty("id", id);
            c.addProperty("i", i);
            c.addProperty("data", b64.substring(s, e));
            Net.sendToPlayer(player, action + "_chunk", c);
        }
        JsonObject end = new JsonObject();
        end.addProperty("id", id);
        Net.sendToPlayer(player, action + "_end", end);
    }

    public static void cleanupUuids(UUID uuid) {
        UPLOADS.remove(uuid);
        LAST_ACTION.remove(uuid);
    }
}
