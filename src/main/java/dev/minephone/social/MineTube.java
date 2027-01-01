package dev.minephone.social;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.config.ModConfig;
import dev.minephone.storage.DataStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

/** MineTube: player-uploaded Minecraft clips (frame sequences), likes, comments, views, reports. */
public final class MineTube {
    private MineTube() {
    }

    private static JsonObject app() {
        return DataStore.section("minetube");
    }

    private static JsonArray videos() {
        return DataStore.arr(app(), "videos");
    }

    /** Upload a clip: frames are base64 PNG data URLs captured by the client camera. */
    public static synchronized String upload(UUID owner, String ownerName, String title, String description, JsonArray frames) {
        if (frames == null || frames.size() == 0) return "Clip has no frames";
        if (frames.size() > ModConfig.INSTANCE.maxClipFrames) return "Too many frames (max " + ModConfig.INSTANCE.maxClipFrames + ")";
        String id = UUID.randomUUID().toString().substring(0, 12);
        Path dir = DataStore.getClipDir();
        try {
            Files.createDirectories(dir);
        } catch (Exception e) {
            return "Storage error";
        }
        int total = 0;
        JsonArray paths = new JsonArray();
        for (int i = 0; i < frames.size(); i++) {
            String data = frames.get(i).getAsString();
            int comma = data.indexOf(',');
            if (comma < 0) return "Bad frame data";
            byte[] bytes;
            try {
                bytes = Base64.getDecoder().decode(data.substring(comma + 1));
            } catch (Exception e) {
                return "Bad frame data";
            }
            String err = dev.minephone.storage.PhotoStore.validate(bytes);
            if (err != null) return err;
            if (bytes.length > ModConfig.INSTANCE.maxClipFrameBytes) return "Frame too large";
            total += bytes.length;
            if (total > ModConfig.INSTANCE.maxPhotoBytes * 4) return "Clip too large";
            try {
                String fname = id + "_" + i + ".img";
                Files.write(dir.resolve(fname), bytes);
                paths.add(fname);
            } catch (Exception e) {
                return "Could not save clip";
            }
        }
        JsonObject v = new JsonObject();
        v.addProperty("id", id);
        v.addProperty("owner", owner.toString());
        v.addProperty("ownerName", ownerName);
        v.addProperty("title", MessagingManager.cleanText(title));
        v.addProperty("desc", MessagingManager.cleanText(description));
        v.addProperty("t", System.currentTimeMillis());
        v.addProperty("views", 0);
        v.add("frames", paths);
        v.add("likes", new JsonArray());
        v.add("comments", new JsonArray());
        v.add("reports", new JsonArray());
        videos().add(v);
        DataStore.markDirty();
        return null;
    }

    public static synchronized boolean deleteVideo(UUID owner, String id) {
        JsonArray vs = videos();
        for (int i = 0; i < vs.size(); i++) {
            JsonObject v = vs.get(i).getAsJsonObject();
            if (v.get("id").getAsString().equals(id) && v.get("owner").getAsString().equals(owner.toString())) {
                JsonArray fr = v.getAsJsonArray("frames");
                for (int j = 0; j < fr.size(); j++) {
                    try {
                        Files.deleteIfExists(DataStore.getClipDir().resolve(fr.get(j).getAsString()));
                    } catch (Exception ignored) {
                    }
                }
                vs.remove(i);
                DataStore.markDirty();
                return true;
            }
        }
        return false;
    }

    public static synchronized boolean toggleLike(UUID user, String id) {
        for (int i = 0; i < videos().size(); i++) {
            JsonObject v = videos().get(i).getAsJsonObject();
            if (!v.get("id").getAsString().equals(id)) continue;
            JsonArray likes = v.getAsJsonArray("likes");
            for (int j = 0; j < likes.size(); j++) {
                if (likes.get(j).getAsString().equals(user.toString())) {
                    likes.remove(j);
                    DataStore.markDirty();
                    return false;
                }
            }
            likes.add(user.toString());
            DataStore.markDirty();
            return true;
        }
        return false;
    }

