package dev.minephone.social;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.config.ModConfig;
import dev.minephone.storage.DataStore;
import dev.minephone.storage.PhotoStore;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Contacts, blocks, private text messages and picture messages (server-authoritative). */
public final class MessagingManager {
    private MessagingManager() {
    }

    private static JsonObject contacts() {
        return DataStore.section("contacts");
    }

    private static JsonObject blocks() {
        return DataStore.section("blocks");
    }

    private static JsonObject messages() {
        return DataStore.section("messages");
    }

    public static String cleanText(String s) {
        if (s == null) return "";
        s = s.replaceAll("[\\u0000-\\u001f]", " ").trim();
        if (s.length() > ModConfig.INSTANCE.maxTextLength) s = s.substring(0, ModConfig.INSTANCE.maxTextLength);
        return s;
    }

    private static String convoKey(UUID a, UUID b) {
        String sa = a.toString(), sb = b.toString();
        return sa.compareTo(sb) <= 0 ? sa + "|" + sb : sb + "|" + sa;
    }

    public static synchronized void addContact(UUID owner, UUID contact) {
        if (owner.equals(contact)) return;
        JsonArray arr = DataStore.arr(contacts(), owner.toString());
        for (int i = 0; i < arr.size(); i++) if (arr.get(i).getAsString().equals(contact.toString())) return;
        arr.add(contact.toString());
        DataStore.markDirty();
    }

    public static synchronized void removeContact(UUID owner, UUID contact) {
        JsonArray arr = DataStore.arr(contacts(), owner.toString());
        for (int i = arr.size() - 1; i >= 0; i--) if (arr.get(i).getAsString().equals(contact.toString())) arr.remove(i);
        DataStore.markDirty();
    }

    public static synchronized boolean isBlocked(UUID owner, UUID target) {
        JsonArray arr = DataStore.arr(blocks(), owner.toString());
        for (int i = 0; i < arr.size(); i++) if (arr.get(i).getAsString().equals(target.toString())) return true;
        return false;
    }

    public static synchronized void setBlocked(UUID owner, UUID target, boolean blocked) {
        JsonArray arr = DataStore.arr(blocks(), owner.toString());
        if (blocked) {
            if (!isBlocked(owner, target)) arr.add(target.toString());
        } else {
            for (int i = arr.size() - 1; i >= 0; i--) if (arr.get(i).getAsString().equals(target.toString())) arr.remove(i);
        }
        DataStore.markDirty();
    }

    public static synchronized String sendText(MinecraftServer server, UUID from, String fromName, UUID to, String text) {
        text = cleanText(text);
        if (text.isEmpty()) return "Empty message";
        if (isBlocked(to, from)) return "This player has blocked you";
        JsonObject m = new JsonObject();
        m.addProperty("t", System.currentTimeMillis());
        m.addProperty("from", from.toString());
        m.addProperty("fromName", fromName);
        m.addProperty("kind", "text");
        m.addProperty("text", text);
        DataStore.arr(messages(), convoKey(from, to)).add(m);
        DataStore.markDirty();
        NotifyManager.push(to, "messages", fromName, text);
        return null;
    }

    public static synchronized String sendPhoto(MinecraftServer server, UUID from, String fromName, UUID to, String photoId) {
        if (isBlocked(to, from)) return "This player has blocked you";
        if (!PhotoStore.ownedBy(photoId, from)) return "Photo not found";
        JsonObject m = new JsonObject();
        m.addProperty("t", System.currentTimeMillis());
        m.addProperty("from", from.toString());
        m.addProperty("fromName", fromName);
        m.addProperty("kind", "photo");
        m.addProperty("photoId", photoId);
        m.addProperty("text", "[Photo]");
        DataStore.arr(messages(), convoKey(from, to)).add(m);
        DataStore.markDirty();
        NotifyManager.push(to, "messages", fromName, "Sent you a photo");
        return null;
    }

    public static synchronized JsonArray conversation(UUID a, UUID b) {
        JsonArray src = DataStore.arr(messages(), convoKey(a, b));
        JsonArray out = new JsonArray();
        for (int i = Math.max(0, src.size() - 80); i < src.size(); i++) out.add(src.get(i));
        return out;
    }

    public static JsonObject contactList(MinecraftServer server, UUID owner) {
        JsonArray out = new JsonArray();
        JsonArray arr = DataStore.arr(contacts(), owner.toString());
        for (int i = 0; i < arr.size(); i++) {
            UUID c = UUID.fromString(arr.get(i).getAsString());
            ServerPlayer p = server.getPlayerList().getPlayer(c);
            String name = p != null ? p.getGameProfile().getName() : (dev.minephone.sim.SimManager.get(c) != null ? dev.minephone.sim.SimManager.get(c).get("name").getAsString() : "Unknown");
            JsonObject o = new JsonObject();
            o.addProperty("uuid", c.toString());
            o.addProperty("name", name);
            o.addProperty("online", p != null);
            o.addProperty("blocked", isBlocked(owner, c));
            out.add(o);
        }
        return out;
    }
}
