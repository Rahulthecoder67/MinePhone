package dev.minephone.social;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.storage.DataStore;

import java.util.UUID;

public final class NotifyManager {
    private NotifyManager() {
    }

    public static void push(UUID uuid, String app, String title, String text) {
        JsonObject all = DataStore.section("notifs");
        JsonArray list = DataStore.arr(all, uuid.toString());
        JsonObject n = new JsonObject();
        n.addProperty("t", System.currentTimeMillis());
        n.addProperty("app", app);
        n.addProperty("title", title);
        n.addProperty("text", text);
        n.addProperty("read", false);
        list.add(n);
        while (list.size() > 40) list.remove(0);
        DataStore.markDirty();
    }

    public static JsonArray list(UUID uuid) {
        JsonArray src = DataStore.arr(DataStore.section("notifs"), uuid.toString());
        JsonArray copy = new JsonArray();
        for (int i = src.size() - 1; i >= 0; i--) copy.add(src.get(i));
        return copy;
    }

    public static int unread(UUID uuid) {
        JsonArray src = DataStore.arr(DataStore.section("notifs"), uuid.toString());
        int c = 0;
        for (int i = 0; i < src.size(); i++) {
            if (!src.get(i).getAsJsonObject().get("read").getAsBoolean()) c++;
        }
        return c;
    }

    public static void markAllRead(UUID uuid) {
        JsonArray src = DataStore.arr(DataStore.section("notifs"), uuid.toString());
        for (int i = 0; i < src.size(); i++) src.get(i).getAsJsonObject().addProperty("read", true);
        DataStore.markDirty();
    }
}
