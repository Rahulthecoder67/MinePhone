package dev.minephone.social;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.storage.DataStore;
import dev.minephone.storage.PhotoStore;

import java.util.UUID;

/** MineGram: player profiles, photo posts, feed, likes, comments, follow/unfollow. */
public final class MineGram {
    private MineGram() {
    }

    private static JsonObject app() {
        return DataStore.section("minegram");
    }

    private static JsonObject profiles() {
        return DataStore.obj(app(), "profiles");
    }

    private static JsonArray posts() {
        return DataStore.arr(app(), "posts");
    }

    public static JsonObject profile(UUID uuid, String fallbackName) {
        JsonObject p = DataStore.obj(profiles(), uuid.toString());
        if (!p.has("username")) p.addProperty("username", fallbackName);
        if (!p.has("bio")) p.addProperty("bio", "MinePhone player");
        if (!p.has("avatar")) p.addProperty("avatar", "");
        return p;
    }

    public static synchronized void updateProfile(UUID uuid, String username, String bio, String avatarPhotoId) {
        JsonObject p = profile(uuid, "player");
        if (username != null && !username.isBlank()) {
            String u = username.replaceAll("[^A-Za-z0-9_.]", "").substring(0, Math.min(16, username.replaceAll("[^A-Za-z0-9_.]", "").length()));
            if (!u.isEmpty()) p.addProperty("username", u);
        }
        if (bio != null) p.addProperty("bio", MessagingManager.cleanText(bio));
        if (avatarPhotoId != null && PhotoStore.meta(avatarPhotoId) != null) p.addProperty("avatar", avatarPhotoId);
        DataStore.markDirty();
    }

    public static synchronized String createPost(UUID owner, String ownerName, String photoId, String caption) {
        if (!PhotoStore.ownedBy(photoId, owner)) return "Photo not found";
        JsonObject post = new JsonObject();
        post.addProperty("id", UUID.randomUUID().toString());
        post.addProperty("owner", owner.toString());
        post.addProperty("ownerName", ownerName);
        post.addProperty("photoId", photoId);
        post.addProperty("caption", MessagingManager.cleanText(caption));
        post.addProperty("t", System.currentTimeMillis());
        JsonArray likes = new JsonArray();
        post.add("likes", likes);
        post.add("comments", new JsonArray());
        posts().add(post);
        DataStore.markDirty();
        return null;
    }

    public static synchronized boolean deletePost(UUID owner, String postId) {
        JsonArray ps = posts();
        for (int i = 0; i < ps.size(); i++) {
            JsonObject p = ps.get(i).getAsJsonObject();
            if (p.get("id").getAsString().equals(postId) && p.get("owner").getAsString().equals(owner.toString())) {
                ps.remove(i);
                DataStore.markDirty();
                return true;
            }
        }
        return false;
    }

    public static synchronized boolean toggleLike(UUID user, String postId) {
        for (int i = 0; i < posts().size(); i++) {
            JsonObject p = posts().get(i).getAsJsonObject();
            if (!p.get("id").getAsString().equals(postId)) continue;
            JsonArray likes = p.getAsJsonArray("likes");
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

    public static synchronized void addComment(UUID user, String name, String postId, String text) {
        String c = MessagingManager.cleanText(text);
        if (c.isEmpty()) return;
        for (int i = 0; i < posts().size(); i++) {
            JsonObject p = posts().get(i).getAsJsonObject();
            if (!p.get("id").getAsString().equals(postId)) continue;
            JsonObject cm = new JsonObject();
            cm.addProperty("user", user.toString());
            cm.addProperty("name", name);
            cm.addProperty("text", c);
            cm.addProperty("t", System.currentTimeMillis());
            p.getAsJsonArray("comments").add(cm);
            DataStore.markDirty();
            return;
        }
    }

    public static synchronized void follow(UUID follower, UUID target, boolean follow) {
        JsonObject p = profile(target, "player");
        JsonArray followers = DataStore.arr(p, "followers");
        if (follow) {
            boolean has = false;
            for (int i = 0; i < followers.size(); i++) if (followers.get(i).getAsString().equals(follower.toString())) has = true;
            if (!has && !follower.equals(target)) followers.add(follower.toString());
        } else {
            for (int i = followers.size() - 1; i >= 0; i--) if (followers.get(i).getAsString().equals(follower.toString())) followers.remove(i);
        }
        DataStore.markDirty();
    }

    public static boolean isFollowing(UUID follower, UUID target) {
        JsonObject p = profile(target, "player");
        JsonArray f = DataStore.arr(p, "followers");
        for (int i = 0; i < f.size(); i++) if (f.get(i).getAsString().equals(follower.toString())) return true;
        return false;
    }

    /** Build a feed enriched for the client: post + author profile + whether viewer liked. */
    public static JsonObject feed(UUID viewer, String filterOwnerUuid) {
        JsonObject out = new JsonObject();
        JsonArray arr = new JsonArray();
        JsonArray ps = posts();
        for (int i = ps.size() - 1; i >= 0 && arr.size() < 60; i--) {
            JsonObject p = ps.get(i).getAsJsonObject().deepCopy();
            if (filterOwnerUuid != null && !p.get("owner").getAsString().equals(filterOwnerUuid)) continue;
            UUID owner = UUID.fromString(p.get("owner").getAsString());
            JsonObject prof = profile(owner, p.has("ownerName") ? p.get("ownerName").getAsString() : "player");
            p.addProperty("username", prof.get("username").getAsString());
            p.addProperty("avatar", prof.get("avatar").getAsString());
            boolean liked = false;
            JsonArray likes = p.getAsJsonArray("likes");
            for (int j = 0; j < likes.size(); j++) if (likes.get(j).getAsString().equals(viewer.toString())) liked = true;
            p.addProperty("liked", liked);
            p.addProperty("likeCount", likes.size());
            arr.add(p);
        }
        out.add("posts", arr);
        return out;
    }

    public static JsonObject profileView(UUID viewer, UUID target, String fallbackName) {
        JsonObject p = profile(target, fallbackName).deepCopy();
        JsonArray followers = p.has("followers") ? p.getAsJsonArray("followers") : new JsonArray();
        int posts = 0;
        for (int i = 0; i < posts().size(); i++) if (posts().get(i).getAsJsonObject().get("owner").getAsString().equals(target.toString())) posts++;
        JsonObject out = new JsonObject();
        out.addProperty("uuid", target.toString());
        out.addProperty("username", p.get("username").getAsString());
        out.addProperty("bio", p.get("bio").getAsString());
        out.addProperty("avatar", p.get("avatar").getAsString());
        out.addProperty("followers", followers.size());
        out.addProperty("posts", posts);
        out.addProperty("following", isFollowing(viewer, target));
        return out;
    }

}