    public static synchronized void addComment(UUID user, String name, String id, String text) {
        String c = MessagingManager.cleanText(text);
        if (c.isEmpty()) return;
        for (int i = 0; i < videos().size(); i++) {
            JsonObject v = videos().get(i).getAsJsonObject();
            if (!v.get("id").getAsString().equals(id)) continue;
            JsonObject cm = new JsonObject();
            cm.addProperty("user", user.toString());
            cm.addProperty("name", name);
            cm.addProperty("text", c);
            cm.addProperty("t", System.currentTimeMillis());
            v.getAsJsonArray("comments").add(cm);
            DataStore.markDirty();
            return;
        }
    }

    public static synchronized void report(UUID user, String id, String reason) {
        for (int i = 0; i < videos().size(); i++) {
            JsonObject v = videos().get(i).getAsJsonObject();
            if (!v.get("id").getAsString().equals(id)) continue;
            JsonObject r = new JsonObject();
            r.addProperty("user", user.toString());
            r.addProperty("reason", MessagingManager.cleanText(reason));
            r.addProperty("t", System.currentTimeMillis());
            v.getAsJsonArray("reports").add(r);
            DataStore.markDirty();
            return;
        }
    }

    public static synchronized void incrementViews(String id) {
        for (int i = 0; i < videos().size(); i++) {
            JsonObject v = videos().get(i).getAsJsonObject();
            if (v.get("id").getAsString().equals(id)) {
                v.addProperty("views", v.get("views").getAsInt() + 1);
                DataStore.markDirty();
                return;
            }
        }
    }

    public static JsonObject feed(UUID viewer, String query) {
        JsonObject out = new JsonObject();
        JsonArray arr = new JsonArray();
        String q = query == null ? "" : query.toLowerCase();
        JsonArray vs = videos();
        for (int i = vs.size() - 1; i >= 0 && arr.size() < 50; i--) {
            JsonObject v = vs.get(i).getAsJsonObject();
            if (!q.isEmpty() && !v.get("title").getAsString().toLowerCase().contains(q) && !v.get("ownerName").getAsString().toLowerCase().contains(q)) continue;
            JsonObject o = new JsonObject();
            o.addProperty("id", v.get("id").getAsString());
            o.addProperty("owner", v.get("owner").getAsString());
            o.addProperty("ownerName", v.get("ownerName").getAsString());
            o.addProperty("title", v.get("title").getAsString());
            o.addProperty("desc", v.get("desc").getAsString());
            o.addProperty("t", v.get("t").getAsLong());
            o.addProperty("views", v.get("views").getAsInt());
            JsonArray likes = v.getAsJsonArray("likes");
            boolean liked = false;
            for (int j = 0; j < likes.size(); j++) if (likes.get(j).getAsString().equals(viewer.toString())) liked = true;
            o.addProperty("likeCount", likes.size());
            o.addProperty("liked", liked);
            o.addProperty("commentCount", v.getAsJsonArray("comments").size());
            o.addProperty("frameCount", v.getAsJsonArray("frames").size());
            arr.add(o);
        }
        out.add("videos", arr);
        return out;
    }

    public static JsonObject videoDetail(String id, UUID viewer, int frameIndex) {
        for (int i = 0; i < videos().size(); i++) {
            JsonObject v = videos().get(i).getAsJsonObject();
            if (!v.get("id").getAsString().equals(id)) continue;
            JsonObject out = new JsonObject();
            out.addProperty("id", id);
            out.addProperty("title", v.get("title").getAsString());
            out.addProperty("desc", v.get("desc").getAsString());
            out.addProperty("ownerName", v.get("ownerName").getAsString());
            out.addProperty("views", v.get("views").getAsInt());
            out.addProperty("likeCount", v.getAsJsonArray("likes").size());
            out.addProperty("frameCount", v.getAsJsonArray("frames").size());
            out.add("comments", v.getAsJsonArray("comments").deepCopy());
            if (frameIndex >= 0 && frameIndex < v.getAsJsonArray("frames").size()) {
                try {
                    Path f = DataStore.getClipDir().resolve(v.getAsJsonArray("frames").get(frameIndex).getAsString());
                    if (Files.exists(f)) out.addProperty("frame", Base64.getEncoder().encodeToString(Files.readAllBytes(f)));
                } catch (Exception ignored) {
                }
            }
            return out;
        }
        return null;
    }
}
