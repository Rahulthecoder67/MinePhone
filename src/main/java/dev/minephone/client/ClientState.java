package dev.minephone.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shared client-side state updated from server packets. */
public final class ClientState {
    public static JsonObject sim = new JsonObject();
    public static JsonObject bank = new JsonObject();
    public static JsonArray notifs = new JsonArray();
    public static int unread = 0;
    public static long emeraldRate = 50L;
    public static String playerName = "Player";
    public static JsonArray gallery = new JsonArray();
    public static JsonObject market = new JsonObject();
    public static JsonObject shop = new JsonObject();
    public static JsonArray contacts = new JsonArray();
    public static JsonObject msgList = new JsonObject();
    public static JsonArray onlinePlayers = new JsonArray();
    public static JsonObject mgFeed = new JsonObject();
    public static JsonObject mgProfile = new JsonObject();
    public static JsonObject mtFeed = new JsonObject();
    public static JsonObject mtDetail = new JsonObject();
    public static int flappyBest = 0;
    public static int flappyGlobalBest = 0;
    public static String toastText = "";
    public static long toastUntil = 0L;

    // blob receiver
    public static final Map<String, StringBuilder> blobIncoming = new HashMap<>();
    public static String lastPhotoId = "";
    public static int lastPhotoVersion = 0;
    public static final Map<String, byte[]> photoCache = new HashMap<>();
    public static final Map<String, List<byte[]>> clipCache = new HashMap<>();

    // call state
    public static JsonObject incomingCall = null;
    public static JsonObject callState = new JsonObject();
    public static boolean hasCall = false;

    // phone open request
    public static boolean openRequested = false;
    public static String openShopProfession = null;
    public static String pendingOpenShopDisplay = null;

    private ClientState() {
    }

    public static void pushToast(String msg, long now) {
        if (msg == null || msg.isEmpty()) return;
        toastText = msg;
        toastUntil = now + 2600L;
    }

    public static boolean hasAccount() {
        return bank != null && bank.has("exists") && bank.get("exists").getAsBoolean();
    }

    public static long balance() {
        return hasAccount() && bank.has("balance") ? bank.get("balance").getAsLong() : 0L;
    }

    public static boolean simActive() {
        return sim != null && sim.has("exists") && sim.get("exists").getAsBoolean()
                && sim.has("status") && "ACTIVE".equals(sim.get("status").getAsString());
    }
}
