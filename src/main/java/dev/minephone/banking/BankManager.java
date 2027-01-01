package dev.minephone.banking;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.config.ModConfig;
import dev.minephone.sim.SimManager;
import dev.minephone.social.NotifyManager;
import dev.minephone.storage.DataStore;

import java.util.UUID;

/** DRX Money: server-authoritative bank. All balances are whole dollars (long). */
public final class BankManager {
    private BankManager() {
    }

    private static JsonObject bank() {
        return DataStore.section("bank");
    }

    public static synchronized JsonObject getAccount(UUID uuid) {
        JsonObject b = bank();
        if (b.has(uuid.toString()) && b.get(uuid.toString()).isJsonObject()) return b.getAsJsonObject(uuid.toString());
        return null;
    }

    public static synchronized JsonObject getByName(String name) {
        JsonObject b = bank();
        for (String k : b.keySet()) {
            JsonObject a = b.getAsJsonObject(k);
            if (a.has("ownerName") && a.get("ownerName").getAsString().equalsIgnoreCase(name)) return a;
        }
        return null;
    }

    public static synchronized JsonObject openAccount(UUID uuid, String name) {
        JsonObject existing = getAccount(uuid);
        if (existing != null) {
            if (name != null && !name.equals(existing.get("ownerName").getAsString())) {
                existing.addProperty("ownerName", name);
                DataStore.markDirty();
            }
            return existing;
        }
        if (!SimManager.isActive(uuid)) return null;
        JsonObject acc = new JsonObject();
        acc.addProperty("accountNumber", generateAccountNumber(uuid));
        acc.addProperty("uuid", uuid.toString());
        acc.addProperty("ownerName", name);
        acc.addProperty("balance", Math.max(0L, ModConfig.INSTANCE.startingBalance));
        acc.addProperty("createdAt", System.currentTimeMillis());
        bank().add(uuid.toString(), acc);
        DataStore.markDirty();
        if (ModConfig.INSTANCE.startingBalance > 0) {
            addTx(acc, "BONUS", ModConfig.INSTANCE.startingBalance, "Welcome bonus", "DRX Bank");
        }
        return acc;
    }

    private static String generateAccountNumber(UUID uuid) {
        long h = uuid.getMostSignificantBits() * 31L ^ uuid.getLeastSignificantBits();
        return "DRX-" + String.format("%08d", Math.abs(h % 90_000_000L) + 10_000_000L);
    }

    public static long balance(UUID uuid) {
        JsonObject a = getAccount(uuid);
        return a == null ? 0L : a.get("balance").getAsLong();
    }

    private static void addTx(JsonObject acc, String type, long amount, String note, String counterparty) {
        JsonArray txs = DataStore.arr(acc, "tx");
        JsonObject tx = new JsonObject();
        tx.addProperty("t", System.currentTimeMillis());
        tx.addProperty("type", type);
        tx.addProperty("amount", amount);
        tx.addProperty("note", note == null ? "" : note);
        tx.addProperty("other", counterparty == null ? "" : counterparty);
        tx.addProperty("after", acc.get("balance").getAsLong());
        txs.add(tx);
        while (txs.size() > 60) txs.remove(0);
        DataStore.markDirty();
    }

    public static synchronized boolean credit(UUID uuid, long amount, String type, String note, String counterparty) {
        if (amount <= 0) return false;
        JsonObject a = getAccount(uuid);
        if (a == null) return false;
        a.addProperty("balance", a.get("balance").getAsLong() + amount);
        addTx(a, type, amount, note, counterparty);
        return true;
    }

    public static synchronized boolean debit(UUID uuid, long amount, String type, String note, String counterparty) {
        if (amount <= 0) return false;
        JsonObject a = getAccount(uuid);
        if (a == null) return false;
        long bal = a.get("balance").getAsLong();
        if (bal < amount) return false;
        a.addProperty("balance", bal - amount);
        addTx(a, type, -amount, note, counterparty);
        return true;
    }

    public static synchronized boolean adminSet(UUID uuid, long newBalance) {
        JsonObject a = getAccount(uuid);
        if (a == null || newBalance < 0) return false;
        long old = a.get("balance").getAsLong();
        a.addProperty("balance", newBalance);
        addTx(a, "ADMIN_SET", newBalance - old, "Admin adjustment", "Admin");
        return true;
    }

    public static synchronized String transfer(UUID fromUuid, String fromName, String toName, long amount) {
        if (amount <= 0) return "Amount must be positive";
        JsonObject from = getAccount(fromUuid);
        if (from == null) return "You have no DRX Money account";
        JsonObject to = getByName(toName);
        if (to == null) return "Recipient bank account not found";
        UUID toUuid = UUID.fromString(to.get("uuid").getAsString());
        if (toUuid.equals(fromUuid)) return "Cannot send to yourself";
        if (!SimManager.isActive(toUuid)) return "Recipient SIM is blocked";
        if (!SimManager.isActive(fromUuid)) return "Your SIM is blocked";
        if (from.get("balance").getAsLong() < amount) return "Insufficient balance";
        from.addProperty("balance", from.get("balance").getAsLong() - amount);
        to.addProperty("balance", to.get("balance").getAsLong() + amount);
        addTx(from, "SENT", amount, "Sent to " + to.get("ownerName").getAsString(), to.get("ownerName").getAsString());
        addTx(to, "RECEIVED", amount, "Received from " + fromName, fromName);
        NotifyManager.push(toUuid, "bank", "DRX Money", "Received $" + amount + " from " + fromName);
        DataStore.markDirty();
        return null;
    }

    public static JsonObject toClient(UUID uuid) {
        JsonObject out = new JsonObject();
        JsonObject a = getAccount(uuid);
        if (a == null) {
            out.addProperty("exists", false);
            return out;
        }
        out.addProperty("exists", true);
        out.addProperty("accountNumber", a.get("accountNumber").getAsString());
        out.addProperty("ownerName", a.get("ownerName").getAsString());
        out.addProperty("balance", a.get("balance").getAsLong());
        out.addProperty("createdAt", a.get("createdAt").getAsLong());
        JsonArray txs = DataStore.arr(a, "tx");
        JsonArray copy = new JsonArray();
        for (int i = txs.size() - 1; i >= 0 && i >= txs.size() - 30; i--) copy.add(txs.get(i));
        out.add("tx", copy);
        return out;
    }

    public static String format(long amount) {
        return String.format("%,d", amount);
    }
}
