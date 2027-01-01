package dev.minephone.storage;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.config.ModConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

/** Stores validated player-uploaded images (PNG/JPG data) on the server and tracks ownership. */
public final class PhotoStore {
    private PhotoStore() {
    }

    private static JsonObject photos() {
        return DataStore.section("photos");
    }

    public static String validate(byte[] data) {
        if (data == null || data.length < 8) return "Empty image";
        if (data.length > ModConfig.INSTANCE.maxPhotoBytes) return "Image too large";
        boolean png = (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G';
        boolean jpg = (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8;
        if (!png && !jpg) return "Only PNG or JPEG images are allowed";
        return null;
    }

    public static synchronized String put(UUID owner, String ownerName, byte[] data, String caption) {
        String err = validate(data);
        if (err != null) return null;
        String id = UUID.randomUUID().toString().substring(0, 12);
        try {
            Path dir = DataStore.getPhotoDir();
            Files.createDirectories(dir);
            Files.write(dir.resolve(id + ".img"), data);
        } catch (Exception e) {
            return null;
        }
        JsonObject p = new JsonObject();
        p.addProperty("id", id);
        p.addProperty("owner", owner.toString());
        p.addProperty("ownerName", ownerName);
        p.addProperty("t", System.currentTimeMillis());
        p.addProperty("caption", caption == null ? "" : caption);
        p.addProperty("bytes", data.length);
        photos().add(id, p);
        DataStore.markDirty();
        return id;
    }

    public static JsonObject meta(String id) {
        JsonObject p = photos();
        if (p.has(id) && p.get(id).isJsonObject()) return p.get(id).getAsJsonObject();
        return null;
    }

    public static byte[] bytes(String id) {
        if (meta(id) == null) return null;
        try {
            Path f = DataStore.getPhotoDir().resolve(id + ".img");
            if (!Files.exists(f)) return null;
            return Files.readAllBytes(f);
        } catch (Exception e) {
            return null;
        }
    }

    public static String base64(String id) {
        byte[] b = bytes(id);
        return b == null ? null : Base64.getEncoder().encodeToString(b);
    }

    public static boolean ownedBy(String id, UUID owner) {
        JsonObject m = meta(id);
        return m != null && m.get("owner").getAsString().equals(owner.toString());
    }

    public static synchronized void delete(String id) {
        photos().remove(id);
        try {
            Files.deleteIfExists(DataStore.getPhotoDir().resolve(id + ".img"));
        } catch (Exception ignored) {
        }
        DataStore.markDirty();
    }

    public static JsonArray listByOwner(UUID owner) {
        JsonArray out = new JsonArray();
        JsonObject p = photos();
        for (String k : p.keySet()) {
            JsonObject m = p.get(k).getAsJsonObject();
            if (m.get("owner").getAsString().equals(owner.toString())) out.add(m);
        }
        return out;
    }
}
