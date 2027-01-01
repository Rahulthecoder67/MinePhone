package dev.minephone.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Single-file, atomic, server-authoritative JSON storage for MinePhone. */
public final class DataStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static JsonObject root = new JsonObject();
    private static Path dataDir;
    private static Path file;
    private static boolean dirty = false;
    private static long lastSaveMs = 0L;

    private DataStore() {
    }

    public static synchronized void load(Path dir) {
        try {
            dataDir = dir;
            Files.createDirectories(dir);
            Files.createDirectories(dir.resolve("photos"));
            Files.createDirectories(dir.resolve("clips"));
            file = dir.resolve("data.json");
            if (Files.exists(file)) {
                JsonElement el = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                root = el != null && el.isJsonObject() ? el.getAsJsonObject() : new JsonObject();
            } else {
                root = new JsonObject();
            }
        } catch (Exception e) {
            root = new JsonObject();
        }
    }

    public static Path getDataDir() {
        return dataDir;
    }

    public static Path getPhotoDir() {
        return dataDir == null ? null : dataDir.resolve("photos");
    }

    public static Path getClipDir() {
        return dataDir == null ? null : dataDir.resolve("clips");
    }

    public static synchronized JsonObject root() {
        return root;
    }

    public static synchronized JsonObject section(String name) {
        if (root.has(name) && root.get(name).isJsonObject()) return root.getAsJsonObject(name);
        JsonObject o = new JsonObject();
        root.add(name, o);
        return o;
    }

    public static JsonObject obj(JsonObject parent, String key) {
        if (parent.has(key) && parent.get(key).isJsonObject()) return parent.getAsJsonObject(key);
        JsonObject o = new JsonObject();
        parent.add(key, o);
        return o;
    }

    public static JsonArray arr(JsonObject parent, String key) {
        if (parent.has(key) && parent.get(key).isJsonArray()) return parent.getAsJsonArray(key);
        JsonArray a = new JsonArray();
        parent.add(key, a);
        return a;
    }

    public static void markDirty() {
        dirty = true;
    }

    public static synchronized void saveIfDirty(long nowMs) {
        if (!dirty) return;
        if (nowMs - lastSaveMs < 200L) return;
        save();
    }

    public static synchronized void save() {
        if (file == null) return;
        try {
            Path tmp = file.resolveSibling("data.json.tmp");
            Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
            lastSaveMs = System.currentTimeMillis();
        } catch (Exception ignored) {
        }
    }
}
