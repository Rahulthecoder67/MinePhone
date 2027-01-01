package dev.minephone.sim;

import com.google.gson.JsonObject;
import dev.minephone.storage.DataStore;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** One persistent, server-authoritative virtual SIM per player UUID. */
public final class SimManager {
    public static final String ACTIVE = "ACTIVE";
    public static final String BLOCKED = "BLOCKED";

    private SimManager() {
    }

    private static JsonObject sims() {
        return DataStore.section("sims");
    }

    public static synchronized JsonObject get(UUID uuid) {
        JsonObject sims = sims();
        if (sims.has(uuid.toString()) && sims.get(uuid.toString()).isJsonObject()) {
            return sims.getAsJsonObject(uuid.toString());
        }
        return null;
    }

    /** Returns the existing SIM or registers exactly one for this player. */
    public static synchronized JsonObject getOrRegister(UUID uuid, String name) {
        JsonObject existing = get(uuid);
        if (existing != null) {
            String old = existing.has("name") ? existing.get("name").getAsString() : "";
            if (name != null && !name.equals(old)) {
                existing.addProperty("name", name);
                DataStore.markDirty();
            }
            return existing;
        }
        JsonObject sim = new JsonObject();
        String simId;
        int guard = 0;
        do {
            simId = generateSimId(uuid, guard++);
        } while (findBySimId(simId) != null);
        sim.addProperty("simId", simId);
        sim.addProperty("uuid", uuid.toString());
        sim.addProperty("name", name == null ? "Player" : name);
        sim.addProperty("activatedAt", System.currentTimeMillis());
        sim.addProperty("status", ACTIVE);
        sims().add(uuid.toString(), sim);
        DataStore.markDirty();
        return sim;
    }

    private static String generateSimId(UUID uuid, int salt) {
        long h = uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits() ^ (0x9E3779B97F4A7C15L * (salt + 1));
        int n = (int) (Math.abs(h % 900_000_000L) + 100_000_000L);
        return "SIM-" + n;
    }

    public static synchronized JsonObject findBySimId(String simId) {
        JsonObject sims = sims();
        for (String k : sims.keySet()) {
            JsonObject s = sims.getAsJsonObject(k);
            if (s.has("simId") && s.get("simId").getAsString().equalsIgnoreCase(simId)) return s;
        }
        return null;
    }

    public static synchronized JsonObject findByName(String name) {
        JsonObject sims = sims();
        for (String k : sims.keySet()) {
            JsonObject s = sims.getAsJsonObject(k);
            if (s.has("name") && s.get("name").getAsString().equalsIgnoreCase(name)) return s;
        }
        return null;
    }

    public static boolean isActive(UUID uuid) {
        JsonObject s = get(uuid);
        return s != null && ACTIVE.equals(s.has("status") ? s.get("status").getAsString() : "");
    }

    public static boolean isBlocked(UUID uuid) {
        JsonObject s = get(uuid);
        return s != null && BLOCKED.equals(s.has("status") ? s.get("status").getAsString() : "");
    }

    public static synchronized boolean setStatus(UUID uuid, String status) {
        JsonObject s = get(uuid);
        if (s == null) return false;
        s.addProperty("status", status);
        DataStore.markDirty();
        return true;
    }

    public static JsonObject toClient(JsonObject sim) {
        JsonObject o = new JsonObject();
        if (sim == null) {
            o.addProperty("exists", false);
            return o;
        }
        o.addProperty("exists", true);
        o.addProperty("simId", sim.get("simId").getAsString());
        o.addProperty("uuid", sim.get("uuid").getAsString());
        o.addProperty("name", sim.get("name").getAsString());
        o.addProperty("activatedAt", sim.get("activatedAt").getAsLong());
        o.addProperty("status", sim.get("status").getAsString());
        return o;
    }

    public static JsonObject ensureForServerPlayer(ServerPlayer player) {
        return getOrRegister(player.getUUID(), player.getGameProfile().getName());
    }

    public static String resolveName(MinecraftServer server, UUID uuid) {
        ServerPlayer p = server.getPlayerList().getPlayer(uuid);
        if (p != null) return p.getGameProfile().getName();
        JsonObject sim = get(uuid);
        if (sim != null && sim.has("name")) return sim.get("name").getAsString();
        return null;
    }
}
